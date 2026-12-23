package com.solook.mizan.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.solook.mizan.di.AppContainer
import com.solook.mizan.ui.analytics.AnalyticsScreen
import com.solook.mizan.ui.analytics.AnalyticsViewModel
import com.solook.mizan.ui.library.LibraryScreen
import com.solook.mizan.ui.library.LibraryViewModel
import com.solook.mizan.ui.today.TodayScreen
import com.solook.mizan.ui.today.TodayViewModel
import com.solook.mizan.ui.tools.ToolsHubScreen
import com.solook.mizan.ui.tools.dua.DuaListScreen
import com.solook.mizan.ui.tools.dua.DuaReaderScreen
import com.solook.mizan.ui.tools.dua.DuaViewModel
import com.solook.mizan.ui.tools.journal.JournalScreen
import com.solook.mizan.ui.tools.journal.JournalViewModel
import com.solook.mizan.ui.tools.settings.SettingsScreen
import com.solook.mizan.ui.tools.settings.SettingsViewModel
import com.solook.mizan.ui.tools.tasbih.TasbihScreen
import com.solook.mizan.ui.tools.tasbih.TasbihViewModel

object MizanRoute {
    const val TODAY = "today"
    const val ANALYTICS = "analytics"
    const val LIBRARY = "library"
    const val TOOLS = "tools"

    const val TASBIH = "tools/tasbih"
    const val DUA_LIST = "tools/duas"
    const val DUA_READER_ARG = "duaId"
    const val DUA_READER_PATTERN = "tools/duas/{$DUA_READER_ARG}"
    const val JOURNAL = "tools/journal"
    const val SETTINGS = "tools/settings"

    fun duaReader(duaId: String): String = "tools/duas/$duaId"
}

private data class BottomTabItem(
    val route: String,
    val labelFa: String,
    val icon: ImageVector
)

private val TOP_LEVEL_TABS = listOf(
    BottomTabItem(MizanRoute.TODAY, "امروز", Icons.Rounded.WbSunny),
    BottomTabItem(MizanRoute.ANALYTICS, "تحلیل", Icons.Rounded.Insights),
    BottomTabItem(MizanRoute.LIBRARY, "کتابخانه", Icons.Rounded.AutoStories),
    BottomTabItem(MizanRoute.TOOLS, "ابزارها", Icons.Rounded.GridView)
)

private val TOP_LEVEL_ROUTE_SET = TOP_LEVEL_TABS.map { it.route }.toSet()

@Composable
fun MizanNavGraph(
    appContainer: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in TOP_LEVEL_ROUTE_SET

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    val currentDestination = backStackEntry?.destination
                    TOP_LEVEL_TABS.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.labelFa
                                )
                            },
                            label = {
                                Text(
                                    text = tab.labelFa,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = MizanRoute.TODAY,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(MizanRoute.TODAY) {
                val vm: TodayViewModel = viewModel(factory = appContainer.viewModelFactory)
                TodayScreen(
                    viewModel = vm,
                    onNavigateToTasbih = { navController.navigate(MizanRoute.TASBIH) },
                    onNavigateToLibrary = {
                        navController.navigate(MizanRoute.LIBRARY) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(MizanRoute.ANALYTICS) {
                val vm: AnalyticsViewModel = viewModel(factory = appContainer.viewModelFactory)
                AnalyticsScreen(viewModel = vm)
            }

            composable(MizanRoute.LIBRARY) {
                val vm: LibraryViewModel = viewModel(factory = appContainer.viewModelFactory)
                LibraryScreen(viewModel = vm)
            }

            composable(MizanRoute.TOOLS) {
                ToolsHubScreen(
                    onNavigateToTasbih = { navController.navigate(MizanRoute.TASBIH) },
                    onNavigateToDuas = { navController.navigate(MizanRoute.DUA_LIST) },
                    onNavigateToJournal = { navController.navigate(MizanRoute.JOURNAL) },
                    onNavigateToSettings = { navController.navigate(MizanRoute.SETTINGS) }
                )
            }

            composable(MizanRoute.TASBIH) {
                val vm: TasbihViewModel = viewModel(factory = appContainer.viewModelFactory)
                TasbihScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(MizanRoute.DUA_LIST) {
                val vm: DuaViewModel = viewModel(factory = appContainer.viewModelFactory)
                DuaListScreen(
                    viewModel = vm,
                    onOpenDua = { duaId -> navController.navigate(MizanRoute.duaReader(duaId)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = MizanRoute.DUA_READER_PATTERN,
                arguments = listOf(navArgument(MizanRoute.DUA_READER_ARG) { type = NavType.StringType })
            ) { entry ->
                val duaId = entry.arguments?.getString(MizanRoute.DUA_READER_ARG).orEmpty()
                val vm: DuaViewModel = viewModel(factory = appContainer.viewModelFactory)
                DuaReaderScreen(
                    duaId = duaId,
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(MizanRoute.JOURNAL) {
                val vm: JournalViewModel = viewModel(factory = appContainer.viewModelFactory)
                JournalScreen(
                    viewModel = vm,
                    lockManager = appContainer.lockManager,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(MizanRoute.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = appContainer.viewModelFactory)
                SettingsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
