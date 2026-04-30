package com.savemoney.app.ui.navigation

import androidx.compose.animation.*
import androidx.compose.runtime.*
import androidx.navigation.*
import androidx.navigation.compose.*
import com.savemoney.app.ui.screens.community.CommunityScreen
import com.savemoney.app.ui.screens.community.CreatePostScreen
import com.savemoney.app.ui.screens.explore.ExploreScreen
import com.savemoney.app.ui.screens.funds.FundDetailScreen
import com.savemoney.app.ui.screens.funds.FundWizardScreen
import com.savemoney.app.ui.screens.funds.FundsScreen
import com.savemoney.app.ui.screens.funds.SalarySetupScreen
import com.savemoney.app.ui.screens.funds.TransferFundScreen
import com.savemoney.app.ui.screens.home.HomeScreen
import com.savemoney.app.ui.screens.initialbalance.InitialBalanceScreen
import com.savemoney.app.ui.screens.market.MarketScreen
import com.savemoney.app.ui.screens.monthlyincome.MonthlyIncomeSetupScreen
import com.savemoney.app.ui.screens.onboarding.OnboardingScreen
import com.savemoney.app.ui.screens.paywall.PaywallScreen
import com.savemoney.app.ui.screens.settings.SettingsScreen
import com.savemoney.app.ui.screens.statistics.StatisticsScreen
import com.savemoney.app.ui.screens.strategy.StrategyScreen
import com.savemoney.app.ui.screens.transaction.AddEditTransactionScreen
import com.savemoney.app.ui.screens.transaction.TransactionsScreen
import com.savemoney.app.ui.screens.portfolio.PortfolioScreen

@Composable
fun AppNavGraph(
    navController: NavHostController,
    startDestination: String
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { slideInHorizontally { it } + fadeIn() },
        exitTransition = { slideOutHorizontally { -it } + fadeOut() },
        popEnterTransition = { slideInHorizontally { -it } + fadeIn() },
        popExitTransition = { slideOutHorizontally { it } + fadeOut() }
    ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(onDone = {
                navController.navigate(Routes.INITIAL_BALANCE) {
                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                }
            })
        }

        composable(Routes.INITIAL_BALANCE) {
            InitialBalanceScreen(
                onDone = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.INITIAL_BALANCE) { inclusive = true }
                    }
                },
                isEditMode = false
            )
        }

        // Edit mode: accessible from Settings
        composable("${Routes.INITIAL_BALANCE}/edit") {
            InitialBalanceScreen(
                onDone = { navController.popBackStack() },
                isEditMode = true
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                onAddTransaction = { navController.navigate(Routes.ADD_TRANSACTION) },
                onViewAll = { navController.navigate(Routes.TRANSACTIONS) },
                onViewStats = { navController.navigate(Routes.STATISTICS) },
                onSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(Routes.EXPLORE) {
            ExploreScreen(
                onMarket    = { navController.navigate(Routes.MARKET) },
                onCommunity = { navController.navigate(Routes.COMMUNITY) },
                onStrategy  = { navController.navigate(Routes.STRATEGY) },
                onUpgrade   = { navController.navigate(Routes.PAYWALL) }
            )
        }

        composable(Routes.TRANSACTIONS) {
            TransactionsScreen(
                onAddTransaction = { navController.navigate(Routes.ADD_TRANSACTION) },
                onEditTransaction = { id -> navController.navigate("edit_transaction/$id") },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ADD_TRANSACTION) {
            AddEditTransactionScreen(
                transactionId = null,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.EDIT_TRANSACTION,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            AddEditTransactionScreen(
                transactionId = backStackEntry.arguments?.getLong("id"),
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.FUNDS) {
            FundsScreen(
                onAddFund = { navController.navigate(Routes.FUND_WIZARD) },
                onEditFund = { id -> navController.navigate("${Routes.FUND_WIZARD}?id=$id") },
                onFundDetail = { id -> navController.navigate("fund_detail/$id") },
                onSalarySetup = { navController.navigate(Routes.SALARY_SETUP) },
                onTransfer = { navController.navigate("transfer_fund?fromId=0") }
            )
        }

        composable(
            route = Routes.FUND_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { back ->
            FundDetailScreen(
                fundId     = back.arguments?.getLong("id") ?: 0,
                onBack     = { navController.popBackStack() },
                onTransfer = { fromId -> navController.navigate("transfer_fund?fromId=$fromId") }
            )
        }

        composable(
            route = "${Routes.FUND_WIZARD}?id={id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true })
        ) { backStackEntry ->
            val idStr = backStackEntry.arguments?.getString("id")
            val fundId = idStr?.toLongOrNull()
            FundWizardScreen(
                fundIdToEdit = fundId,
                onDone = { navController.popBackStack() }
            )
        }

        composable(Routes.SALARY_SETUP) {
            SalarySetupScreen(
                onSaved = { navController.popBackStack() },
                onBack  = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.TRANSFER_FUND,
            arguments = listOf(navArgument("fromId") { type = NavType.LongType; defaultValue = 0L })
        ) { back ->
            val fromId = back.arguments?.getLong("fromId")?.takeIf { it > 0 }
            TransferFundScreen(
                prefillFromFundId = fromId,
                onBack            = { navController.popBackStack() }
            )
        }

        composable(Routes.STRATEGY) {
            StrategyScreen(onUpgrade = { navController.navigate(Routes.PAYWALL) })
        }

        composable(Routes.MARKET) {
            MarketScreen(onUpgrade = { navController.navigate(Routes.PAYWALL) })
        }

        composable(Routes.COMMUNITY) {
            CommunityScreen(
                onCreatePost = { navController.navigate(Routes.CREATE_POST) },
                onPostDetail = { id -> navController.navigate("post_detail/$id") },
                onUpgrade = { navController.navigate(Routes.PAYWALL) }
            )
        }

        composable(Routes.CREATE_POST) {
            CreatePostScreen(onPosted = { navController.popBackStack() }, onBack = { navController.popBackStack() })
        }

        composable(Routes.STATISTICS) {
            StatisticsScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onUpgrade = { navController.navigate(Routes.PAYWALL) },
                onEditBalance = { navController.navigate("${Routes.INITIAL_BALANCE}/edit") },
                onMonthlyIncome = { navController.navigate(Routes.MONTHLY_INCOME) }
            )
        }

        composable(Routes.MONTHLY_INCOME) {
            MonthlyIncomeSetupScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.PAYWALL) {
            PaywallScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.PORTFOLIO) {
            PortfolioScreen()
        }
    }
}
