package com.savemoney.app.ui.screens.funds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savemoney.app.data.local.entity.FundEntity
import com.savemoney.app.data.local.entity.SalaryEntity
import com.savemoney.app.data.local.entity.TransactionEntity
import com.savemoney.app.data.preferences.AppPreferences
import com.savemoney.app.data.repository.FundRepository
import com.savemoney.app.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.savemoney.app.data.local.dao.SalaryDao

data class SalarySetupUiState(
    val salaryAmount: Double = 0.0,
    val dayOfMonth: Int = 1,
    val hour: Int = 8,
    val minute: Int = 0,
    val enabled: Boolean = false,
    val currency: String = "VND",
    val rootFunds: List<FundEntity> = emptyList(),
    val isLoading: Boolean = true
)

/** Preview item: quỹ + số tiền sẽ được phân bổ khi cộng lương */
data class AllocationPreviewItem(
    val fund: FundEntity,
    val amount: Double
)

@HiltViewModel
class SalarySetupViewModel @Inject constructor(
    private val salaryDao: SalaryDao,
    private val fundRepository: FundRepository,
    private val transactionRepository: TransactionRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    val uiState: StateFlow<SalarySetupUiState> = combine(
        salaryDao.getActiveSalary(),
        fundRepository.getRootFunds(),
        prefs.currency
    ) { salary, roots, currency ->
        SalarySetupUiState(
            salaryAmount = salary?.amount ?: 0.0,
            dayOfMonth   = salary?.dayOfMonth ?: 1,
            enabled      = salary?.isActive ?: false,
            currency     = currency,
            rootFunds    = roots,
            isLoading    = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SalarySetupUiState())

    /** Tính preview phân bổ theo mức lương nhập */
    fun calcPreview(salaryAmount: Double): List<AllocationPreviewItem> =
        uiState.value.rootFunds.map { fund ->
            AllocationPreviewItem(
                fund   = fund,
                amount = salaryAmount * (fund.allocationPercent / 100.0)
            )
        }

    fun save(
        amount: Double, day: Int, hour: Int, minute: Int, enabled: Boolean,
        onSuccess: () -> Unit, onError: (String) -> Unit
    ) {
        if (amount <= 0) { onError("Số tiền phải lớn hơn 0."); return }
        viewModelScope.launch {
            runCatching {
                val existing = salaryDao.getActiveSalarySuspend()
                if (existing != null) {
                    salaryDao.update(existing.copy(amount = amount, dayOfMonth = day, isActive = enabled))
                } else {
                    salaryDao.insert(SalaryEntity(amount = amount, dayOfMonth = day, isActive = enabled))
                }
                // Lưu cài đặt thu nhập vào DataStore (để DailyBalanceWorker dùng)
                prefs.setMonthlyIncome(amount, day, hour, minute, enabled)
            }.fold(onSuccess = { onSuccess() }, onFailure = { onError(it.message ?: "Lỗi không xác định") })
        }
    }

    /**
     * Phân bổ lương ngay lập tức vào các quỹ (dùng khi user bấm "Phân bổ ngay").
     * Ghi lại transaction INCOME cho từng quỹ để có lịch sử.
     */
    fun distributeNow(
        amount: Double,
        onSuccess: () -> Unit, onError: (String) -> Unit
    ) {
        if (amount <= 0) { onError("Vui lòng nhập số tiền trước."); return }
        viewModelScope.launch {
            runCatching {
                val distributions = fundRepository.distributeSalary(amount)
                distributions.forEach { (fund, portion) ->
                    transactionRepository.addTransaction(
                        TransactionEntity(
                            amount     = portion,
                            type       = "INCOME",
                            categoryId = 1L,
                            fundId     = fund.id,
                            note       = "Phân bổ lương vào ${fund.name}"
                        )
                    )
                }
            }.fold(onSuccess = { onSuccess() }, onFailure = { onError(it.message ?: "Lỗi không xác định") })
        }
    }
}
