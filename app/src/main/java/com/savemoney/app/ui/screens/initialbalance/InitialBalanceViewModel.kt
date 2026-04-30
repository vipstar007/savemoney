package com.savemoney.app.ui.screens.initialbalance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savemoney.app.data.preferences.AppPreferences
import com.savemoney.app.utils.AppCurrency
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.savemoney.app.data.local.entity.FundEntity
import com.savemoney.app.data.repository.FundRepository

/**
 * ViewModel cho màn hình Nhập số dư ban đầu (InitialBalanceScreen).
 *
 * Màn hình này được dùng ở **hai chế độ**:
 * - **Lần đầu tiên** (isEditMode = false): Sau onboarding, yêu cầu user nhập số
 *   dư ban đầu và đánh dấu [KEY_INITIAL_BALANCE_DONE] = true khi lưu.
 * - **Chỉnh sửa** (isEditMode = true): Từ Settings, cho phép thay đổi
 *   số dư bất kỳ lúc nào mà không thay đổi [KEY_INITIAL_BALANCE_DONE].
 *
 * @param prefs AppPreferences để đọc/ghi số dư và tiền tệ
 */
@HiltViewModel
class InitialBalanceViewModel @Inject constructor(
    private val prefs: AppPreferences,
    private val fundRepository: FundRepository
) : ViewModel() {

    /**
     * Tiền tệ hiện tại để hiển thị ký hiệu tương ứng trong ô input.
     * Thay đổi ngay khi user chọn loại tiền tệ khác trên màn hình.
     */
    val currency = prefs.currency.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "VND"
    )

    /**
     * Số dư đã lưu trước đó – dùng để pre-fill ô input ở edit mode.
     * Ở first-time mode, giá trị này là 0.0.
     */
    val savedBalance = prefs.initialBalance.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0
    )

    /**
     * Lưu số dư ban đầu và đánh dấu đã setup xong.
     *
     * Ghi cả [KEY_INITIAL_BALANCE] và [KEY_INITIAL_BALANCE_DONE] = true
     * để app biết không cần hiển thị màn hình này nữa khi khởi động.
     *
     * @param amount  Số tiền người dùng nhập vào
     * @param onDone  Callback sau khi lưu (dùng để navigate về Home hoặc đóng màn hình)
     */
    fun save(amount: Double, onDone: () -> Unit) {
        viewModelScope.launch {
            prefs.setInitialBalance(amount)
            prefs.setInitialBalanceDone()   // Đánh dấu đã hoàn thành setup
            
            val existingFunds = fundRepository.getAllFunds().first()
            if (existingFunds.isEmpty()) {
                val needsId = fundRepository.insertFund(
                    FundEntity(
                        name = "Nhu cầu thiết yếu", icon = "🛒", color = "#4CAF50",
                        currentAmount = amount * 0.50, fundType = "DAILY",
                        allocationPercent = 50f,
                        fundRole = "NEEDS", isSystemFund = true
                    )
                )

                val defaultFunds = listOf(
                    FundEntity(name = "Ăn uống (Thực phẩm, ăn ngoài)", icon = "🍔", color = "#4CAF50", currentAmount = amount * 0.10, fundType = "DAILY", allocationPercent = 10f, parentId = needsId, isSystemFund = true),
                    FundEntity(name = "Tiền nhà / Thuê nhà",          icon = "🏠", color = "#4CAF50", currentAmount = amount * 0.10, fundType = "DAILY", allocationPercent = 10f, parentId = needsId, isSystemFund = true),
                    FundEntity(name = "Điện, nước, internet",          icon = "⚡", color = "#4CAF50", currentAmount = amount * 0.10, fundType = "DAILY", allocationPercent = 10f, parentId = needsId, isSystemFund = true),
                    FundEntity(name = "Xăng xe / Đi lại",             icon = "🚗", color = "#4CAF50", currentAmount = amount * 0.10, fundType = "DAILY", allocationPercent = 10f, parentId = needsId, isSystemFund = true),
                    FundEntity(name = "Chi phí y tế cơ bản",          icon = "🏥", color = "#4CAF50", currentAmount = amount * 0.10, fundType = "DAILY", allocationPercent = 10f, parentId = needsId, isSystemFund = true),

                    FundEntity(name = "Mong muốn cá nhân", icon = "☕", color = "#FF9800", currentAmount = amount * 0.20, fundType = "DAILY",  allocationPercent = 20f, fundRole = "WANTS",     isSystemFund = true),
                    FundEntity(name = "Tiết kiệm",          icon = "💰", color = "#2196F3", currentAmount = amount * 0.10, fundType = "SAVING", allocationPercent = 10f, fundRole = "SAVINGS",   isSystemFund = true),
                    FundEntity(name = "Khẩn cấp",           icon = "🚨", color = "#F44336", currentAmount = amount * 0.10, fundType = "SAVING", allocationPercent = 10f, fundRole = "EMERGENCY", isSystemFund = true),
                    FundEntity(name = "Đầu tư",             icon = "📈", color = "#9C27B0", currentAmount = amount * 0.10, fundType = "SAVING", allocationPercent = 10f, fundRole = "INVEST",    isSystemFund = true)
                )
                fundRepository.insertAll(defaultFunds)
            }
            onDone()
        }
    }

    /**
     * Thay đổi loại tiền tệ trực tiếp từ màn hình nhập số dư.
     * Áp dụng ngay lập tức cho toàn app.
     *
     * @param code Mã tiền tệ mới (vd: "USD", "EUR")
     */
    fun setCurrency(code: String) = viewModelScope.launch { prefs.setCurrency(code) }
}
