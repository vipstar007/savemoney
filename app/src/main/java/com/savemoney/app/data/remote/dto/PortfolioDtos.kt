package com.savemoney.app.data.remote.dto

import com.google.gson.annotations.SerializedName

// ─────────────────────────────────────────────────────────────────────────────
// Portfolio DTOs  (mirrors Spring Boot backend response shape)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Single stock holding returned by GET /api/portfolio.
 *
 * Field names use @SerializedName so the data class keeps Kotlin conventions
 * while Gson maps the snake_case JSON keys the backend sends.
 */
data class PortfolioItemDto(
    @SerializedName("stock_code")     val stockCode: String,
    @SerializedName("stock_name")     val stockName: String,          // enriched display name
    @SerializedName("quantity")       val quantity: Int,
    @SerializedName("avg_price")      val avgPrice: Double,
    @SerializedName("current_price")  val currentPrice: Double,
    @SerializedName("market_value")   val marketValue: Double,
    @SerializedName("profit_loss")    val profitLoss: Double,
    @SerializedName("profit_loss_pct") val profitLossPct: Double      // backend pre-calculates this
)

// ─────────────────────────────────────────────────────────────────────────────
// Transaction DTOs
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Request body for POST /api/portfolio/transaction.
 */
data class TransactionRequest(
    @SerializedName("stock_code") val stockCode: String,
    @SerializedName("type")       val type: TransactionType,
    @SerializedName("quantity")   val quantity: Int,
    @SerializedName("price")      val price: Double               // execute price per share
)

enum class TransactionType { BUY, SELL }

/**
 * Response returned after a successful transaction.
 */
data class TransactionResultDto(
    @SerializedName("stock_code")        val stockCode: String,
    @SerializedName("type")              val type: String,
    @SerializedName("quantity")          val quantity: Int,
    @SerializedName("price")             val price: Double,
    @SerializedName("total_amount")      val totalAmount: Double,
    @SerializedName("realised_profit")   val realisedProfit: Double?,   // non-null on SELL
    @SerializedName("cash_balance_after") val cashBalanceAfter: Double,
    @SerializedName("message")           val message: String
)

// ─────────────────────────────────────────────────────────────────────────────
// Generic API error wrapper  (matches GlobalExceptionHandler.buildResponse)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Shape of every error body sent by the Spring Boot backend.
 * Retrofit's ErrorBodyConverter parses this when status ≠ 2xx.
 */
data class ApiErrorDto(
    @SerializedName("timestamp") val timestamp: String,
    @SerializedName("status")    val status: Int,
    @SerializedName("error")     val error: String,
    @SerializedName("message")   val message: String,
    @SerializedName("details")   val details: Map<String, String>? = null
)
