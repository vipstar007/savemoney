package com.savemoney.app.ui.screens.funds

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.savemoney.app.data.local.entity.FundEntity
import com.savemoney.app.data.local.entity.TransactionEntity
import com.savemoney.app.ui.theme.*
import com.savemoney.app.utils.AppCurrency
import com.savemoney.app.utils.CurrencyFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FundDetailScreen(
    fundId: Long,
    onBack: () -> Unit,
    onTransfer: (Long) -> Unit = {},
    viewModel: FundDetailViewModel = hiltViewModel()
) {
    LaunchedEffect(fundId) { viewModel.setFundId(fundId) }

    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showDepositSheet  by remember { mutableStateOf(false) }
    var showWithdrawSheet by remember { mutableStateOf(false) }
    var sheetAmount by remember { mutableStateOf("") }
    var sheetNote   by remember { mutableStateOf("") }

    val fund     = state.fund
    val currency = AppCurrency.fromCode(state.currency)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkBackground, DarkSurface)))
    ) {
        if (state.isLoading || fund == null) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = PrimaryTeal
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                // ── Hero Header ───────────────────────────────────────────────
                item {
                    FundDetailHeader(
                        fund     = fund,
                        currency = currency,
                        onBack   = onBack
                    )
                }

                // ── Stats Row (tháng này) ──────────────────────────────────────
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatChip(
                            modifier = Modifier.weight(1f),
                            label    = "Nạp vào tháng này",
                            amount   = state.monthIncome,
                            currency = currency,
                            color    = PrimaryTeal
                        )
                        StatChip(
                            modifier = Modifier.weight(1f),
                            label    = "Rút ra tháng này",
                            amount   = state.monthExpense,
                            currency = currency,
                            color    = AccentRed
                        )
                    }
                }

                // ── Quick Actions ─────────────────────────────────────────────
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ActionButton(
                            modifier    = Modifier.weight(1f),
                            icon        = Icons.Default.Add,
                            label       = "Nạp tiền",
                            color       = PrimaryTeal,
                            onClick     = { sheetAmount = ""; sheetNote = ""; showDepositSheet = true }
                        )
                        ActionButton(
                            modifier    = Modifier.weight(1f),
                            icon        = Icons.Default.Remove,
                            label       = "Rút tiền",
                            color       = AccentRed,
                            onClick     = { sheetAmount = ""; sheetNote = ""; showWithdrawSheet = true }
                        )
                        ActionButton(
                            modifier    = Modifier.weight(1f),
                            icon        = Icons.Default.SwapHoriz,
                            label       = "Chuyển quỹ",
                            color       = SecondaryAmber,
                            onClick     = { onTransfer(fund.id) }
                        )
                    }
                }

                // ── Transaction History ───────────────────────────────────────
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Lịch sử giao dịch",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                if (state.transactions.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("📭", fontSize = 40.sp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Chưa có giao dịch nào",
                                    color = Color.White.copy(0.5f),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                } else {
                    items(state.transactions) { tx ->
                        TransactionRow(tx = tx, currency = currency)
                    }
                }
            }
        }
    }

    // ── Deposit Bottom Sheet ───────────────────────────────────────────────
    if (showDepositSheet) {
        FundAmountSheet(
            title        = "Nạp tiền vào quỹ",
            subtitle     = fund?.name ?: "",
            confirmLabel = "Nạp tiền",
            confirmColor = PrimaryTeal,
            currency     = currency,
            amount       = sheetAmount,
            note         = sheetNote,
            onAmountChange = { sheetAmount = it },
            onNoteChange   = { sheetNote = it },
            onDismiss    = { showDepositSheet = false },
            onConfirm    = {
                val amt = sheetAmount.toDoubleOrNull() ?: 0.0
                viewModel.deposit(
                    amount = amt, note = sheetNote,
                    onSuccess = {
                        showDepositSheet = false
                        Toast.makeText(context, "Đã nạp ${CurrencyFormatter.format(amt, currency)}", Toast.LENGTH_SHORT).show()
                    },
                    onError = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                )
            }
        )
    }

    // ── Withdraw Bottom Sheet ──────────────────────────────────────────────
    if (showWithdrawSheet) {
        FundAmountSheet(
            title        = "Rút tiền từ quỹ",
            subtitle     = fund?.name ?: "",
            confirmLabel = "Rút tiền",
            confirmColor = AccentRed,
            currency     = currency,
            amount       = sheetAmount,
            note         = sheetNote,
            onAmountChange = { sheetAmount = it },
            onNoteChange   = { sheetNote = it },
            onDismiss    = { showWithdrawSheet = false },
            onConfirm    = {
                val amt = sheetAmount.toDoubleOrNull() ?: 0.0
                viewModel.withdraw(
                    amount = amt, note = sheetNote,
                    onSuccess = {
                        showWithdrawSheet = false
                        Toast.makeText(context, "Đã rút ${CurrencyFormatter.format(amt, currency)}", Toast.LENGTH_SHORT).show()
                    },
                    onError = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                )
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Sub-composables
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FundDetailHeader(
    fund: FundEntity,
    currency: AppCurrency,
    onBack: () -> Unit
) {
    val progress by animateFloatAsState(
        targetValue  = if (fund.targetAmount > 0) (fund.currentAmount / fund.targetAmount).toFloat().coerceIn(0f, 1f) else 1f,
        animationSpec = tween(800),
        label        = "fund_progress"
    )
    val progressPercent = if (fund.targetAmount > 0)
        (fund.currentAmount / fund.targetAmount * 100).toInt() else 100

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF0F3460), DarkBackground))
            )
            .padding(bottom = 24.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Back button
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
            }

            Spacer(Modifier.height(8.dp))

            // Icon + Name
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(fund.icon, fontSize = 28.sp)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        fund.name,
                        style     = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color     = Color.White
                    )
                    val typeLabel = when (fund.fundType) {
                        "SAVING" -> "💎 Tiết kiệm"
                        "DAILY"  -> "🛒 Chi tiêu hàng ngày"
                        else     -> "📁 Cơ bản"
                    }
                    Text(typeLabel, fontSize = 12.sp, color = Color.White.copy(0.6f))
                }
            }

            Spacer(Modifier.height(24.dp))

            // Balance
            Text("Số dư hiện tại", fontSize = 12.sp, color = Color.White.copy(0.6f))
            Text(
                CurrencyFormatter.format(fund.currentAmount, currency),
                style     = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color     = PrimaryTeal
            )

            // Target + Progress
            if (fund.targetAmount > 0) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mục tiêu: ${CurrencyFormatter.format(fund.targetAmount, currency)}", fontSize = 12.sp, color = Color.White.copy(0.6f))
                    Text("$progressPercent%", fontSize = 12.sp, color = PrimaryTeal, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(listOf(PrimaryTeal, Color(0xFF6C63FF)))
                            )
                    )
                }
                // Deadline
                fund.deadline?.let { dl ->
                    Spacer(Modifier.height(6.dp))
                    val daysLeft = ((dl - System.currentTimeMillis()) / 86_400_000).toInt()
                    val deadlineText = when {
                        daysLeft < 0  -> "⏰ Đã hết hạn ${-daysLeft} ngày trước"
                        daysLeft == 0 -> "⏰ Hạn chót hôm nay!"
                        else          -> "⏰ Còn $daysLeft ngày"
                    }
                    Text(deadlineText, fontSize = 12.sp, color = if (daysLeft < 7) AccentRed else SecondaryAmber)
                }
            }

            // Allocation
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(0.08f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PieChart, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Phân bổ: ${String.format("%.1f", fund.allocationPercent)}% thu nhập hàng tháng",
                        fontSize = 12.sp,
                        color    = Color.White.copy(0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    modifier: Modifier,
    label: String,
    amount: Double,
    currency: AppCurrency,
    color: Color
) {
    Surface(
        modifier = modifier,
        shape    = RoundedCornerShape(12.dp),
        color    = DarkSurfaceVariant
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.sp, color = Color.White.copy(0.6f))
            Spacer(Modifier.height(4.dp))
            Text(
                CurrencyFormatter.formatCompact(amount, currency),
                fontWeight = FontWeight.Bold,
                color      = color,
                fontSize   = 14.sp
            )
        }
    }
}

@Composable
private fun ActionButton(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier  = modifier.clickable(onClick = onClick),
        shape     = RoundedCornerShape(12.dp),
        color     = color.copy(alpha = 0.12f),
        border    = androidx.compose.foundation.BorderStroke(1.dp, color.copy(0.4f))
    ) {
        Column(
            modifier            = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 11.sp, color = color, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun TransactionRow(tx: TransactionEntity, currency: AppCurrency) {
    val isIncome = tx.type == "INCOME"
    val color    = if (isIncome) PrimaryTeal else AccentRed
    val sign     = if (isIncome) "+" else "-"
    val dateStr  = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(tx.date))

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = DarkSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription  = null,
                    tint     = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    tx.note.ifBlank { if (isIncome) "Thu nhập" else "Chi tiêu" },
                    style     = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color     = Color.White
                )
                Text(dateStr, fontSize = 11.sp, color = Color.White.copy(0.5f))
            }
            Text(
                "$sign${CurrencyFormatter.format(tx.amount, currency)}",
                fontWeight = FontWeight.Bold,
                color      = color,
                fontSize   = 14.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FundAmountSheet(
    title: String,
    subtitle: String,
    confirmLabel: String,
    confirmColor: Color,
    currency: AppCurrency,
    amount: String,
    note: String,
    onAmountChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor   = DarkSurfaceVariant,
        sheetState       = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            Text(subtitle, fontSize = 13.sp, color = Color.White.copy(0.6f))
            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = amount,
                onValueChange = { onAmountChange(it.filter { c -> c.isDigit() }) },
                label  = { Text("Số tiền") },
                prefix = { Text(currency.symbol, color = confirmColor, fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors   = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = confirmColor,
                    unfocusedBorderColor = Color.White.copy(0.3f),
                    focusedTextColor     = Color.White,
                    unfocusedTextColor   = Color.White,
                    focusedLabelColor    = confirmColor
                ),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                label  = { Text("Ghi chú (tuỳ chọn)") },
                modifier = Modifier.fillMaxWidth(),
                colors   = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = confirmColor,
                    unfocusedBorderColor = Color.White.copy(0.3f),
                    focusedTextColor     = Color.White,
                    unfocusedTextColor   = Color.White,
                    focusedLabelColor    = confirmColor
                ),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick  = onConfirm,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(12.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = confirmColor),
                enabled  = amount.toDoubleOrNull()?.let { it > 0 } ?: false
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
