package com.savemoney.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.savemoney.app.data.preferences.AppPreferences
import com.savemoney.app.ui.navigation.AppNavGraph
import com.savemoney.app.ui.navigation.Routes
import com.savemoney.app.ui.screens.settings.applyLocale
import com.savemoney.app.ui.theme.SaveMoneyTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

/**
 * MainActivity – Activity duy nhất của app (Single-Activity Architecture).
 *
 * Chịu trách nhiệm:
 * 1. **Khởi động locale** ngay trước khi Compose inflate UI để tránh nháy ngôn ngữ
 * 2. **Quyết định start destination** dựa trên trạng thái onboarding và số dư ban đầu
 * 3. **Lắng nghe thay đổi ngôn ngữ** và gọi [recreate] để reload toàn bộ resources
 * 4. **Hiển thị bottom nav** cho các màn hình chính, ẩn cho màn hình phụ
 *
 * ### Luồng start destination:
 * ```
 * onboardingDone == false  → ONBOARDING
 * initialBalanceDone == false → INITIAL_BALANCE
 * else → HOME
 * ```
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** AppPreferences được inject bởi Hilt – dùng để đọc locale và trạng thái onboarding */
    @Inject lateinit var prefs: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        // Cài đặt Splash Screen trước super.onCreate() để hiển thị đúng
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Đọc ngôn ngữ đã lưu bằng runBlocking vì cần giá trị ngay lập tức,
        // trước khi Compose bắt đầu compose lần đầu (để tránh flash ngôn ngữ mặc định)
        val savedLang = runBlocking { prefs.language.first() }
        applyLocale(this, savedLang)

        setContent {
            val darkMode by prefs.darkMode.collectAsState(initial = false)
            val onboardingDone by prefs.onboardingDone.collectAsState(initial = false)
            val initialBalanceDone by prefs.initialBalanceDone.collectAsState(initial = false)

            // Quyết định màn hình đầu tiên dựa trên tiến trình setup của user
            val startDestination = when {
                !onboardingDone       -> Routes.ONBOARDING       // Lần đầu mở app
                !initialBalanceDone   -> Routes.INITIAL_BALANCE  // Chưa nhập số dư ban đầu
                else                  -> Routes.HOME             // Đã setup xong
            }

            // Theo dõi thay đổi ngôn ngữ: khi user chọn ngôn ngữ mới trong Settings,
            // gọi applyLocale() rồi recreate() để reload tất cả string resources
            // (cả XML strings lẫn stringResource() trong Compose)
            val language by prefs.language.collectAsState(initial = savedLang)
            LaunchedEffect(language) {
                if (language != savedLang) {
                    applyLocale(this@MainActivity, language)
                    recreate()
                }
            }

            SaveMoneyTheme(darkTheme = darkMode) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                // Danh sách 4 route chính hiển thị bottom bar
                val bottomNavRoutes = listOf(
                    Routes.HOME, Routes.TRANSACTIONS, Routes.FUNDS, Routes.EXPLORE
                )
                // Bottom bar chỉ hiện khi đang ở một trong các tab chính
                val showBottomBar = currentDestination?.route in bottomNavRoutes

                Scaffold(
                    bottomBar = {
                        // AnimatedVisibility giúp bottom bar slide in/out mượt mà
                        AnimatedVisibility(visible = showBottomBar) {
                            BottomNavBar(
                                currentRoute = currentDestination?.route,
                                onNavigate = { route ->
                                    navController.navigate(route) {
                                        // popUpTo startDestination để tránh back stack tích lũy
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true  // Lưu state của tab khi rời đi
                                        }
                                        launchSingleTop = true  // Không tạo instance mới nếu đã ở tab đó
                                        restoreState = true     // Khôi phục state khi quay lại tab
                                    }
                                }
                            )
                        }
                    }
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        AppNavGraph(
                            navController = navController,
                            startDestination = startDestination
                        )
                    }
                }
            }
        }
    }
}

/**
 * Data class đại diện cho một tab trong bottom navigation.
 */
data class BottomNavItem(
    val route: String,
    val labelResId: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector = icon
)

/**
 * BottomNavBar – Thanh điều hướng dưới cùng với 4 tab chính.
 *
 * Home | Transactions | Funds | Explore
 */
@Composable
fun BottomNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        BottomNavItem(Routes.HOME,         R.string.nav_home,         Icons.Default.Home,           Icons.Default.Home),
        BottomNavItem(Routes.TRANSACTIONS, R.string.nav_transactions, Icons.Default.Receipt,        Icons.Default.Receipt),
        BottomNavItem(Routes.FUNDS,        R.string.nav_funds,        Icons.Default.AccountBalance, Icons.Default.AccountBalance),
        BottomNavItem(Routes.EXPLORE,      R.string.nav_explore,      Icons.Default.Explore,        Icons.Default.Explore),
    )

    NavigationBar(
        containerColor = Color(0xFF1A1A2E),
        contentColor = Color.White,
        tonalElevation = 0.dp
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route
            val labelScale by animateFloatAsState(
                targetValue = if (selected) 1f else 0.88f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "labelScale_${item.route}"
            )

            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(item.route) },
                icon = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Indicator pill above the icon
                        AnimatedVisibility(visible = selected) {
                            Box(
                                modifier = Modifier
                                    .width(32.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF6C63FF), Color(0xFF3ECFCF))
                                        )
                                    )
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = null,
                            tint = if (selected)
                                Color(0xFF6C63FF)
                            else
                                Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                label = {
                    Text(
                        text = stringResource(item.labelResId),
                        maxLines = 1,
                        fontSize = (11 * labelScale).sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) Color(0xFF6C63FF) else Color.White.copy(alpha = 0.45f)
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor   = Color(0xFF6C63FF),
                    unselectedIconColor = Color.White.copy(0.45f),
                    selectedTextColor   = Color(0xFF6C63FF),
                    unselectedTextColor = Color.White.copy(0.45f),
                    indicatorColor      = Color.Transparent   // custom indicator via Box above
                )
            )
        }
    }
}
