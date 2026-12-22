package com.example.ui.screens.study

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
fun StudyScreen(
    viewModel: StudyViewModel,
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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Study",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${state.subjects.size} subjects · ${state.dueRevisions.size} revisions due",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("study_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.open_settings),
                    )
                }
            }

            // Sub-tabs
            PrimaryTabRow(
                selectedTabIndex = state.selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                StudyTab.entries.forEach { tab ->
                    Tab(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        text = { Text(tab.label) },
                        modifier = Modifier.testTag("study_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            when (state.selectedTab) {
                StudyTab.SUBJECTS -> SubjectsTab(
                    subjects = state.subjects,
                    allTopics = state.topics,
                    dueRevisions = state.dueRevisions,
                    selectedSubject = state.selectedSubject,
                    onSelectSubject = viewModel::selectSubject,
                    onSaveSubject = viewModel::saveSubject,
                    onDeleteSubject = viewModel::deleteSubject,
                    onSaveTopic = viewModel::saveTopic,
                    onDeleteTopic = viewModel::deleteTopic,
                    onUpdateTopicStatus = viewModel::updateTopicStatus,
                    onMarkRevised = viewModel::markTopicRevised,
                    onStartTimerForSubject = { subject ->
                        viewModel.setTimerSubject(subject)
                        viewModel.selectTab(StudyTab.TIMER)
                    },
                    modifier = Modifier.weight(1f),
                )

                StudyTab.TIMER -> TimerTab(
                    timerState = state.timerState,
                    subjects = state.subjects,
                    onSetMode = viewModel::setTimerMode,
                    onSetPhase = viewModel::setTimerPhase,
                    onSetSubject = viewModel::setTimerSubject,
                    onUpdateDurations = viewModel::updatePomodoroDurations,
                    onStartOrResume = { viewModel.startOrResumeTimer(context) },
                    onPause = { viewModel.pauseTimer(context) },
                    onSaveAndStop = { viewModel.saveAndStopTimer(context) },
                    onReset = { viewModel.resetTimer(context) },
                    onClearMessage = viewModel::clearTimerSavedMessage,
                    modifier = Modifier.weight(1f),
                )

                StudyTab.TESTS -> TestsTab(
                    tests = state.tests,
                    subjects = state.subjects,
                    onSaveTest = { test -> viewModel.saveTest(context, test) },
                    onDeleteTest = { test -> viewModel.deleteTest(context, test) },
                    modifier = Modifier.weight(1f),
                )

                StudyTab.HISTORY -> HistoryTab(
                    sessions = state.sessions,
                    subjects = state.subjects,
                    onDeleteSession = viewModel::deleteSession,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
