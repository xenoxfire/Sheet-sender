package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.DashboardRoute
import com.example.ui.navigation.LogsHistoryRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SheetCheckRoute
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LogsHistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SheetCheckScreen
import com.example.ui.theme.SheetSenderTheme
import com.example.ui.viewmodel.MainAppViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainAppViewModel = hiltViewModel()
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val isRunning by mainViewModel.isRunning.collectAsStateWithLifecycle()

            SheetSenderTheme(themeMode = themeMode) {
                SheetSenderRootScaffold(isRunning = isRunning)
            }
        }
    }
}

private data class NavDestinationItem(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun SheetSenderRootScaffold(isRunning: Boolean) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val destinations = listOf(
        NavDestinationItem(
            route = DashboardRoute,
            label = "Control",
            selectedIcon = Icons.Filled.Dashboard,
            unselectedIcon = Icons.Outlined.Dashboard,
            testTag = "nav_dashboard"
        ),
        NavDestinationItem(
            route = SheetCheckRoute,
            label = "Sheet",
            selectedIcon = Icons.Filled.TableChart,
            unselectedIcon = Icons.Outlined.TableChart,
            testTag = "nav_sheet"
        ),
        NavDestinationItem(
            route = LogsHistoryRoute,
            label = "Logs",
            selectedIcon = Icons.Filled.Terminal,
            unselectedIcon = Icons.Outlined.Terminal,
            testTag = "nav_logs"
        ),
        NavDestinationItem(
            route = SettingsRoute,
            label = "Settings",
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "nav_settings"
        )
    )

    fun navigateTo(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        destinations.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
                                    if (item.route == DashboardRoute && isRunning) {
                                        BadgedBox(badge = { Badge() }) {
                                            Icon(iconVector, contentDescription = item.label)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = item.label)
                                    }
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        destinations.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
                                    if (item.route == DashboardRoute && isRunning) {
                                        BadgedBox(badge = { Badge() }) {
                                            Icon(iconVector, contentDescription = item.label)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = item.label)
                                    }
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = DashboardRoute,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<DashboardRoute> {
                        DashboardScreen(
                            onNavigateToSettings = { navigateTo(SettingsRoute) },
                            onNavigateToSheetCheck = { navigateTo(SheetCheckRoute) },
                            onNavigateToLogs = { navigateTo(LogsHistoryRoute) }
                        )
                    }
                    composable<SheetCheckRoute> {
                        SheetCheckScreen()
                    }
                    composable<LogsHistoryRoute> {
                        LogsHistoryScreen()
                    }
                    composable<SettingsRoute> {
                        SettingsScreen()
                    }
                }
            }
        }
    }
}
