package com.savemoney.app.ui.screens.settings

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.savemoney.app.R
import com.savemoney.app.ui.theme.*
import com.savemoney.app.utils.AppCurrency
import com.savemoney.app.utils.CurrencyFormatter

// ─── Data models ────────────────────────────────────────────────────────────

data class LanguageOption(val code: String, val flag: String, val nameRes: Int)
data class CurrencyOption(val code: String, val symbol: String, val label: String)

// ─── Screen ─────────────────────────────────────────────────────────────────

@Composable
fun SettingsScreen(
    onBack: () -> Unit = {},
    onUpgrade: () -> Unit,
    onEditBalance: () -> Unit = {},
    onMonthlyIncome: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val currentLanguage by viewModel.language.collectAsState()
    val currentCurrency by viewModel.currency.collectAsState()
    val darkMode by viewModel.darkMode.collectAsState()
    val license by viewModel.license.collectAsState()
    val initialBalance by viewModel.initialBalance.collectAsState()
    val monthlyIncome by viewModel.monthlyIncome.collectAsState()
    val monthlyIncomeDay by viewModel.monthlyIncomeDay.collectAsState()
    val monthlyIncomeOn by viewModel.monthlyIncomeOn.collectAsState()
    val currency = AppCurrency.fromCode(currentCurrency)

    val languages = listOf(
        LanguageOption("vi", "🇻🇳", R.string.lang_vietnamese),
        LanguageOption("en", "🇺🇸", R.string.lang_english),
        LanguageOption("ru", "🇷🇺", R.string.lang_russian)
    )
    val currencies = listOf(
        CurrencyOption("VND", "₫", "VND – Đồng Việt Nam"),
        CurrencyOption("USD", "$", "USD – Đô la Mỹ"),
        CurrencyOption("EUR", "€", "EUR – Euro"),
        CurrencyOption("RUB", "₽", "RUB – Rúp Nga")
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkBackground, DarkSurface)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // ── Header ──────────────────────────────────────────────────────
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // ── Language ────────────────────────────────────────────────────
            SettingsSectionHeader(
                icon = Icons.Default.Language,
                title = stringResource(R.string.settings_language)
            )
            Spacer(Modifier.height(8.dp))
            SelectionGroup(
                options = languages,
                selectedKey = currentLanguage,
                keySelector = { it.code },
                onSelect = { lang ->
                    viewModel.setLanguage(lang.code)
                    applyLocale(context, lang.code)
                }
            ) { lang, isSelected ->
                SelectionCard(
                    emoji = lang.flag,
                    label = stringResource(lang.nameRes),
                    isSelected = isSelected
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── Currency ────────────────────────────────────────────────────
            SettingsSectionHeader(
                icon = Icons.Default.AttachMoney,
                title = stringResource(R.string.settings_currency)
            )
            Spacer(Modifier.height(8.dp))
            SelectionGroup(
                options = currencies,
                selectedKey = currentCurrency,
                keySelector = { it.code },
                onSelect = { viewModel.setCurrency(it.code) }
            ) { currency, isSelected ->
                SelectionCard(
                    emoji = currency.symbol,
                    label = currency.label,
                    isSelected = isSelected,
                    emojiIsText = true
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── Appearance ──────────────────────────────────────────────────
            SettingsSectionHeader(
                icon = Icons.Default.DarkMode,
                title = "Giao diện"
            )
            Spacer(Modifier.height(8.dp))
            ToggleSettingRow(
                icon = Icons.Default.NightlightRound,
                label = stringResource(R.string.settings_dark_mode),
                checked = darkMode,
                onToggle = { viewModel.setDarkMode(it) }
            )

            Spacer(Modifier.height(24.dp))

            // ── Initial Balance ──────────────────────────────────────────────
            SettingsSectionHeader(
                icon = Icons.Default.AccountBalanceWallet,
                title = "Số dư ban đầu"
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DarkSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEditBalance() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chỉnh sửa số dư & loại tiền tệ",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        Text(
                            text = CurrencyFormatter.formatCompact(initialBalance, currency),
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryTeal,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = Color.White.copy(0.4f)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // ── Monthly Income ───────────────────────────────────────────────
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DarkSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onMonthlyIncome() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Payments,
                        contentDescription = null,
                        tint = SecondaryAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Thu nhập cố định hàng tháng",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        val incomeDesc = if (monthlyIncomeOn && monthlyIncome > 0)
                            "${CurrencyFormatter.formatCompact(monthlyIncome, currency)} · Ngày $monthlyIncomeDay hàng tháng"
                        else "Chưa thiết lập"
                        Text(
                            text = incomeDesc,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (monthlyIncomeOn) SecondaryAmber else Color.White.copy(0.4f),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = Color.White.copy(0.4f)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // ── Plan ────────────────────────────────────────────────────────
            SettingsSectionHeader(
                icon = Icons.Default.Star,
                title = stringResource(R.string.settings_plan)
            )
            Spacer(Modifier.height(8.dp))
            PlanCard(license = license, onUpgrade = onUpgrade)

            Spacer(Modifier.height(32.dp))
        }
    }
}

// ─── Helpers ─────────────────────────────────────────────────────────────────

fun applyLocale(context: Context, langCode: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.getSystemService(LocaleManager::class.java)
            .applicationLocales = LocaleList.forLanguageTags(langCode)
    } else {
        val locale = LocaleListCompat.forLanguageTags(langCode)
        AppCompatDelegate.setApplicationLocales(locale)
    }
}

// ─── Sub-components ───────────────────────────────────────────────────────────

@Composable
fun SettingsSectionHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = PrimaryTeal,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun <T> SelectionGroup(
    options: List<T>,
    selectedKey: String,
    keySelector: (T) -> String,
    onSelect: (T) -> Unit,
    itemContent: @Composable (T, Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val isSelected = selectedKey == keySelector(option)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(option) }
            ) {
                itemContent(option, isSelected)
            }
        }
    }
}

@Composable
fun SelectionCard(
    emoji: String,
    label: String,
    isSelected: Boolean,
    emojiIsText: Boolean = false
) {
    val bgColor = if (isSelected) PrimaryTeal.copy(alpha = 0.15f) else DarkSurfaceVariant
    val borderColor = if (isSelected) PrimaryTeal else Color.Transparent

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 1.5.dp else 0.dp,
            color = borderColor
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (emojiIsText) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) PrimaryTeal.copy(0.2f) else DarkSurface,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = emoji,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) PrimaryTeal else Color.White
                        )
                    }
                }
            } else {
                Text(text = emoji, fontSize = 28.sp, modifier = Modifier.padding(end = 4.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.75f),
                modifier = Modifier.weight(1f)
            )
            AnimatedVisibility(visible = isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = PrimaryTeal,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun ToggleSettingRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = PrimaryTeal
                )
            )
        }
    }
}

@Composable
fun PlanCard(license: String, onUpgrade: () -> Unit) {
    val planLabel = when (license) {
        "ONE_TIME" -> "Lifetime 🏆"
        "MONTHLY"  -> "Premium ⭐"
        else       -> "Free"
    }
    val planColor = when (license) {
        "ONE_TIME" -> SecondaryAmber
        "MONTHLY"  -> PrimaryTeal
        else       -> Color.White.copy(0.5f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.WorkspacePremium,
                contentDescription = null,
                tint = planColor,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_plan),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(0.5f)
                )
                Text(
                    text = planLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = planColor
                )
            }
            if (license == "FREE") {
                Button(
                    onClick = onUpgrade,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal)
                ) {
                    Text(stringResource(R.string.settings_upgrade), fontSize = 13.sp)
                }
            }
        }
    }
}
