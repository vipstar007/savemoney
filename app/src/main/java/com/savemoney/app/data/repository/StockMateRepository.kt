package com.savemoney.app.data.repository

import com.savemoney.app.data.remote.api.PortfolioApi
import com.savemoney.app.data.remote.dto.TransactionHistoryDto
import com.savemoney.app.data.remote.dto.TransactionRequest
import com.savemoney.app.data.remote.dto.TransactionResultDto
import com.savemoney.app.ui.screens.portfolio.StockHolding
import retrofit2.HttpException
import java.math.BigDecimal
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * StockMateRepository — single source of truth for all StockMate API data:
 *   - GET  /api/portfolio             → [getPortfolio]
 *   - POST /api/portfolio/transaction → [executeTransaction]
 *   - GET  /api/transactions          → [getTransactions]
 *
 * Every method returns [Result], so callers never need to catch exceptions.
 * Error details are mapped to [StockMateException] for user-friendly messages.
 */
@Singleton
class StockMateRepository @Inject constructor(
    private val api: PortfolioApi
) {

    // ── GET /api/portfolio ────────────────────────────────────────────────────

    /**
     * Fetches the authenticated user's stock holdings.
     * Maps raw DTOs to [StockHolding] domain models.
     */
    suspend fun getPortfolio(): Result<List<StockHolding>> = runCatching {
        api.getPortfolio().map { dto ->
            StockHolding(
                stockCode    = dto.stockCode,
                stockName    = dto.stockName,
                quantity     = dto.quantity,
                avgPrice     = BigDecimal.valueOf(dto.avgPrice),
                currentPrice = BigDecimal.valueOf(dto.currentPrice)
            )
        }
    }.mapError()

    // ── POST /api/portfolio/transaction ───────────────────────────────────────

    /**
     * Submits a BUY or SELL transaction.
     * Returns the raw [TransactionResultDto] — the ViewModel decides how to
     * present it.
     */
    suspend fun executeTransaction(request: TransactionRequest): Result<TransactionResultDto> =
        runCatching {
            api.executeTransaction(request)
        }.mapError()

    // ── GET /api/transactions ─────────────────────────────────────────────────

    /**
     * Returns a page of the user's trade history, newest-first.
     *
     * @param page 0-based page index
     * @param size records per page (backend caps at 100)
     */
    suspend fun getTransactions(
        page: Int = 0,
        size: Int = 20
    ): Result<List<TransactionHistoryDto>> = runCatching {
        api.getTransactions(page = page, size = size)
    }.mapError()

    // ── Error mapping ─────────────────────────────────────────────────────────

    /**
     * Converts raw exceptions to typed [StockMateException]s.
     * Keeps callers decoupled from Retrofit/OkHttp internals.
     */
    private fun <T> Result<T>.mapError(): Result<T> = recoverCatching { cause ->
        throw when (cause) {
            is HttpException -> {
                val code = cause.code()
                val body = runCatching {
                    cause.response()?.errorBody()?.string() ?: "Server error $code"
                }.getOrDefault("Server error $code")
                when (code) {
                    401          -> StockMateException.Unauthorized
                    422          -> StockMateException.BusinessRule(body)
                    in 500..599  -> StockMateException.ServerError(code)
                    else         -> StockMateException.Unknown(body)
                }
            }
            is UnknownHostException,
            is SocketTimeoutException -> StockMateException.NetworkUnavailable
            else                      -> StockMateException.Unknown(cause.message ?: "Unexpected error")
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Domain exceptions
// ─────────────────────────────────────────────────────────────────────────────

sealed class StockMateException(message: String) : Exception(message) {
    /** 401 — JWT expired or missing; navigate to login */
    data object Unauthorized : StockMateException("Session expired. Please log in again.")
    /** 422 — business rule violated (insufficient cash, overselling, etc.) */
    class BusinessRule(msg: String) : StockMateException(msg)
    /** 5xx server-side error */
    class ServerError(code: Int) : StockMateException("Server error ($code). Try again later.")
    /** No internet / DNS failure / timeout */
    data object NetworkUnavailable : StockMateException("No internet connection.")
    /** Any other unexpected error */
    class Unknown(msg: String) : StockMateException(msg)
}
