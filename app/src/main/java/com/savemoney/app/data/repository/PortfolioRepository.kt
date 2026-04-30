package com.savemoney.app.data.repository

import com.savemoney.app.data.remote.api.PortfolioApi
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
 * Repository that fetches portfolio data from the remote API and maps it to
 * the UI domain model.
 *
 * This layer is the single source of truth for portfolio data.
 * Future enhancement: add a local Room cache with a stale-while-revalidate
 * strategy here without touching the ViewModel or UI.
 */
@Singleton
class PortfolioRepository @Inject constructor(
    private val portfolioApi: PortfolioApi
) {

    // ─── GET /api/portfolio ───────────────────────────────────────────────────

    /**
     * Loads all stock holdings for the authenticated user.
     *
     * @return [Result.success] with mapped [StockHolding] list on success.
     * @return [Result.failure] with a user-friendly [PortfolioException] on error.
     */
    suspend fun getPortfolio(): Result<List<StockHolding>> = runCatching {
        portfolioApi.getPortfolio().map { dto ->
            StockHolding(
                stockCode    = dto.stockCode,
                stockName    = dto.stockName,
                quantity     = dto.quantity,
                avgPrice     = BigDecimal.valueOf(dto.avgPrice),
                currentPrice = BigDecimal.valueOf(dto.currentPrice)
                // profit_loss and pct are derived properties on StockHolding;
                // the backend values are ignored intentionally — single source of truth
            )
        }
    }.mapFailure()

    // ─── POST /api/portfolio/transaction ──────────────────────────────────────

    /**
     * Executes a BUY or SELL transaction.
     *
     * @return [Result.success] with [TransactionResultDto] on 2xx.
     * @return [Result.failure] with a user-friendly [PortfolioException] on error,
     *         including 422 business-rule violations from the backend.
     */
    suspend fun executeTransaction(request: TransactionRequest): Result<TransactionResultDto> =
        runCatching {
            portfolioApi.executeTransaction(request)
        }.mapFailure()

    // ─── Error mapping ────────────────────────────────────────────────────────

    /** Translates raw exceptions into user-readable [PortfolioException]s. */
    private fun <T> Result<T>.mapFailure(): Result<T> = this.recoverCatching { cause ->
        throw when (cause) {
            is HttpException -> {
                val code = cause.code()
                val serverMsg = runCatching {
                    cause.response()?.errorBody()?.string() ?: "Server error $code"
                }.getOrDefault("Server error $code")
                when (code) {
                    401  -> PortfolioException.Unauthorized
                    422  -> PortfolioException.BusinessRule(serverMsg)
                    in 500..599 -> PortfolioException.ServerError(code)
                    else -> PortfolioException.Unknown(serverMsg)
                }
            }
            is UnknownHostException,
            is SocketTimeoutException -> PortfolioException.NetworkUnavailable
            else -> PortfolioException.Unknown(cause.message ?: "Unexpected error")
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Domain exceptions
// ─────────────────────────────────────────────────────────────────────────────

sealed class PortfolioException(message: String) : Exception(message) {
    /** 401 — token expired or invalid; caller should navigate to login */
    data object Unauthorized : PortfolioException("Session expired. Please log in again.")
    /** 422 — backend business rule violated (insufficient cash, oversell, etc.) */
    class BusinessRule(msg: String) : PortfolioException(msg)
    /** 5xx server error */
    class ServerError(code: Int) : PortfolioException("Server error ($code). Try again later.")
    /** No internet / DNS failure / timeout */
    data object NetworkUnavailable : PortfolioException("No internet connection.")
    /** Anything else */
    class Unknown(msg: String) : PortfolioException(msg)
}
