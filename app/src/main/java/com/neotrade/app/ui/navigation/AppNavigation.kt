package com.neotrade.app.ui.navigation

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.neotrade.app.data.model.OrderSide
import com.neotrade.app.data.model.TradeHistory
import com.neotrade.app.ui.components.NetworkStatusBanner
import com.neotrade.app.ui.components.NoInternetScreen
import com.neotrade.app.ui.components.rememberNetworkState
import com.neotrade.app.ui.screens.auth.LoginScreen
import com.neotrade.app.ui.screens.auth.SignUpScreen
import com.neotrade.app.ui.screens.home.HomeScreen
import com.neotrade.app.ui.screens.onboarding.OnboardingScreen
import com.neotrade.app.ui.screens.orders.TradeDetailScreen
import com.neotrade.app.ui.screens.portfolio.AnalyticsDashboard
import com.neotrade.app.ui.screens.portfolio.PortfolioScreen
import com.neotrade.app.ui.screens.profile.ProfileScreen
import com.neotrade.app.ui.screens.search.SearchScreen
import com.neotrade.app.ui.screens.splash.SplashScreen
import com.neotrade.app.ui.screens.trading.TradingScreen
import com.neotrade.app.ui.screens.watchlist.WatchlistScreen
import com.neotrade.app.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

sealed class Screen(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Splash : Screen("splash", "Splash", Icons.Filled.Home, Icons.Outlined.Home)
    data object Onboarding : Screen("onboarding", "Onboarding", Icons.Filled.Home, Icons.Outlined.Home)
    data object Login : Screen("login", "Login", Icons.Filled.Home, Icons.Outlined.Home)
    data object SignUp : Screen("signup", "SignUp", Icons.Filled.Home, Icons.Outlined.Home)
    data object Home : Screen("home", "Home", Icons.Filled.Home, Icons.Outlined.Home)
    data object Watchlist : Screen("watchlist", "Watchlist", Icons.Filled.ShowChart, Icons.Outlined.ShowChart)
    data object Search : Screen("search", "Search", Icons.Filled.Search, Icons.Outlined.Search)
    data object Portfolio : Screen("portfolio", "Portfolio", Icons.Filled.BarChart, Icons.Outlined.BarChart)
    data object Profile : Screen("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
    data object Analytics : Screen("analytics", "Analytics", Icons.Filled.BarChart, Icons.Outlined.BarChart)
    data object Trading : Screen("trading/{symbol}", "Trading", Icons.Filled.ShowChart, Icons.Outlined.ShowChart) {
        fun createRoute(symbol: String) = "trading/$symbol"
    }
    data object TradeDetail : Screen("trade_detail/{tradeId}/{symbol}/{name}/{side}/{qty}/{price}/{pnl}/{time}", "TradeDetail", Icons.Filled.BarChart, Icons.Outlined.BarChart) {
        fun createRoute(trade: TradeHistory): String {
            return "trade_detail/${trade.id}/${trade.symbol}/${trade.name.replace("/", "-")}/${trade.side.name}/${trade.quantity}/${trade.price}/${trade.pnl}/${trade.executedAt}"
        }
    }
}

private const val PREFS_NAME = "neotrade_prefs"
private const val KEY_ONBOARDING_DONE = "onboarding_done"

@Composable
fun AppNavigation(
    isDarkMode: Boolean = true,
    onDarkModeToggle: (Boolean) -> Unit = {},
    biometricEnabled: Boolean = false,
    onBiometricToggle: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isConnected by rememberNetworkState()
    val authViewModel: AuthViewModel = hiltViewModel()

    val bottomBarScreens = listOf(Screen.Home, Screen.Watchlist, Screen.Search, Screen.Portfolio, Screen.Profile)
    val showBottomBar = currentDestination?.route in bottomBarScreens.map { it.route }
    val noBannerScreens = listOf(Screen.Splash.route, Screen.Onboarding.route, Screen.Login.route, Screen.SignUp.route)
    val hideBanner = currentDestination?.route in noBannerScreens

    if (!isConnected && !hideBanner && currentDestination?.route != null) {
        NoInternetScreen(onRetry = { })
        return
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    bottomBarScreens.forEach { screen ->
                        val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true; restoreState = true
                                }
                            },
                            icon = { Icon(if (selected) screen.selectedIcon else screen.unselectedIcon, screen.label) },
                            label = { Text(screen.label, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (!hideBanner) NetworkStatusBanner(isConnected = isConnected)

            Box(Modifier.weight(1f)) {
                NavHost(navController = navController, startDestination = Screen.Splash.route) {
                    composable(Screen.Splash.route) {
                        SplashScreen(onSplashFinished = {
                            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                            val next = when {
                                !prefs.getBoolean(KEY_ONBOARDING_DONE, false) -> Screen.Onboarding.route
                                !authViewModel.isLoggedIn -> Screen.Login.route
                                else -> Screen.Home.route
                            }
                            navController.navigate(next) { popUpTo(Screen.Splash.route) { inclusive = true } }
                        })
                    }

                    composable(Screen.Onboarding.route) {
                        OnboardingScreen(onFinished = {
                            scope.launch { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_ONBOARDING_DONE, true).apply() }
                            navController.navigate(Screen.Login.route) { popUpTo(Screen.Onboarding.route) { inclusive = true } }
                        })
                    }

                    composable(Screen.Login.route) {
                        LoginScreen(
                            onLoginSuccess = {
                                navController.navigate(Screen.Home.route) { popUpTo(Screen.Login.route) { inclusive = true } }
                            },
                            onNavigateToSignUp = { navController.navigate(Screen.SignUp.route) }
                        )
                    }

                    composable(Screen.SignUp.route) {
                        SignUpScreen(
                            onSignUpSuccess = {
                                navController.navigate(Screen.Home.route) { popUpTo(Screen.SignUp.route) { inclusive = true } }
                            },
                            onNavigateToLogin = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.Home.route) {
                        HomeScreen(
                            onStockClick = { navController.navigate(Screen.Trading.createRoute(it)) },
                            onSearchClick = { navController.navigate(Screen.Search.route) }
                        )
                    }

                    composable(Screen.Watchlist.route) {
                        WatchlistScreen(onStockClick = { navController.navigate(Screen.Trading.createRoute(it)) })
                    }

                    composable(Screen.Search.route) {
                        SearchScreen(
                            onStockClick = { navController.navigate(Screen.Trading.createRoute(it)) },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.Portfolio.route) {
                        PortfolioScreen(
                            onStockClick = { navController.navigate(Screen.Trading.createRoute(it)) },
                            onAnalyticsClick = { navController.navigate(Screen.Analytics.route) },
                            onTradeClick = { trade -> navController.navigate(Screen.TradeDetail.createRoute(trade)) }
                        )
                    }

                    composable(Screen.Profile.route) {
                        ProfileScreen(
                            isDarkMode = isDarkMode, onDarkModeToggle = onDarkModeToggle,
                            biometricEnabled = biometricEnabled, onBiometricToggle = onBiometricToggle,
                            onResetWallet = { },
                            onLogout = {
                                authViewModel.logout()
                                navController.navigate(Screen.Login.route) { popUpTo(0) { inclusive = true } }
                            }
                        )
                    }

                    composable(Screen.Analytics.route) {
                        AnalyticsDashboard(onBackClick = { navController.popBackStack() })
                    }

                    composable(
                        route = Screen.Trading.route,
                        arguments = listOf(navArgument("symbol") { type = NavType.StringType })
                    ) { backStackEntry ->
                        TradingScreen(
                            symbol = backStackEntry.arguments?.getString("symbol") ?: "",
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Screen.TradeDetail.route,
                        arguments = listOf(
                            navArgument("tradeId") { type = NavType.LongType },
                            navArgument("symbol") { type = NavType.StringType },
                            navArgument("name") { type = NavType.StringType },
                            navArgument("side") { type = NavType.StringType },
                            navArgument("qty") { type = NavType.IntType },
                            navArgument("price") { type = NavType.FloatType },
                            navArgument("pnl") { type = NavType.FloatType },
                            navArgument("time") { type = NavType.LongType }
                        )
                    ) { backStackEntry ->
                        val args = backStackEntry.arguments!!
                        val trade = TradeHistory(
                            id = args.getLong("tradeId"),
                            symbol = args.getString("symbol") ?: "",
                            name = (args.getString("name") ?: "").replace("-", "/"),
                            side = OrderSide.valueOf(args.getString("side") ?: "BUY"),
                            quantity = args.getInt("qty"),
                            price = args.getFloat("price").toDouble(),
                            pnl = args.getFloat("pnl").toDouble(),
                            executedAt = args.getLong("time")
                        )
                        TradeDetailScreen(trade = trade, onBackClick = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}