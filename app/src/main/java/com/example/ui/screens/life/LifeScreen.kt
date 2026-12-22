package com.example.ui.screens.life

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R

@Composable
fun LifeScreen(
    viewModel: LifeViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Life",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${state.todayCompletedPrayers.size}/5 prayers · ${state.todayWaterMl} ml water",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("life_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.open_settings),
                    )
                }
            }

            SecondaryScrollableTabRow(
                selectedTabIndex = state.selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
                edgePadding = 12.dp,
            ) {
                LifeTab.entries.forEach { tab ->
                    Tab(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        text = { Text(tab.label) },
                        modifier = Modifier.testTag("life_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            when (state.selectedTab) {
                LifeTab.PRAYERS -> PrayersTab(
                    preferences = state.preferences,
                    prayerLogs = state.prayerLogs,
                    todayCompleted = state.todayCompletedPrayers,
                    onTogglePrayer = viewModel::togglePrayerToday,
                    onSetMethod = { viewModel.setPrayerMethod(context, it) },
                    onSetMadhab = { viewModel.setPrayerMadhab(context, it) },
                    onSetLocation = { useGps, city, lat, lon ->
                        viewModel.setPrayerLocation(context, useGps, city, lat, lon)
                    },
                    onSetNotifications = { viewModel.setPrayerNotifications(context, it) },
                    modifier = Modifier.weight(1f),
                )

                LifeTab.WATER -> WaterTab(
                    todayTotalMl = state.todayWaterMl,
                    targetMl = state.preferences.waterTargetMl,
                    logs = state.waterLogs,
                    onAddWater = viewModel::addWater,
                    onDeleteLog = viewModel::deleteWaterLog,
                    onSetTarget = viewModel::setWaterTarget,
                    modifier = Modifier.weight(1f),
                )

                LifeTab.SLEEP -> SleepTab(
                    logs = state.sleepLogs,
                    onSaveSleep = viewModel::saveSleepLog,
                    onDeleteSleep = viewModel::deleteSleepLog,
                    modifier = Modifier.weight(1f),
                )

                LifeTab.HABITS -> HabitsTab(
                    habits = state.habits,
                    habitLogs = state.habitLogs,
                    onSaveHabit = viewModel::saveHabit,
                    onDeleteHabit = viewModel::deleteHabit,
                    onToggleToday = viewModel::toggleHabitToday,
                    modifier = Modifier.weight(1f),
                )

                LifeTab.GOALS -> GoalsTab(
                    goals = state.goals,
                    onSaveGoal = viewModel::saveGoal,
                    onToggleMilestone = viewModel::toggleMilestone,
                    onDeleteGoal = viewModel::deleteGoal,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
