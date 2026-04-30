package com.savemoney.app.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AppPreferences – Quản lý tất cả cài đặt người dùng qua DataStore.
 *
 * Đây là nguồn sự thật duy nhất (single source of truth) cho các tùy chọn
 * người dùng như ngôn ngữ, tiền tệ, số dư ban đầu, thu nhập hàng tháng, v.v.
 *
 * Tất cả dữ liệu được lưu vào [DataStore] dưới dạng key-value pairs, tồn tại
 * qua các lần khởi động lại app nhưng sẽ bị xóa khi người dùng gỡ cài đặt.
 *
 * Mỗi preference được expose dưới dạng [Flow] để UI có thể reactive collect.
 *
 * @param dataStore DataStore<Preferences> được inject bởi Hilt qua [AppModule].
 */
@Singleton
class AppPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        // ── Localization ──────────────────────────────────────────────────────
        /** Locale code của ngôn ngữ hiện tại. Giá trị: "vi" | "en" | "ru" */
        val KEY_LANGUAGE              = stringPreferencesKey("language")
        /** Mã tiền tệ đang dùng. Giá trị: "VND" | "USD" | "EUR" | "RUB" */
        val KEY_CURRENCY              = stringPreferencesKey("currency")

        // ── UI ────────────────────────────────────────────────────────────────
        /** true nếu đang bật chế độ tối (Dark Mode) */
        val KEY_DARK_MODE             = booleanPreferencesKey("dark_mode")

        // ── Onboarding flow ───────────────────────────────────────────────────
        /** true nếu người dùng đã hoàn thành màn hình chào mừng */
        val KEY_ONBOARDING_DONE       = booleanPreferencesKey("onboarding_done")
        /** true nếu người dùng đã nhập số dư ban đầu */
        val KEY_INITIAL_BALANCE_DONE  = booleanPreferencesKey("initial_balance_done")

        // ── Subscription ──────────────────────────────────────────────────────
        /** Gói đăng ký hiện tại. Giá trị: "FREE" | "ONE_TIME" | "MONTHLY" */
        val KEY_LICENSE               = stringPreferencesKey("license")

        // ── User profile ──────────────────────────────────────────────────────
        val KEY_USER_NAME             = stringPreferencesKey("user_name")
        /** true nếu wizard tạo quỹ đã được hoàn thành */
        val KEY_FUND_WIZARD_DONE      = booleanPreferencesKey("fund_wizard_done")

        // ── Số dư ban đầu ─────────────────────────────────────────────────────
        /**
         * Số tiền ban đầu người dùng khai báo khi lần đầu thiết lập.
         * Đây là baseline để tính tổng số dư:
         *   totalBalance = initialBalance + fundTotal + monthIncome - monthExpense
         */
        val KEY_INITIAL_BALANCE       = doublePreferencesKey("initial_balance")

        // ── Thu nhập cố định hàng tháng ───────────────────────────────────────
        /** Số tiền thu nhập cố định được cộng tự động mỗi tháng */
        val KEY_MONTHLY_INCOME        = doublePreferencesKey("monthly_income")
        /** Ngày trong tháng để cộng lương (1–28). Giới hạn 28 để tránh lỗi tháng ngắn */
        val KEY_MONTHLY_INCOME_DAY    = intPreferencesKey("monthly_income_day")
        /** Giờ trong ngày để cộng lương (0–23) */
        val KEY_MONTHLY_INCOME_HOUR   = intPreferencesKey("monthly_income_hour")
        /** Phút trong giờ để cộng lương (0–59, bước 5 phút) */
        val KEY_MONTHLY_INCOME_MINUTE = intPreferencesKey("monthly_income_minute")
        /** true nếu tính năng tự động cộng lương đang được bật */
        val KEY_MONTHLY_INCOME_ON     = booleanPreferencesKey("monthly_income_on")
        /**
         * Tháng gần nhất đã cộng lương, định dạng "YYYY-M" (vd: "2026-3").
         * Dùng để tránh cộng lương hai lần trong cùng một tháng.
         */
        val KEY_LAST_CREDITED_MONTH   = stringPreferencesKey("last_credited_month")
    }

    // ── Flows (read-only, reactive) ───────────────────────────────────────────

    val language: Flow<String>           = dataStore.data.map { it[KEY_LANGUAGE]              ?: "vi" }
    val currency: Flow<String>           = dataStore.data.map { it[KEY_CURRENCY]              ?: "VND" }
    val darkMode: Flow<Boolean>          = dataStore.data.map { it[KEY_DARK_MODE]             ?: false }
    val onboardingDone: Flow<Boolean>    = dataStore.data.map { it[KEY_ONBOARDING_DONE]       ?: false }
    val license: Flow<String>            = dataStore.data.map { it[KEY_LICENSE]               ?: "FREE" }
    val userName: Flow<String>           = dataStore.data.map { it[KEY_USER_NAME]             ?: "" }
    val fundWizardDone: Flow<Boolean>    = dataStore.data.map { it[KEY_FUND_WIZARD_DONE]      ?: false }
    val initialBalance: Flow<Double>     = dataStore.data.map { it[KEY_INITIAL_BALANCE]       ?: 0.0 }
    val initialBalanceDone: Flow<Boolean> = dataStore.data.map { it[KEY_INITIAL_BALANCE_DONE] ?: false }
    val monthlyIncome: Flow<Double>      = dataStore.data.map { it[KEY_MONTHLY_INCOME]        ?: 0.0 }
    val monthlyIncomeDay: Flow<Int>      = dataStore.data.map { it[KEY_MONTHLY_INCOME_DAY]    ?: 1 }
    val monthlyIncomeHour: Flow<Int>     = dataStore.data.map { it[KEY_MONTHLY_INCOME_HOUR]   ?: 8 }
    val monthlyIncomeMinute: Flow<Int>   = dataStore.data.map { it[KEY_MONTHLY_INCOME_MINUTE] ?: 0 }
    val monthlyIncomeOn: Flow<Boolean>   = dataStore.data.map { it[KEY_MONTHLY_INCOME_ON]     ?: false }
    val lastCreditedMonth: Flow<String>  = dataStore.data.map { it[KEY_LAST_CREDITED_MONTH]   ?: "" }

    // ── Setters (suspend, ghi vào DataStore) ──────────────────────────────────

    suspend fun setLanguage(lang: String)     = dataStore.edit { it[KEY_LANGUAGE] = lang }
    suspend fun setCurrency(currency: String) = dataStore.edit { it[KEY_CURRENCY] = currency }
    suspend fun setDarkMode(dark: Boolean)    = dataStore.edit { it[KEY_DARK_MODE] = dark }
    suspend fun setOnboardingDone()           = dataStore.edit { it[KEY_ONBOARDING_DONE] = true }
    suspend fun setLicense(license: String)   = dataStore.edit { it[KEY_LICENSE] = license }
    suspend fun setUserName(name: String)     = dataStore.edit { it[KEY_USER_NAME] = name }
    suspend fun setFundWizardDone()           = dataStore.edit { it[KEY_FUND_WIZARD_DONE] = true }
    suspend fun setInitialBalance(amount: Double) = dataStore.edit { it[KEY_INITIAL_BALANCE] = amount }
    suspend fun setInitialBalanceDone()           = dataStore.edit { it[KEY_INITIAL_BALANCE_DONE] = true }

    /**
     * Lưu toàn bộ cài đặt thu nhập hàng tháng trong một lần ghi duy nhất
     * để đảm bảo tính nguyên tử (atomic write).
     */
    suspend fun setMonthlyIncome(amount: Double, day: Int, hour: Int, minute: Int, enabled: Boolean) =
        dataStore.edit {
            it[KEY_MONTHLY_INCOME]        = amount
            it[KEY_MONTHLY_INCOME_DAY]    = day
            it[KEY_MONTHLY_INCOME_HOUR]   = hour
            it[KEY_MONTHLY_INCOME_MINUTE] = minute
            it[KEY_MONTHLY_INCOME_ON]     = enabled
        }

    /** Đánh dấu tháng đã được cộng lương để tránh double-credit. */
    suspend fun setLastCreditedMonth(yearMonth: String) =
        dataStore.edit { it[KEY_LAST_CREDITED_MONTH] = yearMonth }

    /**
     * Cộng thêm [delta] vào số dư hiện tại (atomic read-modify-write).
     * Dùng khi DailyBalanceWorker tự động cộng lương vào số dư.
     *
     * @param delta Số tiền cộng thêm (dương) hoặc trừ đi (âm).
     */
    suspend fun addToBalance(delta: Double) = dataStore.edit {
        val current = it[KEY_INITIAL_BALANCE] ?: 0.0
        it[KEY_INITIAL_BALANCE] = current + delta
    }
}
