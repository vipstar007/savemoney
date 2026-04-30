package com.savemoney.app.ui.screens.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.savemoney.app.R
import com.savemoney.app.data.local.entity.FundEntity
import com.savemoney.app.data.local.entity.TransactionEntity
import com.savemoney.app.ui.theme.*
import com.savemoney.app.utils.AppCurrency
import com.savemoney.app.utils.CurrencyFormatter
import kotlin.math.min

// ─── Chart colour palette ─────────────────────────────────────────────────────

private val ChartColors = listOf(
    Color(0xFF6C63FF), Color(0xFF3ECFCF), Color(0xFFFFB347),
    Color(0xFF4CAF50), Color(0xFFEF5350), Color(0xFF29B6F6),
    Color(0xFFAB47BC), Color(0xFFFF7043)
)

// ─── Screen ───────────────────────────────────────────────────────────────────

@Composable
fun HomeScreen(
    onAddTransaction: () -> Unit,
    onViewAll: () -> Unit,
    onViewStats: () -> Unit,
    onSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val currency = AppCurrency.fromCode(state.currency)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkBackground, DarkSurface)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            // ── Total Balance Card ─────────────────────────────────────────
            BalanceHeaderCard(
                balance = state.totalBalance,
                currency = currency,
                onAddTransaction = onAddTransaction,
                onSettings = onSettings
            )

            Spacer(Modifier.height(16.dp))

            // ── Income / Expense ──────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IncomeExpenseCard(
                    label = stringResource(R.string.home_income),
                    amount = state.monthIncome,
                    currency = currency,
                    isIncome = true,
                    modifier = Modifier.weight(1f)
                )
                IncomeExpenseCard(
                    label = stringResource(R.string.home_expense),
                    amount = state.monthExpense,
                    currency = currency,
                    isIncome = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(20.dp))

            // ── Income vs Expense Bar Chart ────────────────────────────────
            if (state.monthIncome > 0 || state.monthExpense > 0) {
                SectionHeader(title = stringResource(R.string.stats_income_vs_expense), onAction = null)
                Spacer(Modifier.height(8.dp))
                IncomeExpenseBarChart(
                    income = state.monthIncome,
                    expense = state.monthExpense,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(20.dp))
            }

            // ── Fund Distribution Donut ───────────────────────────────────
            if (state.funds.isNotEmpty()) {
                SectionHeader(title = stringResource(R.string.fund_title), onAction = null)
                Spacer(Modifier.height(8.dp))
                FundDonutChart(
                    funds = state.funds,
                    currency = currency,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(20.dp))
            }

            // ── Fund Progress Bars ─────────────────────────────────────────
            if (state.funds.isNotEmpty()) {
                SectionHeader(title = "Tiến độ quỹ", onAction = null)
                Spacer(Modifier.height(8.dp))
                state.funds.take(4).forEach { fund ->
                    FundProgressRow(fund = fund, currency = currency)
                }
                Spacer(Modifier.height(8.dp))
            }

            // ── Recent Transactions ───────────────────────────────────────
            SectionHeader(
                title = stringResource(R.string.home_recent_transactions),
                onAction = { onViewAll() }
            )
            Spacer(Modifier.height(8.dp))
            if (state.recentTransactions.isEmpty()) {
                EmptyState()
            } else {
                state.recentTransactions.forEach { tx ->
                    TransactionRow(tx = tx, currency = currency)
                }
            }
        }

        // FAB
        FloatingActionButton(
            onClick = onAddTransaction,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = PrimaryTeal
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
        }
    }
}

// ─── Balance Header ───────────────────────────────────────────────────────────

@Composable
fun BalanceHeaderCard(
    balance: Double,
    currency: AppCurrency,
    onAddTransaction: () -> Unit,
    onSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(PrimaryPurple.copy(0.8f), DarkBackground)))
            .padding(horizontal = 20.dp, vertical = 28.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.home_total_balance),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(0.7f)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = CurrencyFormatter.formatCompact(balance, currency),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                fontSize = 34.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.home_this_month),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(0.55f)
            )
        }
        // Settings icon – top-right corner
        IconButton(
            onClick = onSettings,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = Color.White.copy(0.8f)
            )
        }
    }
}

// ─── Income / Expense Cards ───────────────────────────────────────────────────

@Composable
fun IncomeExpenseCard(
    label: String,
    amount: Double,
    currency: AppCurrency,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val color = if (isIncome) AccentGreen else AccentRed
    val icon  = if (isIncome) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown

    Surface(shape = RoundedCornerShape(16.dp), color = DarkSurfaceVariant, modifier = modifier) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = color.copy(0.15f), modifier = Modifier.size(36.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.6f))
                Text(
                    CurrencyFormatter.formatCompact(amount, currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
    }
}

// ─── Income vs Expense Bar Chart ──────────────────────────────────────────────

@Composable
fun IncomeExpenseBarChart(income: Double, expense: Double, modifier: Modifier = Modifier) {
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(income, expense) { animProgress.animateTo(1f, tween(900, easing = EaseOutCubic)) }

    val total = maxOf(income, expense, 1.0)
    val incomeRatio = (income / total * animProgress.value).toFloat()
    val expenseRatio = (expense / total * animProgress.value).toFloat()

    Surface(shape = RoundedCornerShape(16.dp), color = DarkSurfaceVariant, modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Income bar
            BarRow(label = "Thu nhập", ratio = incomeRatio, color = AccentGreen)
            Spacer(Modifier.height(12.dp))
            // Expense bar
            BarRow(label = "Chi tiêu", ratio = expenseRatio, color = AccentRed)
        }
    }
}

@Composable
fun BarRow(label: String, ratio: Float, color: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(0.7f))
            Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = color)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(DarkSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(ratio)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(0.7f), color)))
            )
        }
    }
}

// ─── Fund Donut Chart ─────────────────────────────────────────────────────────

@Composable
fun FundDonutChart(funds: List<FundEntity>, currency: AppCurrency, modifier: Modifier = Modifier) {
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(funds) { animProgress.animateTo(1f, tween(1000, easing = EaseOutCubic)) }

    val total = funds.sumOf { it.currentAmount }.coerceAtLeast(1.0)

    Surface(shape = RoundedCornerShape(16.dp), color = DarkSurfaceVariant, modifier = modifier) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Donut
            androidx.compose.foundation.Canvas(
                modifier = Modifier.size(130.dp)
            ) {
                val stroke = Stroke(width = 28.dp.toPx(), cap = StrokeCap.Round)
                var startAngle = -90f
                funds.forEachIndexed { i, fund ->
                    val sweep = (fund.currentAmount / total * 360 * animProgress.value).toFloat()
                    drawArc(
                        color = ChartColors[i % ChartColors.size],
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke,
                        topLeft = Offset(stroke.width / 2, stroke.width / 2),
                        size = Size(size.width - stroke.width, size.height - stroke.width)
                    )
                    startAngle += sweep + 2f
                }
            }
            Spacer(Modifier.width(16.dp))
            // Legend
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                funds.take(5).forEachIndexed { i, fund ->
                    val pct = (fund.currentAmount / total * 100).toInt()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(ChartColors[i % ChartColors.size])
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${fund.name} ($pct%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// ─── Fund Progress Row ─────────────────────────────────────────────────────────

@Composable
fun FundProgressRow(fund: FundEntity, currency: AppCurrency) {
    val progress = if (fund.targetAmount > 0)
        (fund.currentAmount / fund.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
    val progressColor = when {
        progress < 0.3f -> ProgressLow
        progress < 0.7f -> ProgressMedium
        else -> ProgressHigh
    }
    val animProg = remember { Animatable(0f) }
    LaunchedEffect(progress) { animProg.animateTo(progress, tween(800, easing = EaseOutCubic)) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(fund.icon, fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        fund.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                Text(
                    "${(animProg.value * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = progressColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(DarkSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animProg.value)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Brush.horizontalGradient(listOf(progressColor.copy(0.6f), progressColor)))
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    CurrencyFormatter.formatCompact(fund.currentAmount, currency),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(0.6f)
                )
                Text(
                    "/ ${CurrencyFormatter.formatCompact(fund.targetAmount, currency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(0.4f)
                )
            }
        }
    }
}

// ─── Recent Transaction Row ───────────────────────────────────────────────────

@Composable
fun TransactionRow(tx: TransactionEntity, currency: AppCurrency) {
    val isIncome = tx.type == "INCOME"
    val color = if (isIncome) AccentGreen else AccentRed
    val icon  = if (isIncome) Icons.Default.ArrowCircleUp else Icons.Default.ArrowCircleDown

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = color.copy(0.12f), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    tx.note.ifBlank { if (isIncome) "Thu nhập" else "Chi tiêu" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(tx.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(0.5f)
                )
            }
            Text(
                "${if (isIncome) "+" else "-"}${CurrencyFormatter.formatCompact(tx.amount, currency)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

@Composable
fun SectionHeader(title: String, onAction: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        if (onAction != null) {
            TextButton(onClick = onAction) {
                Text(stringResource(R.string.home_see_all), style = MaterialTheme.typography.labelMedium, color = PrimaryTeal)
            }
        }
    }
}

@Composable
fun EmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("💸", fontSize = 40.sp)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.home_no_transactions), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(0.5f))
        }
    }
}
