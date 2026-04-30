package com.savemoney.app.ui.screens.portfolio

import java.math.BigDecimal
import java.math.RoundingMode

// ─── Domain model ────────────────────────────────────────────────────────────

/**
 * Represents a single stock holding in the portfolio.
 *
 * @param stockCode   Ticker symbol, e.g. "FPT"
 * @param stockName   Display name, e.g. "FPT Corporation"
 * @param quantity    Number of shares held
 * @param avgPrice    Average cost per share (VND)
 * @param currentPrice Live market price per share (VND) — mocked for now
 */
data class StockHolding(
    val stockCode: String,
    val stockName: String,
    val quantity: Int,
    val avgPrice: BigDecimal,
    val currentPrice: BigDecimal
) {
    /** Total cost basis */
    val totalCost: BigDecimal get() = avgPrice.multiply(BigDecimal(quantity))

    /** Current market value */
    val marketValue: BigDecimal get() = currentPrice.multiply(BigDecimal(quantity))

    /** Absolute profit / loss (positive = profit, negative = loss) */
    val profitLoss: BigDecimal get() = marketValue.subtract(totalCost)

    /** Profit / loss as a percentage of cost: (P&L / cost) × 100 */
    val profitLossPercent: BigDecimal
        get() = if (totalCost.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO
                else profitLoss
                    .divide(totalCost, 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal("100"))
                    .setScale(2, RoundingMode.HALF_UP)

    val isProfit: Boolean get() = profitLoss >= BigDecimal.ZERO
}

// ─── Portfolio summary ────────────────────────────────────────────────────────

data class PortfolioSummary(
    val totalMarketValue: BigDecimal,
    val totalCost: BigDecimal,
    val totalProfitLoss: BigDecimal,
    val totalProfitLossPercent: BigDecimal,
    val isProfit: Boolean
)

// ─── UI state ─────────────────────────────────────────────────────────────────

sealed interface PortfolioUiState {
    /** First load in progress */
    data object Loading : PortfolioUiState

    /** Portfolio loaded — may be empty */
    data class Success(
        val holdings: List<StockHolding>,
        val summary: PortfolioSummary
    ) : PortfolioUiState

    /** HTTP / network error */
    data class Error(val message: String) : PortfolioUiState
}
