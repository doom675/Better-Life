package com.example.ui.screens.study

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.StudyTimerMode
import com.example.data.local.entity.SubjectEntity
import com.example.service.PomodoroPhase
import com.example.service.StudyTimerService
import com.example.service.StudyTimerState
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoTextStyle

@Composable
fun TimerTab(
    timerState: StudyTimerState,
    subjects: List<SubjectEntity>,
    onSetMode: (StudyTimerMode) -> Unit,
    onSetPhase: (PomodoroPhase) -> Unit,
    onSetSubject: (SubjectEntity?) -> Unit,
    onUpdateDurations: (Int, Int, Int) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onSaveAndStop: () -> Unit,
    onReset: () -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showConfigDialog by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        // Start timer regardless; foreground notification displays cleanly if granted.
        onStartOrResume()
    }

    val startWithPermissionCheck = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !StudyTimerService.hasNotificationPermission(context)
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onStartOrResume()
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = timerState.progressFraction,
        animationSpec = tween(durationMillis = 350),
        label = "timer_progress",
    )

    val ringColor = if (timerState.mode == StudyTimerMode.POMODORO && timerState.phase != PomodoroPhase.FOCUS) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Mode switch
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = timerState.mode == StudyTimerMode.POMODORO,
                        onClick = { onSetMode(StudyTimerMode.POMODORO) },
                        enabled = !timerState.isStarted,
                        label = { Text("Pomodoro") },
                        modifier = Modifier.testTag("timer_mode_pomodoro"),
                    )
                    FilterChip(
                        selected = timerState.mode == StudyTimerMode.STOPWATCH,
                        onClick = { onSetMode(StudyTimerMode.STOPWATCH) },
                        enabled = !timerState.isStarted,
                        label = { Text("Stopwatch") },
                        modifier = Modifier.testTag("timer_mode_stopwatch"),
                    )
                }
                IconButton(
                    onClick = { showConfigDialog = true },
                    enabled = !timerState.isStarted,
                    modifier = Modifier.testTag("timer_settings_button"),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Adjust Pomodoro durations")
                }
            }
        }

        // Subject selector
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Linked subject",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = timerState.subjectId == null,
                            onClick = { onSetSubject(null) },
                            enabled = !timerState.isStarted,
                            label = { Text("General") },
                        )
                    }
                    items(subjects, key = { it.id }) { subject ->
                        FilterChip(
                            selected = timerState.subjectId == subject.id,
                            onClick = { onSetSubject(subject) },
                            enabled = !timerState.isStarted,
                            label = { Text(subject.name) },
                        )
                    }
                }
            }
        }

        // Main timer card
        item {
            BetterLifeCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (timerState.mode == StudyTimerMode.POMODORO) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PomodoroPhase.entries) { phase ->
                                FilterChip(
                                    selected = timerState.phase == phase,
                                    onClick = { onSetPhase(phase) },
                                    enabled = !timerState.isStarted,
                                    label = { Text(phase.label) },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Box(
                        modifier = Modifier.size(230.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            val strokeWidth = 14.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = StudyTimerService.formatClock(timerState.displaySeconds),
                                style = MonoTextStyle.copy(
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = timerState.subjectName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (timerState.isRunning) {
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusPill(
                                    text = "Running in background",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (timerState.isStarted) {
                            OutlinedButton(
                                onClick = onReset,
                                modifier = Modifier.testTag("timer_reset_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset")
                            }
                        }

                        Button(
                            onClick = {
                                if (timerState.isRunning) onPause() else startWithPermissionCheck()
                            },
                            modifier = Modifier.testTag("timer_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when {
                                    timerState.isRunning -> "Pause"
                                    timerState.isStarted -> "Resume"
                                    else -> "Start"
                                }
                            )
                        }

                        if (timerState.isStarted &&
                            (timerState.mode == StudyTimerMode.STOPWATCH || timerState.phase == PomodoroPhase.FOCUS)
                        ) {
                            FilledTonalButton(
                                onClick = onSaveAndStop,
                                modifier = Modifier.testTag("timer_save_button"),
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save")
                            }
                        }
                    }

                    if (timerState.mode == StudyTimerMode.POMODORO) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Completed today: ${timerState.completedPomodoros} · ${timerState.focusMinutes}m / ${timerState.shortBreakMinutes}m / ${timerState.longBreakMinutes}m",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        timerState.lastSavedMessage?.let { msg ->
            item {
                BetterLifeCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onClearMessage) {
                            Text("OK")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showConfigDialog) {
        PomodoroConfigDialog(
            focusMin = timerState.focusMinutes,
            shortMin = timerState.shortBreakMinutes,
            longMin = timerState.longBreakMinutes,
            onDismiss = { showConfigDialog = false },
            onSave = { f, s, l ->
                onUpdateDurations(f, s, l)
                showConfigDialog = false
            },
        )
    }
}

@Composable
private fun PomodoroConfigDialog(
    focusMin: Int,
    shortMin: Int,
    longMin: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int) -> Unit,
) {
    var focus by remember { mutableStateOf(focusMin.toString()) }
    var shortBreak by remember { mutableStateOf(shortMin.toString()) }
    var longBreak by remember { mutableStateOf(longMin.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pomodoro durations") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = focus,
                    onValueChange = { focus = it.filter(Char::isDigit) },
                    label = { Text("Focus (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = shortBreak,
                    onValueChange = { shortBreak = it.filter(Char::isDigit) },
                    label = { Text("Short break (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = longBreak,
                    onValueChange = { longBreak = it.filter(Char::isDigit) },
                    label = { Text("Long break (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val f = focus.toIntOrNull()?.coerceIn(1, 180) ?: focusMin
                    val s = shortBreak.toIntOrNull()?.coerceIn(1, 60) ?: shortMin
                    val l = longBreak.toIntOrNull()?.coerceIn(1, 90) ?: longMin
                    onSave(f, s, l)
                },
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
