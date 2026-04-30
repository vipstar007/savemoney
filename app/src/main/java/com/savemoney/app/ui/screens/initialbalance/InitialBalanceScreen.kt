package com.savemoney.app.ui.screens.initialbalance

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.savemoney.app.ui.theme.*

data class CurrencyChoice(val code: String, val symbol: String, val name: String)

@Composable
fun InitialBalanceScreen(
    onDone: () -> Unit,
    isEditMode: Boolean = false,
    viewModel: InitialBalanceViewModel = hiltViewModel()
) {
    val selectedCurrency by viewModel.currency.collectAsState()
    val savedBalance by viewModel.savedBalance.collectAsState()

    var amountText by remember(savedBalance) {
        mutableStateOf(if (savedBalance > 0.0) savedBalance.toLong().toString() else "")
    }
    var showError by remember { mutableStateOf(false) }

    val currencies = listOf(
        CurrencyChoice("VND", "₫", "Đồng Việt Nam"),
        CurrencyChoice("USD", "$", "US Dollar"),
        CurrencyChoice("EUR", "€", "Euro"),
        CurrencyChoice("RUB", "₽", "Rúp Nga")
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkBackground, DarkSurface, PrimaryPurple.copy(0.2f))))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // ── Icon ────────────────────────────────────────────────────────
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PrimaryTeal.copy(0.15f),
                modifier = Modifier.size(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Title ────────────────────────────────────────────────────────
            Text(
                text = if (isEditMode) "Chỉnh số dư ban đầu" else "Bạn hiện có bao nhiêu tiền?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Nhập tổng số tiền bạn đang có để bắt đầu quản lý tài chính",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(0.65f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(32.dp))

            // ── Currency selector ─────────────────────────────────────────
            Text(
                text = "Chọn loại tiền tệ",
                style = MaterialTheme.typography.labelLarge,
                color = PrimaryTeal,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                currencies.forEach { c ->
                    val isSelected = c.code == selectedCurrency
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) PrimaryTeal.copy(0.2f) else DarkSurfaceVariant,
                        border = if (isSelected)
                            androidx.compose.foundation.BorderStroke(1.5.dp, PrimaryTeal)
                        else null,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.setCurrency(c.code) }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = c.symbol,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) PrimaryTeal else Color.White
                            )
                            Text(
                                text = c.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) PrimaryTeal else Color.White.copy(0.6f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Amount input ──────────────────────────────────────────────
            val symbol = currencies.first { it.code == selectedCurrency }.symbol
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    amountText = input.filter { it.isDigit() }
                    showError = false
                },
                label = { Text("Số tiền") },
                placeholder = { Text("0") },
                prefix = { Text(symbol, color = PrimaryTeal, fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = showError,
                supportingText = if (showError) {{ Text("Vui lòng nhập số tiền hợp lệ", color = MaterialTheme.colorScheme.error) }} else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryTeal,
                    unfocusedBorderColor = Color.White.copy(0.3f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = PrimaryTeal,
                    focusedLabelColor = PrimaryTeal,
                    unfocusedLabelColor = Color.White.copy(0.5f)
                ),
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(28.dp))

            // ── Save button ───────────────────────────────────────────────
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount < 0) {
                        showError = true
                    } else {
                        viewModel.save(amount, onDone)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isEditMode) "Lưu thay đổi" else "Bắt đầu tiết kiệm!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (isEditMode) {
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onDone) {
                    Text("Huỷ", color = Color.White.copy(0.6f))
                }
            }
        }
    }
}
