package com.savemoney.app.ui.screens.funds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savemoney.app.data.local.entity.FundEntity
import com.savemoney.app.data.local.entity.TransactionEntity
import com.savemoney.app.data.preferences.AppPreferences
import com.savemoney.app.data.repository.FundRepository
import com.savemoney.app.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class FundDetailUiState(
    val fund: FundEntity? = null,
    val transactions: List<TransactionEntity> = emptyList(),
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val currency: String = "VND",
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@HiltViewModel
class FundDetailViewModel @Inject constructor(
    private val fundRepository: FundRepository,
    private val transactionRepository: TransactionRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    private val _fundId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<FundDetailUiState> = _fundId
        .filterNotNull()
        .flatMapLatest { id ->
            val (start, end) = monthRange()
            combine(
                fundRepository.getAllFunds().map { list -> list.firstOrNull { it.id == id } },
                transactionRepository.getTransactionsByFund(id),
                prefs.currency
            ) { fund, txs, currency ->
                val monthIncome  = txs.filter { it.type == "INCOME"  && it.date in start..end }.sumOf { it.amount }
                val monthExpense = txs.filter { it.type == "EXPENSE" && it.date in start..end }.sumOf { it.amount }
                FundDetailUiState(
                    fund         = fund,
                    transactions = txs,
                    monthIncome  = monthIncome,
                    monthExpense = monthExpense,
                    currency     = currency,
                    isLoading    = false
                )
            }
        }
        .catch { e -> emit(FundDetailUiState(isLoading = false, errorMessage = e.message)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FundDetailUiState())

    fun setFundId(id: Long) { _fundId.value = id }

    /** Nạp tiền vào quỹ và ghi nhận giao dịch INCOME */
    fun deposit(amount: Double, note: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val fund = uiState.value.fund ?: return
        if (amount <= 0) { onError("Số tiền phải lớn hơn 0."); return }
        viewModelScope.launch {
            runCatching {
                fundRepository.addToFund(fund.id, amount)
                transactionRepository.addTransaction(
                    TransactionEntity(
                        amount = amount, type = "INCOME",
                        categoryId = 1L, // Danh mục mặc định
                        fundId = fund.id,
                        note = note.ifBlank { "Nạp vào quỹ ${fund.name}" }
                    )
                )
            }.fold(onSuccess = { onSuccess() }, onFailure = { onError(it.message ?: "Lỗi không xác định") })
        }
    }

    /** Rút tiền từ quỹ và ghi nhận giao dịch EXPENSE */
    fun withdraw(amount: Double, note: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val fund = uiState.value.fund ?: return
        if (amount <= 0) { onError("Số tiền phải lớn hơn 0."); return }
        if (amount > fund.currentAmount) {
            onError("Số tiền rút (${amount}) vượt quá số dư quỹ (${fund.currentAmount})."); return
        }
        viewModelScope.launch {
            runCatching {
                fundRepository.deductFromFund(fund.id, amount)
                transactionRepository.addTransaction(
                    TransactionEntity(
                        amount = amount, type = "EXPENSE",
                        categoryId = 1L,
                        fundId = fund.id,
                        note = note.ifBlank { "Rút từ quỹ ${fund.name}" }
                    )
                )
            }.fold(onSuccess = { onSuccess() }, onFailure = { onError(it.message ?: "Lỗi không xác định") })
        }
    }

    private fun monthRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
        val start = cal.timeInMillis
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59)
        return Pair(start, cal.timeInMillis)
    }
}
