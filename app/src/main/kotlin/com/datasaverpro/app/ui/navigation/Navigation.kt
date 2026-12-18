package com.datasaverpro.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.datasaverpro.app.ui.appdetail.AppDetailScreen
import com.datasaverpro.app.ui.apps.AppsScreen
import com.datasaverpro.app.ui.autosaver.AutoSaverScreen
import com.datasaverpro.app.ui.components.GlassPillNav
import com.datasaverpro.app.ui.dashboard.DashboardScreen
import com.datasaverpro.app.ui.logs.LogsScreen
import com.datasaverpro.app.ui.settings.SettingsScreen
import com.datasaverpro.app.ui.speed.SpeedLimiterScreen
import com.datasaverpro.app.ui.stats.StatsScreen
import com.datasaverpro.app.ui.theme.DspColors

/**
 * Activity-provided callbacks that require an Activity/Context (VPN consent,
 * settings intents, notification permission, share sheet, SAF backup
 * documents). Passed down so ViewModels/screens stay pure.
 */
data class AppActions(
    val toggleVpn: (Boolean) -> Unit,
    val restartTunnel: () -> Unit,
    val requestUsageAccess: () -> Unit,
    val requestNotifications: () -> Unit,
    val requestBatteryExemption: () -> Unit,
    val openVendorSettings: () -> Unit,
    val exportLogs: (String) -> Unit,
    val exportConfig: () -> Unit,
    val importConfig: () -> Unit,
)

sealed class Destination(val route: String, val label: String, val icon: ImageVector) {
    data object Home : Destination("home", "Home", Icons.Outlined.Home)
    data object Apps : Destination("apps", "Apps", Icons.Outlined.Apps)
    data object Speed : Destination("speed", "Speed", Icons.Outlined.Speed)
    data object Usage : Destination("usage", "Usage", Icons.Outlined.QueryStats)
    data object Settings : Destination("settings", "Settings", Icons.Outlined.Settings)
    data object AutoSaver : Destination("autosaver", "Auto Saver", Icons.Outlined.DataSaverOn)
    data object Logs : Destination("logs", "Logs", Icons.Outlined.Article)

    companion object {
        val bottomBar = listOf(Home, Apps, Speed, Usage, Settings)
        fun appDetail(pkg: String) = "appdetail/$pkg"
        const val APP_DETAIL_ROUTE = "appdetail/{package}"
        const val AUTO_SAVER_ROUTE = "autosaver"
        const val LOGS_ROUTE = "logs"
    }
}

@Composable
fun DataSaverNavGraph(actions: AppActions) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = Destination.bottomBar.any { it.route == currentRoute }

    Scaffold(
        containerColor = DspColors.Black,
        bottomBar = {
            if (showBottomBar) {
                GlassPillNav(
                    destinations = Destination.bottomBar,
                    currentRoute = currentRoute,
                    onSelect = { dest ->
                        nav.navigate(dest.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Destination.Home.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Destination.Home.route) {
                DashboardScreen(
                    actions = actions,
                    onOpenApps = { nav.navigate(Destination.Apps.route) },
                    onOpenSpeed = { nav.navigate(Destination.Speed.route) },
                    onOpenAutoSaver = { nav.navigate(Destination.AutoSaver.route) },
                    onOpenUsage = { nav.navigate(Destination.Usage.route) },
                    onOpenLogs = { nav.navigate(Destination.Logs.route) },
                    onOpenSettings = { nav.navigate(Destination.Settings.route) },
                    onOpenApp = { pkg -> nav.navigate(Destination.appDetail(pkg)) },
                )
            }
            composable(Destination.Apps.route) {
                AppsScreen(onOpenApp = { pkg -> nav.navigate(Destination.appDetail(pkg)) })
            }
            composable(Destination.Speed.route) {
                SpeedLimiterScreen(
                    onOpenApp = { pkg -> nav.navigate(Destination.appDetail(pkg)) },
                    onOpenApps = { nav.navigate(Destination.Apps.route) },
                )
            }
            composable(Destination.Usage.route) { StatsScreen() }
            composable(Destination.Settings.route) {
                SettingsScreen(
                    actions = actions,
                    onOpenLogs = { nav.navigate(Destination.Logs.route) },
                )
            }
            composable(Destination.AUTO_SAVER_ROUTE) {
                AutoSaverScreen(
                    actions = actions,
                    onBack = { nav.popBackStack() },
                    onOpenApps = { nav.navigate(Destination.Apps.route) },
                    onOpenApp = { pkg -> nav.navigate(Destination.appDetail(pkg)) },
                )
            }
            composable(Destination.LOGS_ROUTE) {
                LogsScreen(
                    actions = actions,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(
                route = Destination.APP_DETAIL_ROUTE,
                arguments = listOf(navArgument("package") { type = NavType.StringType }),
            ) { entry ->
                AppDetailScreen(
                    packageName = entry.arguments?.getString("package").orEmpty(),
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}
