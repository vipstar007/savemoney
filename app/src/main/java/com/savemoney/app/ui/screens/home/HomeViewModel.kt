package com.savemoney.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savemoney.app.data.local.entity.FundEntity
import com.savemoney.app.data.local.entity.TransactionEntity
import com.savemoney.app.data.preferences.AppPreferences
import com.savemoney.app.data.repository.FundRepository
import com.savemoney.app.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import java.util.Calendar
import javax.inject.Inject

/**
 * Trạng thái UI dành cho màn hình Home.
 *
 * Tất cả dữ liệu tài chính được tổng hợp thành một object duy nhất
 * để tránh recompose thừa khi chỉ một phần dữ liệu thay đổi.
 *
 * @param totalBalance  Tổng số dư = số dư ban đầu + tổng quỹ + thu nhập tháng - chi tiêu tháng
 * @param monthIncome   Tổng thu nhập trong tháng hiện tại (từ giao dịch "INCOME")
 * @param monthExpense  Tổng chi tiêu trong tháng hiện tại (từ giao dịch "EXPENSE")
 * @param funds         Danh sách tất cả các quỹ đang có
 * @param recentTransactions Tối đa 5 giao dịch gần nhất để hiển thị ở Home
 * @param currency      Mã tiền tệ hiện tại (vd: "VND", "USD")
 * @param initialBalance Số dư khai báo ban đầu khi lần đầu thiết lập app
 */
data class HomeUiState(
    val totalBalance: Double = 0.0,
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val funds: List<FundEntity> = emptyList(),
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val currency: String = "VND",
    val initialBalance: Double = 0.0
)

/**
 * ViewModel dành cho màn hình Home.
 *
 * Kết hợp dữ liệu từ nhiều nguồn (Room, DataStore) thành [HomeUiState]
 * thông qua các Flow. Tất cả dữ liệu được tự động cập nhật khi có thay đổi.
 *
 * ### Kiến trúc combine:
 * Kotlin's [combine] chỉ hỗ trợ tối đa 5-6 flow cùng lúc, nên ta dùng
 * 2 tầng combine:
 * - Tầng 1: financialFlow – kết hợp dữ liệu quỹ và giao dịch
 * - Tầng 2: prefFlow – kết hợp preferences người dùng
 * - Chained: financialFlow.combine(prefFlow) → [HomeUiState]
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val fundRepo: FundRepository,
    private val txRepo: TransactionRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    /**
     * Tính khoảng thời gian từ đầu đến cuối tháng hiện tại (milliseconds).
     * Dùng để query thu nhập và chi tiêu trong tháng.
     *
     * @return Pair<startMs, endMs> – timestamp đầu tháng và cuối tháng
     */
    private fun monthRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        // Đặt về ngày đầu tháng 00:00:00
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
        val start = cal.timeInMillis
        // Đặt về ngày cuối tháng 23:59:59
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59)
        return Pair(start, cal.timeInMillis)
    }

    /**
     * StateFlow chứa toàn bộ dữ liệu cho màn hình Home.
     * Tự động emit mỗi khi bất kỳ nguồn dữ liệu nào thay đổi.
     *
     * Sử dụng [SharingStarted.WhileSubscribed] với timeout 5 giây để
     * giữ upstream active trong thời gian ngắn khi user rotate màn hình.
     */
    val uiState: StateFlow<HomeUiState> = run {
        val (start, end) = monthRange()

        // Tầng 1: Tổng hợp dữ liệu tài chính từ Room Database
        val financialFlow = combine(
            fundRepo.getAllFunds(),                          // Danh sách quỹ
            fundRepo.getTotalBalance(),                     // Tổng số dư các quỹ (SUM SQL)
            txRepo.getTotalIncomeInRange(start, end),       // Tổng thu nhập tháng này
            txRepo.getTotalExpenseInRange(start, end)       // Tổng chi tiêu tháng này
        ) { funds, fundTotal, income, expense ->
            Triple(funds, fundTotal ?: 0.0, Pair(income ?: 0.0, expense ?: 0.0))
        }

        // Tầng 2: Tổng hợp preferences người dùng
        val prefFlow = combine(
            txRepo.getRecentTransactions(5),   // 5 giao dịch gần nhất
            prefs.currency,                     // Tiền tệ hiện tại
            prefs.initialBalance                // Số dư khai báo ban đầu
        ) { recent, currency, initBal ->
            Triple(recent, currency, initBal)
        }

        // Kết hợp hai tầng vào HomeUiState cuối cùng
        financialFlow.combine(prefFlow) { (funds, fundTotal, incomeExpense), (recent, currency, initBal) ->
            val (income, expense) = incomeExpense
            HomeUiState(
                // Công thức: số dư đầu + tổng quỹ + thu nhập tháng - chi tiêu tháng
                totalBalance        = initBal + fundTotal + income - expense,
                monthIncome         = income,
                monthExpense        = expense,
                funds               = funds,
                recentTransactions  = recent,
                currency            = currency,
                initialBalance      = initBal
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())
    }
}
