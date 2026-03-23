package com.xianmu.app.ui.navigation

import androidx.compose.runtime.*
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.xianmu.app.ui.login.LoginScreen
import com.xianmu.app.ui.home.MainScreen
import com.xianmu.app.ui.market.StockDetailScreen
import com.xianmu.app.ui.market.FundDetailScreen
import com.xianmu.app.ui.trade.PortfolioDetailScreen
import com.xianmu.app.ui.trade.CreatePortfolioScreen
import com.xianmu.app.ui.trade.StockTradeScreen
import com.xianmu.app.ui.trade.FundTradeScreen
import com.xianmu.app.ui.trade.OrderHistoryScreen
import com.xianmu.app.ui.watchlist.WatchlistScreen
import com.xianmu.app.ui.ai.AiChatScreen
import com.xianmu.app.ui.ai.AiDiagnoseScreen
import com.xianmu.app.ui.social.PostDetailScreen
import com.xianmu.app.ui.social.CreatePostScreen
import com.xianmu.app.ui.goal.GoalListScreen
import com.xianmu.app.ui.goal.GoalCreateScreen
import com.xianmu.app.ui.goal.GoalDetailScreen
import com.xianmu.app.ui.family.FamilyScreen
import com.xianmu.app.ui.news.NewsScreen
import com.xianmu.app.ui.settings.SettingsScreen
import com.xianmu.app.ui.settings.EditProfileScreen

@Composable
fun XianmuNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = NavRoutes.LOGIN) {
        composable(NavRoutes.LOGIN) {
            LoginScreen(onLoginSuccess = {
                navController.navigate(NavRoutes.MAIN) {
                    popUpTo(NavRoutes.LOGIN) { inclusive = true }
                }
            })
        }
        composable(NavRoutes.MAIN) {
            MainScreen(rootNavController = navController)
        }
        composable(
            NavRoutes.STOCK_DETAIL,
            arguments = listOf(navArgument("code") { type = NavType.StringType })
        ) { backStackEntry ->
            StockDetailScreen(
                code = backStackEntry.arguments?.getString("code") ?: "",
                onBack = { navController.popBackStack() },
                onTrade = { code -> navController.navigate("stock_trade?code=$code") }
            )
        }
        composable(
            NavRoutes.FUND_DETAIL,
            arguments = listOf(navArgument("code") { type = NavType.StringType })
        ) { backStackEntry ->
            FundDetailScreen(
                code = backStackEntry.arguments?.getString("code") ?: "",
                onBack = { navController.popBackStack() },
                onTrade = { code -> navController.navigate("fund_trade?code=$code") }
            )
        }
        composable(
            NavRoutes.PORTFOLIO_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            PortfolioDetailScreen(
                portfolioId = backStackEntry.arguments?.getLong("id") ?: 0L,
                onBack = { navController.popBackStack() },
                onStockClick = { code -> navController.navigate("stock/$code") },
                onTrade = { navController.navigate(NavRoutes.STOCK_TRADE) }
            )
        }
        composable(NavRoutes.CREATE_PORTFOLIO) {
            CreatePortfolioScreen(
                onBack = { navController.popBackStack() },
                onCreated = { navController.popBackStack() }
            )
        }
        composable(
            "${NavRoutes.STOCK_TRADE}?code={code}",
            arguments = listOf(navArgument("code") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            StockTradeScreen(
                prefilledCode = backStackEntry.arguments?.getString("code") ?: "",
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            "${NavRoutes.FUND_TRADE}?code={code}",
            arguments = listOf(navArgument("code") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            FundTradeScreen(
                prefilledCode = backStackEntry.arguments?.getString("code") ?: "",
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.ORDER_HISTORY) {
            OrderHistoryScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.WATCHLIST) {
            WatchlistScreen(
                onBack = { navController.popBackStack() },
                onStockClick = { code -> navController.navigate("stock/$code") }
            )
        }
        composable(NavRoutes.AI_CHAT) {
            AiChatScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.AI_DIAGNOSE) {
            AiDiagnoseScreen(onBack = { navController.popBackStack() })
        }
        composable(
            NavRoutes.POST_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            PostDetailScreen(
                postId = backStackEntry.arguments?.getLong("id") ?: 0L,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.CREATE_POST) {
            CreatePostScreen(
                onBack = { navController.popBackStack() },
                onCreated = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.GOAL) {
            GoalListScreen(
                onBack = { navController.popBackStack() },
                onGoalClick = { id -> navController.navigate("goal/$id") },
                onCreate = { navController.navigate(NavRoutes.GOAL_CREATE) }
            )
        }
        composable(NavRoutes.GOAL_CREATE) {
            GoalCreateScreen(
                onBack = { navController.popBackStack() },
                onCreated = { navController.popBackStack() }
            )
        }
        composable(
            NavRoutes.GOAL_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            GoalDetailScreen(
                goalId = backStackEntry.arguments?.getLong("id") ?: 0L,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.FAMILY) {
            FamilyScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.NEWS) {
            NewsScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onEditProfile = { navController.navigate(NavRoutes.EDIT_PROFILE) },
                onLogout = {
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(NavRoutes.EDIT_PROFILE) {
            EditProfileScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
