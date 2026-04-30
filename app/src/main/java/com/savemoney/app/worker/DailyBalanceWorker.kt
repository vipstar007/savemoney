package com.savemoney.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.savemoney.app.data.preferences.AppPreferences
import com.savemoney.app.data.repository.FundRepository
import com.savemoney.app.data.repository.TransactionRepository
import com.savemoney.app.data.local.entity.TransactionEntity
import com.savemoney.app.utils.AppCurrency
import com.savemoney.app.utils.CurrencyFormatter
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.Calendar

/**
 * DailyBalanceWorker – Worker chạy hàng ngày để:
 * 1. **Tự động cộng thu nhập hàng tháng** vào số dư người dùng (nếu đã đến ngày và giờ)
 * 2. **Gửi thông báo số dư** cho các quỹ đang bật tính năng theo dõi hàng ngày
 *
 * ### Cách hoạt động:
 * Worker được lên lịch chạy lúc 8:00 sáng mỗi ngày bởi [SaveMoneyApp].
 * Khi chạy, nó kiểm tra:
 * - Hôm nay có phải ngày lương không
 * - Giờ hiện tại có ≥ giờ cài đặt không
 * - Tháng này đã được cộng lương chưa (guard double-credit)
 *
 * ### Tại sao dùng WorkManager:
 * WorkManager đảm bảo worker chạy ngay cả khi app bị kill,
 * có retry logic tích hợp, và không bị ảnh hưởng bởi Doze mode.
 *
 * @param fundRepository Truy cập danh sách quỹ cần gửi thông báo
 * @param prefs          Đọc cài đặt thu nhập và số dư người dùng
 */
@HiltWorker
class DailyBalanceWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val prefs: AppPreferences,
    private val fundRepository: FundRepository,
    private val transactionRepository: TransactionRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val notifManager = applicationContext
            .getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Tạo notification channel (Android 8+ yêu cầu)
        createNotificationChannel(notifManager)

        // Bước 1: Thử cộng thu nhập định kỳ vào số dư
        tryAutoCredit(notifManager)

        // Bước 2: Gửi thông báo số dư cho các quỹ có bật theo dõi hàng ngày
        val fundsToNotify = fundRepository.getFundsWithNotification()
        fundsToNotify.forEachIndexed { index, fund ->
            val balanceText = CurrencyFormatter.format(fund.currentAmount, AppCurrency.VND)
            val message = if (fund.currentAmount < fund.notifyThreshold) {
                "⚠️ Quỹ ${fund.name} còn $balanceText, thấp hơn mức cảnh báo!"
            } else {
                "💰 Quỹ ${fund.name} hiện có $balanceText"
            }
            notifManager.notify(
                NOTIF_BASE_ID + index,  // mỗi quỹ dùng 1 notification ID riêng
                NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("SaveMoney – Cập nhật Quỹ")
                    .setContentText(message)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .build()
            )
        }
        return Result.success()
    }

    /**
     * Kiểm tra và thực hiện cộng thu nhập hàng tháng vào số dư nếu đủ điều kiện.
     *
     * **Điều kiện để cộng lương:**
     * 1. Tính năng enabled = true
     * 2. Số tiền lương > 0
     * 3. Ngày hiện tại ≥ ngày lương đã cài
     * 4. Giờ hiện tại ≥ giờ lương đã cài
     * 5. Tháng này chưa được cộng (lastCreditedMonth ≠ "YYYY-M" hiện tại)
     *
     * Guard chống double-credit bằng cách lưu "YYYY-M" sau khi cộng.
     * Ví dụ: "2026-3" cho tháng 3 năm 2026.
     *
     * @param notifManager NotificationManager để gửi thông báo sau khi cộng
     */
    private suspend fun tryAutoCredit(notifManager: NotificationManager) {
        // Kiểm tra điều kiện cơ bản
        val enabled = prefs.monthlyIncomeOn.first()
        if (!enabled) return

        val income = prefs.monthlyIncome.first()
        if (income <= 0) return

        val day    = prefs.monthlyIncomeDay.first()
        val hour   = prefs.monthlyIncomeHour.first()
        val minute = prefs.monthlyIncomeMinute.first()
        val lastCredited = prefs.lastCreditedMonth.first()

        val now = Calendar.getInstance()
        // Key tháng theo format "YYYY-M" (không dùng MM để tránh vấn đề leading zero)
        val currentYearMonth = "${now.get(Calendar.YEAR)}-${now.get(Calendar.MONTH) + 1}"

        // Guard: đã cộng tháng này rồi → bỏ qua
        if (lastCredited == currentYearMonth) return

        val currentDay    = now.get(Calendar.DAY_OF_MONTH)
        val currentHour   = now.get(Calendar.HOUR_OF_DAY)
        val currentMinute = now.get(Calendar.MINUTE)

        // Kiểm tra đã đến ngày lương chưa
        val isPayday    = currentDay >= day
        // Kiểm tra đã đến giờ lương chưa
        val isAfterTime = (currentHour > hour) || (currentHour == hour && currentMinute >= minute)

        if (!isPayday || !isAfterTime) return

        // ✅ Đủ điều kiện – thực hiện cộng lương vào số dư
        prefs.addToBalance(income)
        prefs.setLastCreditedMonth(currentYearMonth)

        // 🔀 Phân bổ lương vào từng quỹ gốc theo % allocationPercent
        try {
            val distributions = fundRepository.distributeSalary(income)
            distributions.forEach { (fund, portion) ->
                transactionRepository.addTransaction(
                    TransactionEntity(
                        amount     = portion,
                        type       = "INCOME",
                        categoryId = 1L,
                        fundId     = fund.id,
                        note       = "Lương tháng tự động → ${fund.name}"
                    )
                )
            }
        } catch (_: Exception) { /* Không để lỗi phân bổ quỹ chặn cộng lương */ }

        // Gửi thông báo xác nhận
        val currency = AppCurrency.fromCode(prefs.currency.first())
        notifManager.notify(
            INCOME_NOTIF_ID,
            NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("💵 Thu nhập tháng đã được cộng!")
                .setContentText("+${CurrencyFormatter.formatCompact(income, currency)} đã phân bổ vào các quỹ")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
        )
    }

    /**
     * Tạo Notification Channel cho Android 8.0+ (API 26+).
     * Trên Android < 8, notification channel không tồn tại và lệnh này được bỏ qua.
     */
    private fun createNotificationChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Cập nhật Quỹ",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Thông báo số dư quỹ hàng ngày và thu nhập tháng"
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        /** ID của notification channel – phải unique trong app */
        const val CHANNEL_ID     = "fund_balance_channel"
        /** Base ID cho thông báo quỹ; mỗi quỹ sẽ dùng NOTIF_BASE_ID + index */
        const val NOTIF_BASE_ID  = 1000
        /** ID cố định cho thông báo cộng lương (có thể overwrite lần cộng trước) */
        const val INCOME_NOTIF_ID = 999
    }
}
