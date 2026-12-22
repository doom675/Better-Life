package com.example.ui.screens.planner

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
import androidx.compose.material3.PrimaryTabRow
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
fun PlannerScreen(
    viewModel: PlannerViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingCount = state.tasks.count { !it.isCompleted }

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
                        text = "Planner",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "$pendingCount pending tasks · ${state.reminders.count { it.isEnabled }} active reminders",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("planner_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.open_settings),
                    )
                }
            }

            PrimaryTabRow(
                selectedTabIndex = state.selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                PlannerTab.entries.forEach { tab ->
                    Tab(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        text = { Text(tab.label) },
                        modifier = Modifier.testTag("planner_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            when (state.selectedTab) {
                PlannerTab.TIMETABLE -> TimetableTab(
                    entries = state.timetable,
                    selectedDay = state.selectedDayOfWeek,
                    onSelectDay = viewModel::selectDay,
                    onSaveEntry = viewModel::saveTimetableEntry,
                    onDeleteEntry = viewModel::deleteTimetableEntry,
                    modifier = Modifier.weight(1f),
                )

                PlannerTab.TASKS -> TasksTab(
                    tasks = state.tasks,
                    onSaveTask = viewModel::saveTask,
                    onToggleTask = viewModel::toggleTaskCompleted,
                    onToggleSubtask = viewModel::toggleSubtask,
                    onDeleteTask = viewModel::deleteTask,
                    modifier = Modifier.weight(1f),
                )

                PlannerTab.REMINDERS -> RemindersTab(
                    reminders = state.reminders,
                    onSaveReminder = { viewModel.saveReminder(context, it) },
                    onToggleReminder = { reminder, enabled -> viewModel.toggleReminder(context, reminder, enabled) },
                    onDeleteReminder = { viewModel.deleteReminder(context, it) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
