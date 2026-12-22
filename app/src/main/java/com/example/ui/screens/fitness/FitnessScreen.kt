package com.example.ui.screens.fitness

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R

@Composable
fun FitnessScreen(
    viewModel: FitnessViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val currentWorkout = activeWorkout
        if (currentWorkout != null) {
            WorkoutModeView(
                workout = currentWorkout,
                onToggleSet = viewModel::toggleSetCompleted,
                onUpdateReps = viewModel::updateSetReps,
                onUpdateWeight = viewModel::updateSetWeight,
                onUpdateNotes = viewModel::updateWorkoutNotes,
                onAddRest = viewModel::addRestSeconds,
                onSkipRest = viewModel::skipRestTimer,
                onFinish = viewModel::finishAndSaveWorkout,
                onDiscard = viewModel::discardWorkout,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
            )
        } else {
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
                            text = "Fitness",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${state.plans.size} plans · ${state.streaks.first}-day streak",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("fitness_settings_button"),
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
                    FitnessTab.entries.forEach { tab ->
                        Tab(
                            selected = state.selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            text = { Text(tab.label) },
                            modifier = Modifier.testTag("fitness_tab_${tab.name.lowercase()}"),
                        )
                    }
                }

                when (state.selectedTab) {
                    FitnessTab.PLANS -> PlansTab(
                        plans = state.plans,
                        exercises = state.exercises,
                        allPlanExercises = state.planExercises,
                        weekdayAssignments = state.weekdayAssignments,
                        todayPlan = state.todayPlan,
                        selectedPlan = state.selectedPlan,
                        onSelectPlan = viewModel::selectPlan,
                        onSavePlan = viewModel::savePlan,
                        onDeletePlan = viewModel::deletePlan,
                        onSavePlanExercise = viewModel::savePlanExercise,
                        onDeletePlanExercise = viewModel::deletePlanExercise,
                        onMovePlanExercise = viewModel::movePlanExercise,
                        onAssignWeekday = viewModel::assignPlanToWeekday,
                        onStartWorkout = viewModel::startWorkout,
                        onGoToExercises = { viewModel.selectTab(FitnessTab.EXERCISES) },
                        modifier = Modifier.weight(1f),
                    )

                    FitnessTab.EXERCISES -> ExercisesTab(
                        exercises = state.exercises,
                        onSaveExercise = viewModel::saveExercise,
                        onDeleteExercise = viewModel::deleteExercise,
                        modifier = Modifier.weight(1f),
                    )

                    FitnessTab.PROGRESS -> ProgressTab(
                        sessions = state.sessions,
                        setLogs = state.setLogs,
                        streaks = state.streaks,
                        personalRecords = state.personalRecords,
                        onDeleteSession = viewModel::deleteSession,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
