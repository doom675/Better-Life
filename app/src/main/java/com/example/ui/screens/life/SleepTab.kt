package com.example.ui.screens.life

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.SleepLogEntity
import com.example.data.repository.LifeRepository
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoTextStyle
import com.example.util.DateUtils

@Composable
fun SleepTab(
    logs: List<SleepLogEntity>,
    onSaveSleep: (String, Int, Int, String) -> Unit,
    onDeleteSleep: (SleepLogEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<SleepLogEntity?>(null) }

    val todayKey = remember { DateUtils.todayDateKey() }
    val last7Keys = remember(todayKey) { (6 downTo 0).map { DateUtils.addDaysToDateKey(todayKey, -it) } }
    val logMap = remember(logs) { logs.associateBy { it.dateKey } }
    val avgMinutes = remember(logs, last7Keys) {
        val recent = last7Keys.mapNotNull(logMap::get)
        if (recent.isEmpty()) 0 else recent.sumOf { it.durationMinutes } / recent.size
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sleep Log", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = {
                        editingLog = logMap[todayKey]
                        showDialog = true
                    },
                    modifier = Modifier.testTag("log_sleep_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log Sleep")
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Bedtime,
                    title = "No sleep entries yet",
                    description = "Record your bedtime and wake time to automatically track hours and view your weekly sleep chart.",
                )
            }
        } else {
            item {
                BetterLifeCard {
                    Text("7-day average", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = LifeRepository.formatDurationHoursMinutes(avgMinutes),
                        style = MonoTextStyle.copy(
                            fontSize = MaterialTheme.typography.headlineLarge.fontSize,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val barColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        val slot = size.width / last7Keys.size
                        val barW = (slot * 0.56f).coerceAtMost(32.dp.toPx())
                        val maxMins = 600f // 10 hours reference
                        last7Keys.forEachIndexed { idx, key ->
                            val x = idx * slot + (slot - barW) / 2f
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                            val mins = logMap[key]?.durationMinutes ?: 0
                            if (mins > 0) {
                                val h = (mins / maxMins).coerceIn(0f, 1f) * size.height
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        last7Keys.forEach { key ->
                            Text(key.takeLast(2), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { SectionHeader(title = "History", trailingText = "${logs.size}") }
            items(logs, key = { it.dateKey }) { log ->
                BetterLifeCard(onClick = {
                    editingLog = log
                    showDialog = true
                }) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.dateKey, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${DateUtils.formatMinutesOfDay(log.bedtimeMinutes)} → ${DateUtils.formatMinutesOfDay(log.wakeMinutes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = LifeRepository.formatDurationHoursMinutes(log.durationMinutes),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        IconButton(onClick = { onDeleteSleep(log) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete sleep log", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDialog) {
        SleepFormDialog(
            initial = editingLog,
            defaultDateKey = editingLog?.dateKey ?: todayKey,
            onDismiss = { showDialog = false },
            onConfirm = { dateKey, bed, wake, notes ->
                onSaveSleep(dateKey, bed, wake, notes)
                showDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepFormDialog(
    initial: SleepLogEntity?,
    defaultDateKey: String,
    onDismiss: () -> Unit,
    onConfirm: (String, Int, Int, String) -> Unit,
) {
    var bedtime by remember { mutableIntStateOf(initial?.bedtimeMinutes ?: (23 * 60 + 30)) }
    var wake by remember { mutableIntStateOf(initial?.wakeMinutes ?: (7 * 60)) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var pickingBed by remember { mutableStateOf(false) }
    var pickingWake by remember { mutableStateOf(false) }

    val duration = LifeRepository.computeSleepDurationMinutes(bedtime, wake)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep for $defaultDateKey") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickingBed = true }, modifier = Modifier.weight(1f)) {
                        Text("Bed: ${DateUtils.formatMinutesOfDay(bedtime)}", maxLines = 1)
                    }
                    OutlinedButton(onClick = { pickingWake = true }, modifier = Modifier.weight(1f)) {
                        Text("Wake: ${DateUtils.formatMinutesOfDay(wake)}", maxLines = 1)
                    }
                }
                Text(
                    text = "Total sleep: ${LifeRepository.formatDurationHoursMinutes(duration)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(defaultDateKey, bedtime, wake, notes) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (pickingBed) {
        val tp = rememberTimePickerState(bedtime / 60, bedtime % 60)
        AlertDialog(
            onDismissRequest = { pickingBed = false },
            title = { Text("Bedtime") },
            text = { TimePicker(tp) },
            confirmButton = {
                TextButton(onClick = {
                    bedtime = tp.hour * 60 + tp.minute
                    pickingBed = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingBed = false }) { Text("Cancel") } },
        )
    }
    if (pickingWake) {
        val tp = rememberTimePickerState(wake / 60, wake % 60)
        AlertDialog(
            onDismissRequest = { pickingWake = false },
            title = { Text("Wake time") },
            text = { TimePicker(tp) },
            confirmButton = {
                TextButton(onClick = {
                    wake = tp.hour * 60 + tp.minute
                    pickingWake = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingWake = false }) { Text("Cancel") } },
        )
    }
}
