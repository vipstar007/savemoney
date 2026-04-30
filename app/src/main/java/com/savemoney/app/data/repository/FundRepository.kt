package com.savemoney.app.data.repository

import com.savemoney.app.data.local.dao.FundDao
import com.savemoney.app.data.local.entity.FundEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * FundRepository – Tầng trung gian giữa ViewModel và FundDao.
 *
 * Đây là nơi duy nhất trong app được phép truy cập trực tiếp [FundDao].
 * Các ViewModel chỉ tương tác với data qua Repository này.
 *
 * ### Pattern được áp dụng:
 * - Các query trả về [Flow] (reactive) để UI tự động cập nhật
 * - Các thao tác write dùng `suspend fun` để chạy trên coroutine
 *
 * @param dao FundDao được inject bởi Hilt qua Room Database
 */
@Singleton
class FundRepository @Inject constructor(
    private val dao: FundDao
) {
    // ── Read (reactive Flow) ───────────────────────────────────────────────────

    /** Toàn bộ danh sách quỹ, sắp xếp theo tên A→Z. Tự cập nhật khi DB thay đổi. */
    fun getAllFunds(): Flow<List<FundEntity>> = dao.getAllFunds()

    /** Chỉ quỹ gốc (parentId IS NULL), sắp xếp theo ngày tạo. */
    fun getRootFunds(): Flow<List<FundEntity>> = dao.getRootFunds()

    /** Quỹ con của một quỹ cha cụ thể. */
    fun getChildFunds(parentId: Long): Flow<List<FundEntity>> = dao.getChildFunds(parentId)

    /**
     * Tổng số dư của tất cả quỹ (SUM currentAmount).
     * Trả về null nếu không có quỹ nào, caller cần dùng `?: 0.0`.
     */
    fun getTotalBalance(): Flow<Double?> = dao.getTotalFundBalance()

    // ── Read (one-shot suspend) ────────────────────────────────────────────────

    /** Lấy một quỹ theo ID. Trả về null nếu không tìm thấy. */
    suspend fun getFundById(id: Long): FundEntity? = dao.getFundById(id)

    /**
     * Tìm quỹ theo vai trò logic (fundRole).
     * Dùng để thay thế hard-code tên quỹ.
     * @param role "NEEDS" | "WANTS" | "SAVINGS" | "EMERGENCY" | "INVEST"
     */
    suspend fun getFundByRole(role: String): FundEntity? = dao.getFundByRole(role)

    /**
     * Lấy danh sách quỹ đang bật thông báo hàng ngày.
     * Dùng bởi [DailyBalanceWorker] để gửi push notification.
     */
    suspend fun getFundsWithNotification(): List<FundEntity> = dao.getFundsWithNotification()

    // ── Write ──────────────────────────────────────────────────────────────────

    /** Thêm quỹ mới. Trả về ID auto-generated của quỹ vừa tạo. */
    suspend fun insertFund(fund: FundEntity): Long = dao.insert(fund)

    /** Thêm nhiều quỹ cùng lúc – dùng khi setup Fund Wizard. */
    suspend fun insertAll(funds: List<FundEntity>) = dao.insertAll(funds)

    /** Cập nhật thông tin quỹ (tên, icon, mục tiêu, phân bổ...). */
    suspend fun updateFund(fund: FundEntity) = dao.update(fund)

    /** Xóa một quỹ hoàn toàn khỏi database. */
    suspend fun deleteFund(fund: FundEntity) = dao.delete(fund)

    /**
     * Cộng thêm [amount] vào [currentAmount] của quỹ theo ID.
     * Dùng khi phân bổ lương hoặc chuyển tiền vào quỹ.
     */
    suspend fun addToFund(fundId: Long, amount: Double) = dao.addToFund(fundId, amount)

    /**
     * Trừ [amount] khỏi [currentAmount] của quỹ theo ID.
     * **Lưu ý**: Không kiểm tra số dư âm ở Repository level – UI/ViewModel cần validate.
     */
    suspend fun deductFromFund(fundId: Long, amount: Double) = dao.deductFromFund(fundId, amount)

    // ── Business Logic ─────────────────────────────────────────────────────────

    /**
     * Phân bổ [totalSalary] vào tất cả quỹ gốc theo tỷ lệ [allocationPercent].
     * Ví dụ: lương 10,000,000đ + quỹ 50% → cộng 5,000,000đ vào quỹ đó.
     *
     * @param totalSalary Tổng số tiền cần phân bổ
     * @return Danh sách (FundEntity, số tiền đã cộng) – dùng để ghi transaction lịch sử
     */
    suspend fun distributeSalary(totalSalary: Double): List<Pair<FundEntity, Double>> {
        val roots = dao.getRootFunds().first()
        return roots.map { fund ->
            val portion = totalSalary * (fund.allocationPercent / 100.0)
            dao.addToFund(fund.id, portion)
            Pair(fund, portion)
        }
    }

    /**
     * Chuyển [amount] từ quỹ [fromId] sang quỹ [toId] một cách nguyên tử.
     * Cả hai thao tác trừ và cộng chạy trong cùng một coroutine.
     *
     * @throws IllegalArgumentException nếu quỹ nguồn không đủ số dư
     */
    suspend fun transferBetweenFunds(fromId: Long, toId: Long, amount: Double) {
        val source = dao.getFundById(fromId)
            ?: throw IllegalArgumentException("Không tìm thấy quỹ nguồn.")
        if (source.currentAmount < amount) {
            throw IllegalArgumentException(
                "Quỹ '${source.name}' không đủ số dư. Hiện có: ${source.currentAmount}."
            )
        }
        dao.deductFromFund(fromId, amount)
        dao.addToFund(toId, amount)
    }
}

