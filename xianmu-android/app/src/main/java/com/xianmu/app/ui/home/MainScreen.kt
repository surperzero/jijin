package com.xianmu.app.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.*

data class BottomNavItem(val route: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(rootNavController: NavController) {
    val navController = rememberNavController()
    val items = listOf(
        BottomNavItem("tab_home", "首页", Icons.Default.Home),
        BottomNavItem("tab_market", "行情", Icons.Default.TrendingUp),
        BottomNavItem("tab_trade", "交易", Icons.Default.AccountBalance),
        BottomNavItem("tab_social", "社区", Icons.Default.Forum),
        BottomNavItem("tab_me", "我的", Icons.Default.Person),
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val currentDestination = navController.currentBackStackEntryAsState().value?.destination
                items.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController, startDestination = "tab_home", Modifier.padding(padding)) {
            composable("tab_home") { HomeTab(rootNavController) }
            composable("tab_market") { MarketTab(rootNavController = rootNavController) }
            composable("tab_trade") { TradeTab(rootNavController = rootNavController) }
            composable("tab_social") { SocialTab(rootNavController = rootNavController) }
            composable("tab_me") { MeTab(rootNavController = rootNavController) }
        }
    }
}
