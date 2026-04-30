package com.savemoney.app.ui.screens.explore

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savemoney.app.ui.theme.*

// ─── Explore Screen ───────────────────────────────────────────────────────────

@Composable
fun ExploreScreen(
    onMarket: () -> Unit,
    onCommunity: () -> Unit,
    onStrategy: () -> Unit,
    onUpgrade: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkBackground, DarkSurface)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            // ── Header ──────────────────────────────────────────────────────
            ExploreHeader()

            Spacer(Modifier.height(24.dp))

            // ── Main Feature Cards ───────────────────────────────────────────
            Text(
                text = "Tính năng nổi bật",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(Modifier.height(12.dp))

            // Market Card – full width hero
            ExploreHeroCard(
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                emoji = "📈",
                title = "Giá Thị Trường",
                subtitle = "Theo dõi xăng, điện, gas realtime",
                gradient = listOf(Color(0xFF0F4C75), Color(0xFF1B6CA8)),
                badgeText = "LIVE",
                badgeColor = Color(0xFF00BFA5),
                onClick = onMarket
            )

            Spacer(Modifier.height(12.dp))

            // Community + Strategy cards – side by side
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExploreCompactCard(
                    emoji = "👥",
                    title = "Cộng Đồng",
                    subtitle = "Chia sẻ chiến thuật tiết kiệm",
                    gradient = listOf(Color(0xFF1A237E), Color(0xFF283593)),
                    badgeText = "PRO",
                    badgeColor = PrimaryPurple,
                    modifier = Modifier.weight(1f),
                    onClick = onCommunity
                )
                ExploreCompactCard(
                    emoji = "💡",
                    title = "Chiến Thuật",
                    subtitle = "50/30/20, phong bì,\nzero-based",
                    gradient = listOf(Color(0xFF1B5E20), Color(0xFF2E7D32)),
                    badgeText = null,
                    badgeColor = Color.Transparent,
                    modifier = Modifier.weight(1f),
                    onClick = onStrategy
                )
            }

            Spacer(Modifier.height(28.dp))

            // ── Upgrade Banner ───────────────────────────────────────────────
            UpgradeBanner(onUpgrade = onUpgrade)
        }
    }
}

// ─── Explore Header ───────────────────────────────────────────────────────────

@Composable
private fun ExploreHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF6C63FF).copy(0.7f), DarkBackground)
                )
            )
            .padding(horizontal = 20.dp, vertical = 28.dp)
    ) {
        Column {
            Text(
                text = "🔭  Khám Phá",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Giá thị trường, cộng đồng & chiến thuật tiết kiệm",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(0.65f)
            )
        }
    }
}

// ─── Hero Card ────────────────────────────────────────────────────────────────

@Composable
private fun ExploreHeroCard(
    icon: ImageVector,
    emoji: String,
    title: String,
    subtitle: String,
    gradient: List<Color>,
    badgeText: String?,
    badgeColor: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "heroScale"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .scale(scale)
            .clickable(interactionSource = interactionSource, indication = null) { onClick() }
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(gradient), RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Icon circle
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(0.15f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(emoji, fontSize = 24.sp)
                        }
                    }

                    // Badge
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeColor.copy(0.2f)
                        ) {
                            Text(
                                text = badgeText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(0.75f)
                )

                Spacer(Modifier.height(16.dp))

                // Arrow button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Xem ngay",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

// ─── Compact Card ─────────────────────────────────────────────────────────────

@Composable
private fun ExploreCompactCard(
    emoji: String,
    title: String,
    subtitle: String,
    gradient: List<Color>,
    badgeText: String?,
    badgeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "compactScale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(gradient))
            .clickable(interactionSource = interactionSource, indication = null) { onClick() }
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(emoji, fontSize = 28.sp)
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(0.25f)
                    ) {
                        Text(
                            text = badgeText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(0.7f),
                lineHeight = 16.sp
            )

            Spacer(Modifier.height(12.dp))

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ─── Upgrade Banner ───────────────────────────────────────────────────────────

@Composable
private fun UpgradeBanner(onUpgrade: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF7B1FA2), Color(0xFFAD1457))
                    ),
                    RoundedCornerShape(20.dp)
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("⭐", fontSize = 16.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Nâng cấp Premium",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Mở khóa Cộng đồng, dữ liệu realtime và không quảng cáo",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(0.8f),
                        lineHeight = 16.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = onUpgrade,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF7B1FA2)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Xem gói",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
