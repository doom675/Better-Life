package com.example.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.AppDestination
import com.example.ui.screens.fitness.FitnessScreen
import com.example.ui.screens.fitness.FitnessViewModel
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.life.LifeScreen
import com.example.ui.screens.life.LifeViewModel
import com.example.ui.screens.planner.PlannerScreen
import com.example.ui.screens.planner.PlannerViewModel
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.study.StudyScreen
import com.example.ui.screens.study.StudyViewModel

@Composable
fun BetterLifeRoot(
    viewModel: MainViewModel,
    studyViewModel: StudyViewModel,
    fitnessViewModel: FitnessViewModel,
    plannerViewModel: PlannerViewModel,
    lifeViewModel: LifeViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.Home.route

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val showNavigationChrome = currentRoute != AppDestination.Settings.route

    val navigateToTab: (AppDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openSettings: () -> Unit = {
        navController.navigate(AppDestination.Settings.route) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showNavigationChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppDestination.bottomTabs.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest) },
                                icon = {
                                    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
                                    if (icon != null) {
                                        Icon(imageVector = icon, contentDescription = dest.label)
                                    }
                                },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_tab_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showNavigationChrome && useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppDestination.bottomTabs.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest) },
                                icon = {
                                    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
                                    if (icon != null) {
                                        Icon(imageVector = icon, contentDescription = dest.label)
                                    }
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_rail_${dest.route}"),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppDestination.Home.route,
                    modifier = Modifier.weight(1f),
                    enterTransition = { fadeIn(animationSpec = tween(180)) },
                    exitTransition = { fadeOut(animationSpec = tween(120)) },
                    popEnterTransition = { EnterTransition.None + fadeIn(tween(180)) },
                    popExitTransition = { ExitTransition.None + fadeOut(tween(120)) },
                ) {
                    composable(AppDestination.Home.route) {
                        HomeScreen(
                            preferences = preferences,
                            dashboard = dashboard,
                            onNavigateToTab = navigateToTab,
                            onOpenSettings = openSettings,
                            onToggleTheme = viewModel::toggleTheme,
                            onQuickAddWater = viewModel::quickAddWater,
                            onQuickToggleTask = viewModel::quickToggleTask,
                            onQuickAddTask = viewModel::quickAddTask,
                            onQuickAddReminder = { viewModel.quickAddReminder(context, it) },
                            onQuickAddTest = { viewModel.quickAddTest(context, it) },
                        )
                    }

                    composable(AppDestination.Study.route) {
                        StudyScreen(
                            viewModel = studyViewModel,
                            onOpenSettings = openSettings,
                        )
                    }

                    composable(AppDestination.Fitness.route) {
                        FitnessScreen(
                            viewModel = fitnessViewModel,
                            onOpenSettings = openSettings,
                        )
                    }

                    composable(AppDestination.Planner.route) {
                        PlannerScreen(
                            viewModel = plannerViewModel,
                            onOpenSettings = openSettings,
                        )
                    }

                    composable(AppDestination.Life.route) {
                        LifeScreen(
                            viewModel = lifeViewModel,
                            onOpenSettings = openSettings,
                        )
                    }

                    composable(AppDestination.Settings.route) {
                        SettingsScreen(
                            preferences = preferences,
                            statusMessage = statusMessage,
                            onClearStatusMessage = viewModel::clearStatusMessage,
                            onSetUserName = viewModel::setUserName,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetWaterTarget = viewModel::setWaterTarget,
                            onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                            onSetPrayerNotifications = { viewModel.setPrayerNotifications(context, it) },
                            onSetPrayerMethod = { viewModel.setPrayerMethod(context, it) },
                            onSetPrayerMadhab = { viewModel.setPrayerMadhab(context, it) },
                            onSetPrayerLocation = { useGps, city, lat, lon ->
                                viewModel.setPrayerLocation(context, useGps, city, lat, lon)
                            },
                            onExportBackup = { viewModel.exportBackup(context, it) },
                            onImportBackup = { viewModel.importBackup(context, it) },
                            onResetAllData = { viewModel.resetAllData(context) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
