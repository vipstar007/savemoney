package com.savemoney.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savemoney.app.data.preferences.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel cho màn hình Cài đặt (Settings).
 *
 * Expose các state từ [AppPreferences] dưới dạng [StateFlow] để
 * SettingsScreen có thể compose/recompose chính xác.
 *
 * Tất cả setter method chạy trong [viewModelScope] để suspend
 * mà không block UI thread.
 *
 * ### Các trường được expose:
 * - [language] : Ngôn ngữ hiện tại ("vi" | "en" | "ru")
 * - [currency]  : Tiền tệ hiện tại ("VND" | "USD" | "EUR" | "RUB")
 * - [darkMode]  : Chế độ tối
 * - [license]   : Gói đăng ký ("FREE" | "ONE_TIME" | "MONTHLY")
 * - [initialBalance] : Số dư ban đầu người dùng đã khai báo
 * - [monthlyIncome]  : Số tiền thu nhập cố định hàng tháng
 * - [monthlyIncomeDay] : Ngày trong tháng để cộng lương
 * - [monthlyIncomeOn]  : Tính năng tự động cộng lương có bật không
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: AppPreferences
) : ViewModel() {

    // ── Localization ──────────────────────────────────────────────────────────
    val language = prefs.language.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "vi"
    )
    val currency = prefs.currency.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "VND"
    )

    // ── Appearance ────────────────────────────────────────────────────────────
    val darkMode = prefs.darkMode.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )

    // ── Subscription ──────────────────────────────────────────────────────────
    val license = prefs.license.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "FREE"
    )

    // ── Số dư ban đầu ─────────────────────────────────────────────────────────
    /** Số dư ban đầu người dùng đã nhập – dùng để hiển thị tóm tắt trên card */
    val initialBalance = prefs.initialBalance.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0
    )

    // ── Thu nhập hàng tháng ───────────────────────────────────────────────────
    /** Số tiền thu nhập cố định – dùng để hiển thị tóm tắt trên card */
    val monthlyIncome = prefs.monthlyIncome.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0
    )
    /** Ngày trong tháng cộng lương – hiển thị "Ngày X hàng tháng" trên card */
    val monthlyIncomeDay = prefs.monthlyIncomeDay.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 1
    )
    /** Tính năng tự động cộng lương có đang bật không – ảnh hưởng màu text trên card */
    val monthlyIncomeOn = prefs.monthlyIncomeOn.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )

    // ── Setters ───────────────────────────────────────────────────────────────

    /** Thay đổi ngôn ngữ. Việc reload locale do MainActivity xử lý. */
    fun setLanguage(lang: String)     = viewModelScope.launch { prefs.setLanguage(lang) }

    /** Thay đổi tiền tệ hiển thị. Áp dụng ngay lập tức cho toàn app. */
    fun setCurrency(currency: String) = viewModelScope.launch { prefs.setCurrency(currency) }

    /** Bật/tắt chế độ tối. Theme thay đổi qua Compose MaterialTheme. */
    fun setDarkMode(dark: Boolean)    = viewModelScope.launch { prefs.setDarkMode(dark) }
}
