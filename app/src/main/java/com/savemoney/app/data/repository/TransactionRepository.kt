package com.savemoney.app.data.repository

import com.savemoney.app.data.local.dao.TransactionDao
import com.savemoney.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * TransactionRepository – Tầng trung gian giữa ViewModel và TransactionDao.
 *
 * Quản lý tất cả giao dịch thu/chi trong app. Mỗi giao dịch có type
 * là "INCOME" (thu nhập) hoặc "EXPENSE" (chi tiêu).
 *
 * ### Các loại query:
 * - Query đầy đủ: [getAllTransactions] – dùng ở màn hình Transactions
 * - Query theo khoảng thời gian: [getTransactionsByDateRange] – dùng ở Statistics
 * - Query tổng hợp: [getTotalIncomeInRange], [getTotalExpenseInRange] – dùng ở Home Dashboard
 * - Query gần đây: [getRecentTransactions] – dùng để hiển thị 5 giao dịch mới nhất ở Home
 *
 * @param dao TransactionDao được inject bởi Hilt qua Room Database
 */
@Singleton
class TransactionRepository @Inject constructor(
    private val dao: TransactionDao
) {
    // ── Read (reactive Flow) ───────────────────────────────────────────────────

    /** Toàn bộ giao dịch, sắp xếp theo thời gian mới nhất trước. */
    fun getAllTransactions(): Flow<List<TransactionEntity>> = dao.getAllTransactions()

    /**
     * Giao dịch trong khoảng thời gian cụ thể.
     * Dùng ở màn hình Thống kê để lọc theo tháng/quý/năm.
     *
     * @param startMs Timestamp bắt đầu (milliseconds từ epoch)
     * @param endMs   Timestamp kết thúc (milliseconds từ epoch)
     */
    fun getTransactionsByDateRange(startMs: Long, endMs: Long): Flow<List<TransactionEntity>> =
        dao.getTransactionsByDateRange(startMs, endMs)

    /**
     * Giới hạn [limit] giao dịch gần nhất.
     * Mặc định 10, dùng ở Home để hiển thị 5 giao dịch gần đây.
     *
     * @param limit Số lượng tối đa giao dịch trả về (default = 10)
     */
    fun getRecentTransactions(limit: Int = 10): Flow<List<TransactionEntity>> =
        dao.getRecentTransactions(limit)

    /**
     * Tất cả giao dịch liên quan đến một quỹ cụ thể.
     * Dùng trong FundDetailScreen để hiển thị lịch sử của quỹ đó.
     *
     * @param fundId ID của quỹ cần xem lịch sử
     */
    fun getTransactionsByFund(fundId: Long): Flow<List<TransactionEntity>> =
        dao.getTransactionsByFund(fundId)

    // ── Aggregate queries ──────────────────────────────────────────────────────

    /**
     * Tổng thu nhập (type = "INCOME") trong khoảng thời gian.
     * Trả về null nếu không có giao dịch, caller cần dùng `?: 0.0`.
     * Dùng ở HomeViewModel để tính thu nhập tháng hiện tại.
     *
     * @param startMs Timestamp bắt đầu tháng
     * @param endMs   Timestamp cuối tháng
     */
    fun getTotalIncomeInRange(startMs: Long, endMs: Long): Flow<Double?> =
        dao.getTotalIncomeInRange(startMs, endMs)

    /**
     * Tổng chi tiêu (type = "EXPENSE") trong khoảng thời gian.
     * Trả về null nếu không có giao dịch. Dùng ở HomeViewModel.
     *
     * @param startMs Timestamp bắt đầu tháng
     * @param endMs   Timestamp cuối tháng
     */
    fun getTotalExpenseInRange(startMs: Long, endMs: Long): Flow<Double?> =
        dao.getTotalExpenseInRange(startMs, endMs)

    // ── Write ──────────────────────────────────────────────────────────────────

    /** Thêm giao dịch mới. Trả về ID auto-generated. */
    suspend fun addTransaction(transaction: TransactionEntity): Long = dao.insert(transaction)

    /** Cập nhật giao dịch (sửa số tiền, ghi chú, loại...). */
    suspend fun updateTransaction(transaction: TransactionEntity) = dao.update(transaction)

    /** Xóa một giao dịch. */
    suspend fun deleteTransaction(transaction: TransactionEntity) = dao.delete(transaction)

    /** Xóa giao dịch theo ID – dùng khi không có entity object trong tay. */
    suspend fun deleteTransactionById(id: Long) = dao.deleteById(id)
}
