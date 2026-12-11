package app.hydra.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import app.hydra.feature.diagnostics.navigation.DiagnosticsRoute
import app.hydra.feature.history.navigation.HistoryDetailRoute
import app.hydra.feature.history.navigation.HistoryRoute
import app.hydra.feature.home.navigation.HomeRoute
import app.hydra.feature.preview.navigation.PreviewRoute
import app.hydra.feature.queue.navigation.JobDetailRoute
import app.hydra.feature.queue.navigation.QueueRoute
import app.hydra.feature.settings.navigation.AboutRoute
import app.hydra.feature.settings.navigation.AccountsRoute
import app.hydra.feature.settings.navigation.AdvancedSettingsRoute
import app.hydra.feature.settings.navigation.DownloadOptionsRoute
import app.hydra.feature.settings.navigation.SettingsRoute
import app.hydra.feature.settings.navigation.StorageSettingsRoute
import app.hydra.feature.updates.navigation.UpdatesRoute
import app.hydra.feature.diagnostics.DiagnosticsRoute as DiagnosticsScreen
import app.hydra.feature.history.HistoryDetailRoute as HistoryDetailScreen
import app.hydra.feature.history.HistoryRoute as HistoryScreen
import app.hydra.feature.home.HomeRoute as HomeScreen
import app.hydra.feature.preview.PreviewRoute as PreviewScreen
import app.hydra.feature.queue.JobDetailRoute as JobDetailScreen
import app.hydra.feature.queue.QueueRoute as QueueScreen
import app.hydra.feature.settings.AboutRoute as AboutScreen
import app.hydra.feature.settings.AccountsRoute as AccountsScreen
import app.hydra.feature.settings.AdvancedSettingsRoute as AdvancedScreen
import app.hydra.feature.settings.DownloadOptionsRoute as DownloadOptionsScreen
import app.hydra.feature.settings.SettingsRoute as SettingsScreen
import app.hydra.feature.settings.StorageSettingsRoute as StorageScreen
import app.hydra.feature.updates.UpdatesRoute as UpdatesScreen

/** Tabs shown in the bottom bar (§21). */
private enum class TopTab(
    val label: String,
    val icon: ImageVector,
    val route: Any,
) {
    HOME("Home", Icons.Default.Home, HomeRoute),
    QUEUE("Queue", Icons.Default.PlaylistPlay, QueueRoute),
    HISTORY("History", Icons.Default.History, HistoryRoute),
    SETTINGS("Settings", Icons.Default.Settings, SettingsRoute),
}

/**
 * Single NavHost with a bottom bar on compact widths (§21).
 *
 * Deep links: `hydra://queue`, `hydra://history`. Tab state is saved and restored per tab.
 */
@Composable
public fun HydraNavHost(initialUrl: String? = null) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                TopTab.entries.forEach { tab ->
                    val selected =
                        when (tab) {
                            TopTab.HOME -> currentDestination?.hasRoute(HomeRoute::class) == true
                            TopTab.QUEUE -> currentDestination?.hasRoute(QueueRoute::class) == true
                            TopTab.HISTORY -> currentDestination?.hasRoute(HistoryRoute::class) == true
                            TopTab.SETTINGS -> currentDestination?.hasRoute(SettingsRoute::class) == true
                        }
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(padding),
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onNavigateToPreview = { url -> navController.navigate(PreviewRoute(url)) },
                    onNavigateToQueue = { navController.navigate(QueueRoute) },
                    prefillUrl = initialUrl,
                )
            }
            composable<PreviewRoute> {
                PreviewScreen(
                    onBack = { navController.popBackStack() },
                    onEnqueued = {
                        navController.navigate(QueueRoute) {
                            popUpTo(HomeRoute) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable<QueueRoute>(
                deepLinks = listOf(navDeepLink { uriPattern = "hydra://queue" }),
            ) {
                QueueScreen(onOpenDetail = { jobId -> navController.navigate(JobDetailRoute(jobId)) })
            }
            composable<HistoryRoute>(
                deepLinks = listOf(navDeepLink { uriPattern = "hydra://history" }),
            ) {
                HistoryScreen(onOpenDetail = { id -> navController.navigate(HistoryDetailRoute(id)) })
            }
            composable<HistoryDetailRoute> {
                // The id arrives in the ViewModel's SavedStateHandle.
                HistoryDetailScreen(onBack = { navController.popBackStack() })
            }
            composable<JobDetailRoute> {
                JobDetailScreen(onBack = { navController.popBackStack() })
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    onOpenAccounts = { navController.navigate(AccountsRoute) },
                    onOpenStorage = { navController.navigate(StorageSettingsRoute) },
                    onOpenDownloads = { navController.navigate(DownloadOptionsRoute) },
                    onOpenAdvanced = { navController.navigate(AdvancedSettingsRoute) },
                    onOpenUpdates = { navController.navigate(UpdatesRoute) },
                    onOpenDiagnostics = { navController.navigate(DiagnosticsRoute) },
                    onOpenAbout = { navController.navigate(AboutRoute) },
                )
            }
            composable<AccountsRoute> {
                AccountsScreen(onBack = { navController.popBackStack() })
            }
            composable<StorageSettingsRoute> {
                StorageScreen(onBack = { navController.popBackStack() })
            }
            composable<DownloadOptionsRoute> {
                DownloadOptionsScreen(onBack = { navController.popBackStack() })
            }
            composable<AdvancedSettingsRoute> {
                AdvancedScreen(onBack = { navController.popBackStack() })
            }
            composable<AboutRoute> {
                AboutScreen(onBack = { navController.popBackStack() })
            }
            composable<UpdatesRoute> {
                UpdatesScreen(onBack = { navController.popBackStack() })
            }
            composable<DiagnosticsRoute> {
                DiagnosticsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
