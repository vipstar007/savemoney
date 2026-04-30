package com.savemoney.app.ui.screens.funds

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.savemoney.app.ui.theme.*
import com.savemoney.app.utils.AppCurrency
import com.savemoney.app.utils.CurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalarySetupScreen(
    onSaved: () -> Unit,
    onBack: () -> Unit,
    viewModel: SalarySetupViewModel = hiltViewModel()
) {
    val state   by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val currency = AppCurrency.fromCode(state.currency)

    // Local editable state
    var amountText   by remember(state.salaryAmount) {
        mutableStateOf(if (state.salaryAmount > 0) state.salaryAmount.toLong().toString() else "")
    }
    var selectedDay  by remember(state.dayOfMonth) { mutableIntStateOf(state.dayOfMonth) }
    var selectedHour by remember(state.hour)        { mutableIntStateOf(state.hour) }
    var selectedMin  by remember(state.minute)      { mutableIntStateOf(state.minute) }
    var enabled      by remember(state.enabled)     { mutableStateOf(state.enabled) }
    var showPreview  by remember { mutableStateOf(false) }
    var showError    by remember { mutableStateOf(false) }

    val parsedAmount  = amountText.toDoubleOrNull() ?: 0.0
    val previewItems  = remember(amountText, state.rootFunds) { viewModel.calcPreview(parsedAmount) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkBackground, DarkSurface)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // ── Header ────────────────────────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "Thiết lập Thu nhập",
                    style     = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color     = Color.White
                )
            }
            Text(
                "Cấu hình lương để app tự động phân bổ vào các quỹ mỗi tháng.",
                fontSize = 13.sp,
                color    = Color.White.copy(0.6f),
                modifier = Modifier.padding(start = 52.dp)
            )

            Spacer(Modifier.height(24.dp))

            // ── Enable toggle ───────────────────────────────────────────────
            Surface(shape = RoundedCornerShape(14.dp), color = DarkSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoMode, null, tint = PrimaryTeal, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tự động phân bổ lương", style = MaterialTheme.typography.bodyLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Phân bổ vào quỹ đúng ngày giờ đã đặt", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(0.5f))
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryTeal)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Amount ───────────────────────────────────────────────────────
            SectionLabel2(icon = Icons.Default.AttachMoney, title = "Số tiền thu nhập")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() }; showError = false; showPreview = false },
                prefix        = { Text(currency.symbol, color = PrimaryTeal, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                placeholder   = { Text("0", style = MaterialTheme.typography.headlineSmall) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError    = showError,
                supportingText = if (showError) {{ Text("Nhập số tiền hợp lệ", color = MaterialTheme.colorScheme.error) }} else null,
                shape  = RoundedCornerShape(14.dp),
                colors = salaryOutlinedColors(),
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = Color.White),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))

            // ── Day of month ─────────────────────────────────────────────────
            SectionLabel2(icon = Icons.Default.CalendarMonth, title = "Ngày phân bổ mỗi tháng")
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(14.dp), color = DarkSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Ngày $selectedDay hàng tháng", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Text("Ngày $selectedDay", color = PrimaryTeal, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value    = selectedDay.toFloat(),
                        onValueChange = { selectedDay = it.toInt() },
                        valueRange = 1f..28f, steps = 26,
                        colors = SliderDefaults.colors(thumbColor = PrimaryTeal, activeTrackColor = PrimaryTeal, inactiveTrackColor = DarkSurface)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ngày 1", fontSize = 11.sp, color = Color.White.copy(0.4f))
                        Text("Ngày 28", fontSize = 11.sp, color = Color.White.copy(0.4f))
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Time ─────────────────────────────────────────────────────────
            SectionLabel2(icon = Icons.Default.Schedule, title = "Giờ phân bổ")
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(14.dp), color = DarkSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        String.format("%02d:%02d", selectedHour, selectedMin),
                        style    = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color    = PrimaryTeal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Giờ ($selectedHour)", fontSize = 12.sp, color = Color.White.copy(0.6f))
                    Slider(
                        value    = selectedHour.toFloat(),
                        onValueChange = { selectedHour = it.toInt() },
                        valueRange = 0f..23f, steps = 22,
                        colors = SliderDefaults.colors(thumbColor = PrimaryTeal, activeTrackColor = PrimaryTeal, inactiveTrackColor = DarkSurface)
                    )
                    Text("Phút ($selectedMin)", fontSize = 12.sp, color = Color.White.copy(0.6f))
                    Slider(
                        value    = selectedMin.toFloat(),
                        onValueChange = { selectedMin = (it.toInt() / 5) * 5 },
                        valueRange = 0f..55f, steps = 10,
                        colors = SliderDefaults.colors(thumbColor = PrimaryTeal, activeTrackColor = PrimaryTeal, inactiveTrackColor = DarkSurface)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Preview Allocation ────────────────────────────────────────────
            if (parsedAmount > 0 && state.rootFunds.isNotEmpty()) {
                OutlinedButton(
                    onClick  = { showPreview = !showPreview },
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(12.dp),
                    border   = androidx.compose.foundation.BorderStroke(1.dp, PrimaryTeal)
                ) {
                    Icon(
                        if (showPreview) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        null, tint = PrimaryTeal, modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (showPreview) "Ẩn preview phân bổ" else "Xem preview phân bổ",
                        color = PrimaryTeal, fontWeight = FontWeight.SemiBold
                    )
                }

                AnimatedVisibility(
                    visible = showPreview,
                    enter   = expandVertically() + fadeIn()
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        shape    = RoundedCornerShape(14.dp),
                        color    = DarkSurfaceVariant
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Phân bổ ${CurrencyFormatter.formatCompact(parsedAmount, currency)}", fontWeight = FontWeight.Bold, color = Color.White)
                            Spacer(Modifier.height(12.dp))
                            previewItems.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(item.fund.icon, fontSize = 16.sp)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.fund.name, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Medium)
                                        Text("${String.format("%.1f", item.fund.allocationPercent)}%", fontSize = 11.sp, color = Color.White.copy(0.5f))
                                    }
                                    Text(
                                        CurrencyFormatter.formatCompact(item.amount, currency),
                                        color  = PrimaryTeal,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                                if (previewItems.last() != item) {
                                    HorizontalDivider(color = Color.White.copy(0.06f))
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick  = {
                                    viewModel.distributeNow(
                                        parsedAmount,
                                        onSuccess = { Toast.makeText(context, "Đã phân bổ lương vào các quỹ!", Toast.LENGTH_SHORT).show() },
                                        onError   = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape    = RoundedCornerShape(10.dp),
                                border   = androidx.compose.foundation.BorderStroke(1.dp, SecondaryAmber)
                            ) {
                                Icon(Icons.Default.FlashOn, null, tint = SecondaryAmber, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Phân bổ ngay bây giờ", color = SecondaryAmber, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // ── Save ──────────────────────────────────────────────────────────
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0) { showError = true; return@Button }
                    viewModel.save(amount, selectedDay, selectedHour, selectedMin, enabled,
                        onSuccess = {
                            Toast.makeText(context, "Đã lưu cài đặt thu nhập", Toast.LENGTH_SHORT).show()
                            onSaved()
                        },
                        onError = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                    )
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape    = RoundedCornerShape(14.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = PrimaryTeal)
            ) {
                Icon(Icons.Default.Save, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Lưu cài đặt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionLabel2(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = PrimaryTeal, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, color = PrimaryTeal, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun salaryOutlinedColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor   = PrimaryTeal,
    unfocusedBorderColor = Color.White.copy(0.3f),
    focusedTextColor     = Color.White,
    unfocusedTextColor   = Color.White,
    cursorColor          = PrimaryTeal,
    focusedLabelColor    = PrimaryTeal
)
