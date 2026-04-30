package com.savemoney.app.ui.screens.monthlyincome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.savemoney.app.ui.theme.*
import com.savemoney.app.utils.AppCurrency

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyIncomeSetupScreen(
    onBack: () -> Unit,
    viewModel: MonthlyIncomeViewModel = hiltViewModel()
) {
    val saved by viewModel.state.collectAsState()
    val currency = AppCurrency.fromCode(saved.currency)

    var amountText by remember(saved.amount) {
        mutableStateOf(if (saved.amount > 0) saved.amount.toLong().toString() else "")
    }
    var selectedDay    by remember(saved.day)    { mutableIntStateOf(saved.day) }
    var selectedHour   by remember(saved.hour)   { mutableIntStateOf(saved.hour) }
    var selectedMinute by remember(saved.minute) { mutableIntStateOf(saved.minute) }
    var enabled        by remember(saved.enabled){ mutableStateOf(saved.enabled) }
    var showError      by remember { mutableStateOf(false) }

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
            // ── Header ──────────────────────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Thu nhập cố định hàng tháng",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Thiết lập lương hoặc thu nhập định kỳ. App sẽ tự động cộng vào số dư của bạn vào ngày và giờ đã chọn.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(0.6f),
                modifier = Modifier.padding(start = 52.dp)
            )

            Spacer(Modifier.height(24.dp))

            // ── Enable toggle ───────────────────────────────────────────────
            Surface(shape = RoundedCornerShape(14.dp), color = DarkSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AutoMode, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tự động cộng lương", style = MaterialTheme.typography.bodyLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Cộng thu nhập vào số dư đúng ngày giờ", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(0.5f))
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
            SectionLabel(icon = Icons.Default.AttachMoney, title = "Số tiền thu nhập")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() }; showError = false },
                prefix = { Text(currency.symbol, color = PrimaryTeal, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                placeholder = { Text("0", style = MaterialTheme.typography.headlineSmall) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = showError,
                supportingText = if (showError) {{ Text("Nhập số tiền hợp lệ", color = MaterialTheme.colorScheme.error) }} else null,
                shape = RoundedCornerShape(14.dp),
                colors = outlinedColors(),
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = Color.White),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))

            // ── Day of month ─────────────────────────────────────────────────
            SectionLabel(icon = Icons.Default.CalendarMonth, title = "Ngày nhận lương mỗi tháng")
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(14.dp), color = DarkSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ngày $selectedDay hàng tháng", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Text("Ngày $selectedDay", style = MaterialTheme.typography.titleMedium, color = PrimaryTeal, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Slider(
                        value = selectedDay.toFloat(),
                        onValueChange = { selectedDay = it.toInt() },
                        valueRange = 1f..28f,
                        steps = 26,
                        colors = SliderDefaults.colors(
                            thumbColor = PrimaryTeal,
                            activeTrackColor = PrimaryTeal,
                            inactiveTrackColor = DarkSurface
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ngày 1", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
                        Text("Ngày 28", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Time ─────────────────────────────────────────────────────────
            SectionLabel(icon = Icons.Default.Schedule, title = "Giờ cập nhật số dư")
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(14.dp), color = DarkSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = String.format("%02d:%02d", selectedHour, selectedMinute),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryTeal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    // Hour row
                    Text("Giờ ($selectedHour)", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(0.6f))
                    Slider(
                        value = selectedHour.toFloat(),
                        onValueChange = { selectedHour = it.toInt() },
                        valueRange = 0f..23f,
                        steps = 22,
                        colors = SliderDefaults.colors(thumbColor = PrimaryTeal, activeTrackColor = PrimaryTeal, inactiveTrackColor = DarkSurface)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("00:00", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
                        Text("23:00", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
                    }
                    Spacer(Modifier.height(8.dp))
                    // Minute row
                    Text("Phút ($selectedMinute)", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(0.6f))
                    Slider(
                        value = selectedMinute.toFloat(),
                        onValueChange = { selectedMinute = (it.toInt() / 5) * 5 },
                        valueRange = 0f..55f,
                        steps = 10,
                        colors = SliderDefaults.colors(thumbColor = PrimaryTeal, activeTrackColor = PrimaryTeal, inactiveTrackColor = DarkSurface)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(":00", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
                        Text(":55", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // ── Save button ───────────────────────────────────────────────────
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0) { showError = true; return@Button }
                    viewModel.save(amount, selectedDay, selectedHour, selectedMinute, enabled) { onBack() }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Lưu cài đặt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionLabel(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, color = PrimaryTeal, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun outlinedColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PrimaryTeal,
    unfocusedBorderColor = Color.White.copy(0.3f),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = PrimaryTeal,
    focusedLabelColor = PrimaryTeal,
    unfocusedLabelColor = Color.White.copy(0.5f)
)
