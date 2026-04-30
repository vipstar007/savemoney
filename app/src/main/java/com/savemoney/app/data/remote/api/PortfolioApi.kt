package com.savemoney.app.data.remote.api

import com.savemoney.app.data.remote.dto.PortfolioItemDto
import com.savemoney.app.data.remote.dto.TransactionHistoryDto
import com.savemoney.app.data.remote.dto.TransactionRequest
import com.savemoney.app.data.remote.dto.TransactionResultDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Retrofit interface for the StockMate backend.
 *
 * Base URL: https://<your-backend>/
 * All endpoints require a valid JWT in the Authorization header.
 * The [AuthInterceptor] attached to OkHttpClient handles header injection
 * automatically — callers do not need to pass the token manually.
 *
 * Endpoints:
 *   GET  /api/portfolio              → list of holdings with live P&L figures
 *   POST /api/portfolio/transaction  → execute a BUY or SELL
 *   GET  /api/transactions           → full trade history (paginated)
 */
interface PortfolioApi {

    /**
     * Returns all stock holdings for the authenticated user.
     * The backend calculates current_price, market_value, profit_loss,
     * and profit_loss_pct before responding.
     *
     * Maps to: GET /api/portfolio
     */
    @GET("api/portfolio")
    suspend fun getPortfolio(): List<PortfolioItemDto>

    /**
     * Executes a BUY or SELL transaction for the authenticated user.
     *
     * Business rules enforced server-side:
     *  - BUY: deducts cash, updates avg_price via volume-weighted average
     *  - SELL: reduces quantity, credits cash, returns realised_profit
     *  - Throws 422 if insufficient cash (BUY) or overselling (SELL)
     *
     * Maps to: POST /api/portfolio/transaction
     */
    @POST("api/portfolio/transaction")
    suspend fun executeTransaction(
        @Body request: TransactionRequest
    ): TransactionResultDto

    /**
     * Returns the full trade history for the authenticated user, newest-first.
     *
     * @param page 0-based page index (default 0)
     * @param size number of records per page (default 20, max 100)
     *
     * Maps to: GET /api/transactions
     */
    @GET("api/transactions")
    suspend fun getTransactions(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): List<TransactionHistoryDto>
}
