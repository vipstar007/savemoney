package com.savemoney.app.ui.screens.portfolio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.savemoney.app.ui.theme.*
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

// ─── Number formatting helpers ────────────────────────────────────────────────

private val vndFormat: NumberFormat by lazy {
    NumberFormat.getNumberInstance(Locale("vi", "VN")).apply {
        maximumFractionDigits = 0
    }
}

private fun BigDecimal.toVnd(): String = "${vndFormat.format(this)}₫"
private fun BigDecimal.toSignedVnd(): String =
    (if (this >= BigDecimal.ZERO) "+" else "") + "${vndFormat.format(this)}₫"
private fun BigDecimal.toSignedPercent(): String =
    (if (this >= BigDecimal.ZERO) "+" else "") + "${this}%"

// ─── Profit / loss color helpers ──────────────────────────────────────────────

private val ProfitGreen = Color(0xFF00C853)       // vivid profit green
private val LossRed     = Color(0xFFFF1744)        // vivid loss red
private val NeutralGray = Color(0xFF9E9E9E)        // breakeven

private fun pnlColor(isProfit: Boolean, isZero: Boolean): Color = when {
    isZero   -> NeutralGray
    isProfit -> ProfitGreen
    else     -> LossRed
}

// ─── Root composable ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioScreen(
    viewModel: PortfolioViewModel = hiltViewModel()
) {
    // ── Single collect call ────────────────────────────────────────────────────
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // ── React to transaction results via LaunchedEffect ───────────────────────
    LaunchedEffect(state.transactionState) {
        when (val tx = state.transactionState) {
            is TransactionUiState.Success -> {
                snackbarHostState.showSnackbar(
                    message  = tx.result.message.ifBlank { "Trade executed successfully" },
                    duration = SnackbarDuration.Short
                )
                viewModel.resetTransactionState()
            }
            is TransactionUiState.Error -> {
                snackbarHostState.showSnackbar(
                    message  = tx.message,
                    duration = SnackbarDuration.Long
                )
                viewModel.resetTransactionState()
            }
            else -> Unit
        }
    }

    Scaffold(
        topBar          = {
            PortfolioTopBar(onRefresh = viewModel::refresh)
        },
        snackbarHost    = { SnackbarHost(snackbarHostState) },
        containerColor  = DarkBackground
    ) { padding ->
        when (val ui = state.uiState) {
            is PortfolioUiState.Loading -> PortfolioLoadingState(Modifier.padding(padding))

            is PortfolioUiState.Error -> PortfolioErrorState(
                message  = ui.message,
                onRetry  = viewModel::retry,        // retry() shows skeleton again
                modifier = Modifier.padding(padding)
            )

            is PortfolioUiState.Success -> {
                val pullState = rememberPullToRefreshState()
                PullToRefreshBox(
                    state        = pullState,
                    isRefreshing = state.isRefreshing,   // driven by ViewModel, not local var
                    onRefresh    = viewModel::refresh,
                    modifier     = Modifier.padding(padding)
                ) {
                    PortfolioContent(
                        state     = ui,
                        onHoldingTap = viewModel::selectHolding
                    )
                }
            }
        }
    }
}


// ─── Top bar ─────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PortfolioTopBar(onRefresh: () -> Unit) {
    TopAppBar(
        title = {
            Text(
                text       = "My Portfolio",
                fontWeight = FontWeight.Bold,
                fontSize   = 20.sp,
                color      = DarkOnBackground
            )
        },
        actions = {
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh portfolio",
                    tint = PrimaryTeal
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = DarkSurface
        )
    )
}

// ─── Full content (summary + list) ───────────────────────────────────────────

@Composable
private fun PortfolioContent(
    state:        PortfolioUiState.Success,
    onHoldingTap: (StockHolding) -> Unit
) {
    LazyColumn(
        modifier            = Modifier.fillMaxSize(),
        contentPadding      = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // ── Summary card ──────────────────────────────────────────────────────
        item {
            SummaryCard(summary = state.summary)
        }

        // ── Section header ────────────────────────────────────────────────────
        item {
            Text(
                text     = "Holdings  (${state.holdings.size})",
                style    = MaterialTheme.typography.labelMedium,
                color    = DarkOnSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        // ── Holding rows ──────────────────────────────────────────────────────
        itemsIndexed(state.holdings, key = { _, h -> h.stockCode }) { index, holding ->
            AnimatedVisibility(
                visible = true,
                enter   = fadeIn(tween(300, delayMillis = index * 60)) +
                          slideInVertically(tween(300, delayMillis = index * 60)) { it / 4 }
            ) {
                HoldingCard(
                    holding      = holding,
                    onTap        = { onHoldingTap(holding) },
                    modifier     = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

// ─── Summary Card ─────────────────────────────────────────────────────────────

@Composable
private fun SummaryCard(summary: PortfolioSummary) {
    val isZero = summary.totalProfitLoss.compareTo(BigDecimal.ZERO) == 0
    val color  = pnlColor(summary.isProfit, isZero)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(GradientStart, GradientEnd))
            )
            .padding(horizontal = 20.dp, vertical = 28.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text  = "Total Portfolio Value",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
            Text(
                text       = summary.totalMarketValue.toVnd(),
                style      = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color      = Color.White
            )

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                // Cost basis
                Column {
                    Text(
                        text  = "Cost Basis",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    Text(
                        text  = summary.totalCost.toVnd(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }

                VerticalDivider(
                    modifier  = Modifier.height(36.dp),
                    color     = Color.White.copy(alpha = 0.3f),
                    thickness = 1.dp
                )

                // P&L badge
                Surface(
                    color  = color.copy(alpha = 0.18f),
                    shape  = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier          = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector        = when {
                                isZero         -> Icons.Default.TrendingFlat
                                summary.isProfit -> Icons.Default.TrendingUp
                                else           -> Icons.Default.TrendingDown
                            },
                            contentDescription = null,
                            tint               = color,
                            modifier           = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text       = summary.totalProfitLoss.toSignedVnd(),
                                style      = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color      = color
                            )
                            Text(
                                text  = summary.totalProfitLossPercent.toSignedPercent(),
                                style = MaterialTheme.typography.labelSmall,
                                color = color.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Holding Card ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HoldingCard(
    holding:  StockHolding,
    onTap:    () -> Unit,
    modifier: Modifier = Modifier
) {
    val isZero     = holding.profitLoss.compareTo(BigDecimal.ZERO) == 0
    val color      = pnlColor(holding.isProfit, isZero)
    val pnlIcon    = when {
        isZero         -> Icons.Default.TrendingFlat
        holding.isProfit -> Icons.Default.TrendingUp
        else           -> Icons.Default.TrendingDown
    }

    Card(
        onClick    = onTap,
        modifier   = modifier.fillMaxWidth(),
        shape      = RoundedCornerShape(16.dp),
        colors     = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        elevation  = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            // ── Left: ticker badge + name ─────────────────────────────────────
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier              = Modifier.weight(1f)
            ) {
                // Ticker pill
                Box(
                    modifier          = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(PrimaryPurple, PrimaryTeal))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text       = holding.stockCode.take(2),
                        style      = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color      = Color.White,
                        fontSize   = 11.sp
                    )
                }

                Column {
                    Text(
                        text       = holding.stockCode,
                        style      = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color      = DarkOnBackground
                    )
                    Text(
                        text     = holding.stockName,
                        style    = MaterialTheme.typography.bodySmall,
                        color    = DarkOnSurface.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text  = "${holding.quantity} shares · avg ${holding.avgPrice.toVnd()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkOnSurface.copy(alpha = 0.45f)
                    )
                }
            }

            // ── Right: prices + P&L ───────────────────────────────────────────
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Current price
                Text(
                    text       = holding.currentPrice.toVnd(),
                    style      = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color      = DarkOnBackground
                )
                // Market value
                Text(
                    text  = holding.marketValue.toVnd(),
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkOnSurface.copy(alpha = 0.55f)
                )
                // P&L chip
                Surface(
                    color = color.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier          = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector        = pnlIcon,
                            contentDescription = null,
                            tint               = color,
                            modifier           = Modifier.size(12.dp)
                        )
                        Text(
                            text       = holding.profitLossPercent.toSignedPercent(),
                            style      = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color      = color
                        )
                    }
                }
            }
        }

        // ── Bottom accent bar ─────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            color.copy(alpha = 0.0f),
                            color.copy(alpha = 0.7f),
                            color.copy(alpha = 0.0f)
                        )
                    )
                )
        )
    }
}

// ─── Loading skeleton ─────────────────────────────────────────────────────────

@Composable
private fun PortfolioLoadingState(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val alpha by infiniteTransition.animateFloat(
        initialValue   = 0.3f,
        targetValue    = 0.7f,
        animationSpec  = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label          = "shimmerAlpha"
    )

    LazyColumn(
        modifier            = modifier.fillMaxSize(),
        contentPadding      = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Summary skeleton
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DarkSurfaceVariant.copy(alpha = alpha))
            )
        }
        // Holding skeletons
        items(5) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DarkSurfaceVariant.copy(alpha = alpha))
            )
        }
    }
}

// ─── Error state ──────────────────────────────────────────────────────────────

@Composable
private fun PortfolioErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier         = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier            = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector        = Icons.Default.TrendingDown,
                contentDescription = null,
                tint               = LossRed,
                modifier           = Modifier.size(56.dp)
            )
            Text(
                text      = "Failed to load portfolio",
                style     = MaterialTheme.typography.titleMedium,
                color     = DarkOnBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text      = message,
                style     = MaterialTheme.typography.bodySmall,
                color     = DarkOnSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                colors  = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text("Retry")
            }
        }
    }
}
