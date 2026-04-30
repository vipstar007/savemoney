package com.savemoney.app.ui.screens.monthlyincome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savemoney.app.data.preferences.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Trạng thái UI cho màn hình thiết lập Thu nhập hàng tháng.
 *
 * @param amount   Số tiền thu nhập cố định mỗi tháng
 * @param day      Ngày trong tháng sẽ được tự động cộng lương (1–28)
 * @param hour     Giờ trong ngày (0–23) sẽ cộng lương
 * @param minute   Phút (0–59, bước 5 phút) sẽ cộng lương
 * @param enabled  true nếu tính năng tự động cộng lương đang bật
 * @param currency Mã tiền tệ hiện tại để hiển thị ký hiệu trong UI
 */
data class MonthlyIncomeState(
    val amount: Double = 0.0,
    val day: Int = 1,
    val hour: Int = 8,
    val minute: Int = 0,
    val enabled: Boolean = false,
    val currency: String = "VND"
)

/**
 * ViewModel cho màn hình thiết lập Thu nhập hàng tháng.
 *
 * Đọc 5 preferences thu nhập và currency flow từ [AppPreferences],
 * kết hợp thành [MonthlyIncomeState] để UI hiển thị.
 *
 * ### Lưu ý về combine():
 * Dùng 5-param [combine] cho 5 income flows, sau đó chain thêm
 * `.combine(prefs.currency)` để tránh vượt quá giới hạn 6 params.
 */
@HiltViewModel
class MonthlyIncomeViewModel @Inject constructor(
    private val prefs: AppPreferences
) : ViewModel() {

    /**
     * StateFlow phản ánh cài đặt thu nhập hàng tháng hiện tại.
     * Tự động cập nhật khi user thay đổi bất kỳ trường nào.
     */
    val state: StateFlow<MonthlyIncomeState> = combine(
        prefs.monthlyIncome,       // Số tiền thu nhập
        prefs.monthlyIncomeDay,    // Ngày trong tháng
        prefs.monthlyIncomeHour,   // Giờ
        prefs.monthlyIncomeMinute, // Phút
        prefs.monthlyIncomeOn      // Trạng thái bật/tắt
    ) { amount, day, hour, minute, enabled ->
        MonthlyIncomeState(amount = amount, day = day, hour = hour, minute = minute, enabled = enabled)
    }.combine(prefs.currency) { state, currency ->
        // Gắn thêm currency vào state sau khi 5 flows trên đã combine
        state.copy(currency = currency)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthlyIncomeState())

    /**
     * Lưu toàn bộ cài đặt thu nhập hàng tháng vào DataStore.
     *
     * @param amount   Số tiền thu nhập
     * @param day      Ngày trong tháng (1–28)
     * @param hour     Giờ (0–23)
     * @param minute   Phút (0–59)
     * @param enabled  Có bật tự động cộng lương không
     * @param onDone   Callback được gọi sau khi lưu thành công (dùng để đóng màn hình)
     */
    fun save(amount: Double, day: Int, hour: Int, minute: Int, enabled: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            prefs.setMonthlyIncome(amount, day, hour, minute, enabled)
            onDone()
        }
    }
}
