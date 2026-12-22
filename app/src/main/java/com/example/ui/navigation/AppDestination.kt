package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.graphics.vector.ImageVector

sealed class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null,
) {
    data object Home : AppDestination("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home)
    data object Study : AppDestination("study", "Study", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook)
    data object Fitness : AppDestination("fitness", "Fitness", Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter)
    data object Planner : AppDestination("planner", "Planner", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth)
    data object Life : AppDestination("life", "Life", Icons.Rounded.Spa, Icons.Outlined.Spa)
    data object Settings : AppDestination("settings", "Settings")

    companion object {
        val bottomTabs: List<AppDestination> = listOf(Home, Study, Fitness, Planner, Life)
    }
}
