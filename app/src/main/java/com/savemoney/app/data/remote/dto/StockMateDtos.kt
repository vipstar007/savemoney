package com.savemoney.app.data.remote.dto

import com.google.gson.annotations.SerializedName

// ─────────────────────────────────────────────────────────────────────────────
// StockMate — Transaction History DTOs
// Mirrors: GET /api/transactions (server-side transaction log)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * A single transaction record returned by GET /api/transactions.
 *
 * The backend returns the full trade history for the authenticated user,
 * newest-first. Both BUY and SELL appear in the same list.
 */
data class TransactionHistoryDto(
    @SerializedName("transaction_id")   val transactionId: Long,
    @SerializedName("stock_code")       val stockCode: String,
    @SerializedName("type")             val type: String,           // "BUY" | "SELL"
    @SerializedName("quantity")         val quantity: Int,
    @SerializedName("price")            val price: Double,
    @SerializedName("total_amount")     val totalAmount: Double,
    @SerializedName("realised_profit")  val realisedProfit: Double?,  // non-null on SELL
    @SerializedName("cash_balance")     val cashBalance: Double,
    @SerializedName("created_at")       val createdAt: String          // ISO-8601
)
