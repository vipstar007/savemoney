package com.savemoney.app.ui.screens.funds

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savemoney.app.data.local.entity.FundEntity
import com.savemoney.app.data.local.entity.TransactionEntity
import com.savemoney.app.data.preferences.AppPreferences
import com.savemoney.app.data.repository.FundRepository
import com.savemoney.app.data.repository.TransactionRepository
import com.savemoney.app.ui.theme.*
import com.savemoney.app.utils.AppCurrency
import com.savemoney.app.utils.CurrencyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// ─────────────────────────────────────────────────────────────────────────────
// ViewModel
// ─────────────────────────────────────────────────────────────────────────────

@HiltViewModel
class TransferFundViewModel @Inject constructor(
    private val fundRepository: FundRepository,
    private val transactionRepository: TransactionRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    val allFunds: StateFlow<List<FundEntity>> = fundRepository.getAllFunds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currency: StateFlow<String> = prefs.currency
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "VND")

    /**
     * Thực hiện chuyển tiền từ quỹ nguồn sang quỹ đích.
     * Ghi 2 giao dịch: EXPENSE (rút từ nguồn) và INCOME (nạp vào đích).
     */
    fun transfer(
        fromFundId: Long, toFundId: Long,
        amount: Double, note: String,
        onSuccess: () -> Unit, onError: (String) -> Unit
    ) {
        if (fromFundId == toFundId) { onError("Quỹ nguồn và quỹ đích không được giống nhau."); return }
        if (amount <= 0) { onError("Số tiền phải lớn hơn 0."); return }
        viewModelScope.launch {
            runCatching {
                val fromFund = fundRepository.getFundById(fromFundId)
                    ?: throw IllegalArgumentException("Không tìm thấy quỹ nguồn.")
                val toFund = fundRepository.getFundById(toFundId)
                    ?: throw IllegalArgumentException("Không tìm thấy quỹ đích.")

                fundRepository.transferBetweenFunds(fromFundId, toFundId, amount)

                val txNote = note.ifBlank { "Chuyển từ ${fromFund.name} → ${toFund.name}" }
                transactionRepository.addTransaction(
                    TransactionEntity(amount = amount, type = "EXPENSE", categoryId = 1L, fundId = fromFundId, note = txNote)
                )
                transactionRepository.addTransaction(
                    TransactionEntity(amount = amount, type = "INCOME", categoryId = 1L, fundId = toFundId, note = txNote)
                )
            }.fold(onSuccess = { onSuccess() }, onFailure = { onError(it.message ?: "Lỗi không xác định") })
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Screen
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferFundScreen(
    prefillFromFundId: Long? = null,
    onBack: () -> Unit,
    viewModel: TransferFundViewModel = hiltViewModel()
) {
    val allFunds   by viewModel.allFunds.collectAsState()
    val currencyCode by viewModel.currency.collectAsState()
    val currency   = AppCurrency.fromCode(currencyCode)
    val context    = LocalContext.current

    var fromFund     by remember { mutableStateOf<FundEntity?>(null) }
    var toFund       by remember { mutableStateOf<FundEntity?>(null) }
    var amountText   by remember { mutableStateOf("") }
    var note         by remember { mutableStateOf("") }
    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker   by remember { mutableStateOf(false) }
    var isTransferring by remember { mutableStateOf(false) }

    // Pre-fill quỹ nguồn nếu navigate từ FundDetailScreen
    LaunchedEffect(prefillFromFundId, allFunds) {
        if (prefillFromFundId != null && fromFund == null) {
            fromFund = allFunds.firstOrNull { it.id == prefillFromFundId }
        }
    }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val canTransfer  = fromFund != null && toFund != null && parsedAmount > 0
        && fromFund!!.id != toFund!!.id
        && parsedAmount <= (fromFund?.currentAmount ?: 0.0)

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
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Text("Chuyển tiền giữa Quỹ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.height(24.dp))

            // ── From Fund ─────────────────────────────────────────────────────
            Text("Từ quỹ", fontSize = 12.sp, color = PrimaryTeal, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            FundPickerCard(
                fund        = fromFund,
                placeholder = "Chọn quỹ nguồn",
                currency    = currency,
                onClick     = { showFromPicker = true }
            )

            // ── Arrow ─────────────────────────────────────────────────────────
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PrimaryTeal.copy(0.15f))
                        .border(1.dp, PrimaryTeal.copy(0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.SwapVert, null, tint = PrimaryTeal, modifier = Modifier.size(22.dp))
                }
            }

            // ── To Fund ───────────────────────────────────────────────────────
            Text("Đến quỹ", fontSize = 12.sp, color = SecondaryAmber, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            FundPickerCard(
                fund        = toFund,
                placeholder = "Chọn quỹ đích",
                currency    = currency,
                highlightColor = SecondaryAmber,
                onClick     = { showToPicker = true }
            )

            Spacer(Modifier.height(20.dp))

            // ── Amount ────────────────────────────────────────────────────────
            Text("Số tiền chuyển", fontSize = 12.sp, color = PrimaryTeal, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                prefix = { Text(currency.symbol, color = PrimaryTeal, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                placeholder = { Text("0", style = MaterialTheme.typography.headlineSmall, color = Color.White.copy(0.3f)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = Color.White),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = PrimaryTeal,
                    unfocusedBorderColor = Color.White.copy(0.3f),
                    focusedTextColor     = Color.White,
                    unfocusedTextColor   = Color.White,
                    cursorColor          = PrimaryTeal
                )
            )

            // Hiển thị cảnh báo vượt số dư
            if (fromFund != null && parsedAmount > (fromFund?.currentAmount ?: 0.0) && parsedAmount > 0) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, null, tint = AccentRed, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Vượt quá số dư quỹ (${CurrencyFormatter.format(fromFund!!.currentAmount, currency)})",
                        color = AccentRed, fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Ghi chú (tuỳ chọn)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = PrimaryTeal,
                    unfocusedBorderColor = Color.White.copy(0.3f),
                    focusedTextColor     = Color.White,
                    unfocusedTextColor   = Color.White,
                    cursorColor          = PrimaryTeal,
                    focusedLabelColor    = PrimaryTeal
                )
            )

            Spacer(Modifier.height(28.dp))

            // ── Confirm Button ────────────────────────────────────────────────
            Button(
                onClick = {
                    isTransferring = true
                    viewModel.transfer(
                        fromFundId = fromFund!!.id,
                        toFundId   = toFund!!.id,
                        amount     = parsedAmount,
                        note       = note,
                        onSuccess  = {
                            isTransferring = false
                            Toast.makeText(
                                context,
                                "Đã chuyển ${CurrencyFormatter.format(parsedAmount, currency)} sang ${toFund?.name}",
                                Toast.LENGTH_SHORT
                            ).show()
                            onBack()
                        },
                        onError = {
                            isTransferring = false
                            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
                        }
                    )
                },
                enabled  = canTransfer && !isTransferring,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape    = RoundedCornerShape(14.dp),
                colors   = ButtonDefaults.buttonColors(
                    containerColor         = PrimaryTeal,
                    disabledContainerColor = PrimaryTeal.copy(0.35f)
                )
            ) {
                if (isTransferring) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Xác nhận chuyển tiền", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // ── Fund Picker Dialogs ────────────────────────────────────────────────────
    if (showFromPicker) {
        FundPickerDialog(
            title    = "Chọn quỹ nguồn",
            funds    = allFunds.filter { it.id != toFund?.id },
            currency = currency,
            onSelect = { fromFund = it; showFromPicker = false },
            onDismiss = { showFromPicker = false }
        )
    }
    if (showToPicker) {
        FundPickerDialog(
            title    = "Chọn quỹ đích",
            funds    = allFunds.filter { it.id != fromFund?.id },
            currency = currency,
            onSelect = { toFund = it; showToPicker = false },
            onDismiss = { showToPicker = false }
        )
    }
}

@Composable
private fun FundPickerCard(
    fund: FundEntity?,
    placeholder: String,
    currency: AppCurrency,
    highlightColor: Color = PrimaryTeal,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape    = RoundedCornerShape(14.dp),
        color    = DarkSurfaceVariant,
        border   = androidx.compose.foundation.BorderStroke(1.dp, if (fund != null) highlightColor.copy(0.5f) else Color.White.copy(0.15f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (fund != null) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(0.1f)),
                    contentAlignment = Alignment.Center
                ) { Text(fund.icon, fontSize = 22.sp) }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(fund.name, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text(CurrencyFormatter.format(fund.currentAmount, currency), fontSize = 12.sp, color = highlightColor)
                }
            } else {
                Icon(Icons.Default.AccountBalance, null, tint = Color.White.copy(0.3f), modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Text(placeholder, color = Color.White.copy(0.4f), modifier = Modifier.weight(1f))
            }
            Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(0.4f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FundPickerDialog(
    title: String, funds: List<FundEntity>,
    currency: AppCurrency,
    onSelect: (FundEntity) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = DarkSurfaceVariant,
        titleContentColor = Color.White,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text  = {
            Column {
                funds.forEach { fund ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(fund) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(fund.icon, fontSize = 20.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fund.name, color = Color.White, fontWeight = FontWeight.Medium)
                            Text(CurrencyFormatter.format(fund.currentAmount, currency), fontSize = 12.sp, color = PrimaryTeal)
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(0.06f))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ", color = PrimaryTeal) }
        }
    )
}
