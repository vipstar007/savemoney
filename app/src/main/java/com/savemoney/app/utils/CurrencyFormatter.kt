package com.savemoney.app.utils

import java.text.NumberFormat
import java.util.Locale

/**
 * AppCurrency – Enum đại diện cho các loại tiền tệ được hỗ trợ trong app.
 *
 * Mỗi enum entry chứa tất cả thông tin cần thiết để format số tiền
 * theo đúng quy tắc của từng quốc gia / tiền tệ.
 *
 * ### Tiền tệ hỗ trợ:
 * | Enum  | Code | Symbol | Vị trí ký hiệu | Số thập phân |
 * |-------|------|--------|----------------|--------------|
 * | VND   | VND  | ₫      | Sau số         | 0            |
 * | USD   | USD  | $      | Trước số       | 2            |
 * | EUR   | EUR  | €      | Trước số       | 2            |
 * | RUB   | RUB  | ₽      | Sau số         | 2            |
 *
 * @param code          Mã ISO 4217 của tiền tệ (vd: "VND")
 * @param symbol        Ký hiệu tiền tệ (vd: "₫", "$")
 * @param locale        Locale để format số theo quy tắc địa phương (dấu phẩy, chấm...)
 * @param decimalPlaces Số chữ số thập phân (VND = 0 vì không có xu)
 * @param symbolAfter   true nếu ký hiệu đặt SAU số (VND, RUB); false nếu đặt TRƯỚC (USD, EUR)
 */
enum class AppCurrency(
    val code: String,
    val symbol: String,
    val locale: Locale,
    val decimalPlaces: Int,
    val symbolAfter: Boolean
) {
    /** Đồng Việt Nam – không có số thập phân, ký hiệu ₫ đặt sau */
    VND("VND", "₫", Locale("vi", "VN"), 0, true),
    /** Đô la Mỹ – 2 số thập phân, ký hiệu $ đặt trước */
    USD("USD", "$", Locale.US, 2, false),
    /** Euro – 2 số thập phân, ký hiệu € đặt trước */
    EUR("EUR", "€", Locale.GERMANY, 2, false),
    /** Rúp Nga – 2 số thập phân, ký hiệu ₽ đặt sau */
    RUB("RUB", "₽", Locale("ru", "RU"), 2, true);

    companion object {
        /**
         * Tìm [AppCurrency] theo mã code.
         * Nếu không tìm thấy (vd: code không hợp lệ), fallback về [VND].
         *
         * @param code Mã tiền tệ (vd: "USD", "EUR")
         * @return [AppCurrency] tương ứng, hoặc [VND] nếu không tìm thấy
         */
        fun fromCode(code: String) = values().firstOrNull { it.code == code } ?: VND
    }
}

/**
 * CurrencyFormatter – Cung cấp các hàm format số tiền theo đúng tiền tệ.
 *
 * ### Hai kiểu format:
 * - [format] : Format đầy đủ, dùng dấu phân cách hàng nghìn theo locale
 * - [formatCompact] : Format rút gọn với hậu tố K/M/B (dùng cho số lớn trong chart/card)
 *
 * ### Ví dụ:
 * ```kotlin
 * CurrencyFormatter.format(1_500_000.0, AppCurrency.VND)    // "1.500.000 ₫"
 * CurrencyFormatter.formatCompact(1_500_000.0, AppCurrency.VND) // "1.5M ₫"
 * CurrencyFormatter.format(99.99, AppCurrency.USD)          // "$99.99"
 * CurrencyFormatter.formatCompact(1_200.0, AppCurrency.USD) // "$1.2K"
 * ```
 */
object CurrencyFormatter {

    /**
     * Format số tiền đầy đủ với dấu phân cách hàng nghìn và ký hiệu tiền tệ.
     * Dùng locale của tiền tệ để đảm bảo đúng quy tắc địa phương
     * (vd: VND dùng dấu chấm, USD dùng dấu phẩy).
     *
     * @param amount   Số tiền cần format
     * @param currency Tiền tệ xác định locale và ký hiệu
     * @return String đã format, ký hiệu ở đúng vị trí theo [AppCurrency.symbolAfter]
     */
    fun format(amount: Double, currency: AppCurrency): String {
        val formatter = NumberFormat.getNumberInstance(currency.locale).apply {
            minimumFractionDigits = currency.decimalPlaces
            maximumFractionDigits = currency.decimalPlaces
        }
        val formatted = formatter.format(amount)
        return if (currency.symbolAfter) "$formatted ${currency.symbol}"
        else "${currency.symbol}$formatted"
    }

    /**
     * Format số tiền rút gọn với hậu tố K/M/B.
     * Phù hợp để hiển thị trong card, chart, balance header nơi không gian hạn chế.
     *
     * **Ngưỡng rút gọn:**
     * - ≥ 1,000,000,000 → chia 1B, hậu tố "B"
     * - ≥ 1,000,000     → chia 1M, hậu tố "M"
     * - ≥ 1,000         → chia 1K, hậu tố "K"
     * - < 1,000         → dùng [format] đầy đủ
     *
     * @param amount   Số tiền cần format
     * @param currency Tiền tệ xác định ký hiệu
     * @return String rút gọn, ví dụ "15.5M ₫" hoặc "1.2K $"
     */
    fun formatCompact(amount: Double, currency: AppCurrency): String {
        val (value, suffix) = when {
            amount >= 1_000_000_000 -> Pair(amount / 1_000_000_000, "B")
            amount >= 1_000_000     -> Pair(amount / 1_000_000, "M")
            amount >= 1_000         -> Pair(amount / 1_000, "K")
            else                    -> Pair(amount, "")
        }
        // Nếu không có hậu tố, dùng format đầy đủ để giữ đúng định dạng
        val formatted = if (suffix.isEmpty()) format(value, currency)
        else "%.1f%s".format(value, suffix)

        return if (suffix.isEmpty()) formatted
        else if (currency.symbolAfter) "$formatted ${currency.symbol}"
        else "${currency.symbol}$formatted"
    }
}
