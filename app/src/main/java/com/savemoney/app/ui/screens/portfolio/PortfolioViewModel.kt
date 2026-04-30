package com.savemoney.app.ui.screens.portfolio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savemoney.app.data.remote.dto.TransactionRequest
import com.savemoney.app.data.remote.dto.TransactionResultDto
import com.savemoney.app.data.remote.dto.TransactionType
import com.savemoney.app.data.repository.PortfolioException
import com.savemoney.app.data.repository.PortfolioRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

// ─────────────────────────────────────────────────────────────────────────────
// PortfolioViewModel
// ─────────────────────────────────────────────────────────────────────────────

/**
 * ViewModel for the Portfolio screen.
 *
 * ## StateFlow design
 *
 * Three independent flows cover distinct concerns:
 *
 * ```
 * uiState          : PortfolioUiState        — Loading / Success / Error
 * isRefreshing     : Boolean                 — pull-to-refresh spinner
 * transactionState : TransactionUiState      — Idle / Loading / Success / Error
 * selectedHolding  : StockHolding?           — stock chosen for the trade sheet
 * ```
 *
 * The UI collects [viewState] — a single combined snapshot — so it only needs
 * one `collectAsStateWithLifecycle` call and recomposes atomically.
 *
 * ## Loading vs isRefreshing
 *
 * | Action              | Loading skeleton | isRefreshing spinner |
 * |---------------------|-----------------|----------------------|
 * | Cold start / retry  | ✅              | —                    |
 * | Pull-to-refresh     | —               | ✅                   |
 *
 * This prevents the list from vanishing during a background refresh.
 */
@HiltViewModel
class PortfolioViewModel @Inject constructor(
    private val repository: PortfolioRepository
) : ViewModel() {

    // ─── Private mutable state ────────────────────────────────────────────────

    private val _uiState = MutableStateFlow<PortfolioUiState>(PortfolioUiState.Loading)
    private val _isRefreshing = MutableStateFlow(false)
    private val _transactionState = MutableStateFlow<TransactionUiState>(TransactionUiState.Idle)
    private val _selectedHolding = MutableStateFlow<StockHolding?>(null)

    // ─── Public read-only state ───────────────────────────────────────────────

    /**
     * Primary holdings state.
     * - [PortfolioUiState.Loading]  — full-screen skeleton on cold start / retry
     * - [PortfolioUiState.Success]  — holdings list + portfolio summary
     * - [PortfolioUiState.Error]    — user-readable message + retry available
     */
    val uiState: StateFlow<PortfolioUiState> = _uiState.asStateFlow()

    /**
     * True only during pull-to-refresh (not during cold-start loading).
     * Drive the [PullToRefreshBox] indicator from this, not from [uiState].
     */
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /**
     * State of the in-flight BUY / SELL request.
     * Resets to [TransactionUiState.Idle] after the caller calls [resetTransactionState].
     */
    val transactionState: StateFlow<TransactionUiState> = _transactionState.asStateFlow()

    /**
     * The holding the user has tapped — drives a detail / trade bottom sheet.
     * Null when no sheet is open.
     */
    val selectedHolding: StateFlow<StockHolding?> = _selectedHolding.asStateFlow()

    /**
     * Combined snapshot consumed by the composable.
     * Uses [combine] so all four flows are read atomically under a single
     * `collectAsStateWithLifecycle` call.
     *
     * ```kotlin
     * val state by viewModel.viewState.collectAsStateWithLifecycle()
     * PullToRefreshBox(isRefreshing = state.isRefreshing, ...) {
     *     when (val s = state.uiState) { ... }
     * }
     * ```
     */
    val viewState: StateFlow<PortfolioViewState> = combine(
        _uiState,
        _isRefreshing,
        _transactionState,
        _selectedHolding
    ) { uiState, refreshing, txState, selected ->
        PortfolioViewState(
            uiState          = uiState,
            isRefreshing     = refreshing,
            transactionState = txState,
            selectedHolding  = selected
        )
    }.stateIn(
        scope            = viewModelScope,
        started          = SharingStarted.WhileSubscribed(5_000),
        initialValue     = PortfolioViewState()
    )

    // ─── Initialisation ───────────────────────────────────────────────────────

    init {
        loadPortfolio(showSkeleton = true)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Public actions
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Triggered by pull-to-refresh.
     * Shows the spinner without clearing the existing list.
     */
    fun refresh() = loadPortfolio(showSkeleton = false)

    /**
     * Triggered by the retry button on the Error state.
     * Shows the full-screen skeleton again.
     */
    fun retry() = loadPortfolio(showSkeleton = true)

    /**
     * Opens the trade / detail bottom sheet for [holding].
     */
    fun selectHolding(holding: StockHolding) {
        _selectedHolding.value = holding
    }

    /**
     * Closes the trade / detail bottom sheet.
     */
    fun clearSelectedHolding() {
        _selectedHolding.value = null
    }

    /**
     * Executes a BUY order for the selected holding.
     *
     * @param stockCode ticker, e.g. "FPT"
     * @param quantity  number of shares
     * @param price     execution price per share (VND)
     */
    fun buy(stockCode: String, quantity: Int, price: Double) =
        executeTransaction(stockCode, TransactionType.BUY, quantity, price)

    /**
     * Executes a SELL order for the selected holding.
     *
     * @param stockCode ticker, e.g. "FPT"
     * @param quantity  number of shares
     * @param price     execution price per share (VND)
     */
    fun sell(stockCode: String, quantity: Int, price: Double) =
        executeTransaction(stockCode, TransactionType.SELL, quantity, price)

    /**
     * Resets [transactionState] to [TransactionUiState.Idle].
     * Call this after consuming a Success or Error result (e.g. after showing
     * a Snackbar and dismissing the trade sheet).
     */
    fun resetTransactionState() {
        _transactionState.value = TransactionUiState.Idle
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private — portfolio loading
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * @param showSkeleton if true, transitions to [PortfolioUiState.Loading] before
     *                     fetching (cold-start / retry). If false, sets [isRefreshing]
     *                     to true instead (pull-to-refresh path).
     */
    private fun loadPortfolio(showSkeleton: Boolean) {
        viewModelScope.launch {
            if (showSkeleton) {
                _uiState.value = PortfolioUiState.Loading
            } else {
                _isRefreshing.value = true
            }

            repository.getPortfolio().fold(
                onSuccess = { holdings ->
                    _uiState.value = PortfolioUiState.Success(
                        holdings = holdings,
                        summary  = buildSummary(holdings)
                    )
                },
                onFailure = { cause ->
                    // On refresh failure keep the current list visible; only switch
                    // to Error state on a cold-start failure (when there's nothing to show).
                    if (showSkeleton || _uiState.value is PortfolioUiState.Loading) {
                        _uiState.value = PortfolioUiState.Error(cause.toUserMessage())
                    }
                    // else: keep the stale list on screen; the Snackbar will surface
                    // the error via transactionState or a separate one-shot event.
                }
            )

            _isRefreshing.value = false
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private — transaction execution
    // ─────────────────────────────────────────────────────────────────────────

    private fun executeTransaction(
        stockCode: String,
        type:      TransactionType,
        quantity:  Int,
        price:     Double
    ) {
        viewModelScope.launch {
            _transactionState.value = TransactionUiState.Loading

            val request = TransactionRequest(
                stockCode = stockCode,
                type      = type,
                quantity  = quantity,
                price     = price
            )

            repository.executeTransaction(request).fold(
                onSuccess = { result ->
                    _transactionState.value = TransactionUiState.Success(result)
                    _selectedHolding.value = null        // auto-close trade sheet
                    loadPortfolio(showSkeleton = false)  // refresh list silently
                },
                onFailure = { cause ->
                    _transactionState.value = TransactionUiState.Error(cause.toUserMessage())
                }
            )
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private — helpers
    // ─────────────────────────────────────────────────────────────────────────

    private fun buildSummary(holdings: List<StockHolding>): PortfolioSummary {
        val totalCost  = holdings.fold(BigDecimal.ZERO) { acc, h -> acc + h.totalCost }
        val totalValue = holdings.fold(BigDecimal.ZERO) { acc, h -> acc + h.marketValue }
        val totalPnL   = totalValue - totalCost
        val pnlPct     = if (totalCost.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO
                         else totalPnL
                             .divide(totalCost, 6, RoundingMode.HALF_UP)
                             .multiply(BigDecimal("100"))
                             .setScale(2, RoundingMode.HALF_UP)

        return PortfolioSummary(
            totalMarketValue       = totalValue,
            totalCost              = totalCost,
            totalProfitLoss        = totalPnL,
            totalProfitLossPercent = pnlPct,
            isProfit               = totalPnL >= BigDecimal.ZERO
        )
    }

    /** Maps domain exceptions to user-readable strings. */
    private fun Throwable.toUserMessage(): String = when (this) {
        is PortfolioException.Unauthorized       -> message ?: "Session expired. Please log in again."
        is PortfolioException.BusinessRule       -> message ?: "Transaction rejected by server."
        is PortfolioException.ServerError        -> message ?: "Server error. Try again later."
        is PortfolioException.NetworkUnavailable -> message ?: "No internet connection."
        else                                     -> message ?: "Something went wrong."
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Combined view state (consumed by PortfolioScreen in a single collect call)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Atomic snapshot of everything the Portfolio screen needs.
 * Produced by [PortfolioViewModel.viewState] via [combine].
 */
data class PortfolioViewState(
    val uiState:          PortfolioUiState   = PortfolioUiState.Loading,
    val isRefreshing:     Boolean            = false,
    val transactionState: TransactionUiState = TransactionUiState.Idle,
    val selectedHolding:  StockHolding?      = null
)

// ─────────────────────────────────────────────────────────────────────────────
// Transaction UI state
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Tracks the lifecycle of a single BUY or SELL request.
 *
 * ```
 * Idle ──► Loading ──► Success  (call resetTransactionState() to return to Idle)
 *                 └──► Error    (call resetTransactionState() to return to Idle)
 * ```
 */
sealed interface TransactionUiState {

    /** Default — no trade request in flight. */
    data object Idle : TransactionUiState

    /** A BUY or SELL HTTP request is in-flight. Disable the submit button. */
    data object Loading : TransactionUiState

    /**
     * Trade executed successfully.
     * @param result Server response with total amount and cash balance after trade.
     */
    data class Success(val result: TransactionResultDto) : TransactionUiState

    /**
     * Trade failed.
     * @param message Human-readable reason (business rule or network error).
     */
    data class Error(val message: String) : TransactionUiState
}
