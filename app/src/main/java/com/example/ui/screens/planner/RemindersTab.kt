package com.example.ui.screens.planner

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.RepeatRule
import com.example.service.StudyTimerService
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.util.DateUtils
import java.util.Calendar

@Composable
fun RemindersTab(
    reminders: List<ReminderEntity>,
    onSaveReminder: (ReminderEntity) -> Unit,
    onToggleReminder: (ReminderEntity, Boolean) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var deletingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var pendingEnable by remember { mutableStateOf<ReminderEntity?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingEnable?.let { reminder ->
            onToggleReminder(reminder, granted)
            pendingEnable = null
        }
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
                Text(
                    text = "Reminders",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Button(
                    onClick = {
                        editingReminder = null
                        showDialog = true
                    },
                    modifier = Modifier.testTag("add_reminder_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        if (reminders.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "No reminders yet",
                    description = "Set one-time or repeating alerts. They automatically reschedule after your phone restarts.",
                )
            }
        } else {
            items(reminders, key = { it.id }) { reminder ->
                val rule = runCatching { RepeatRule.valueOf(reminder.repeatRule) }.getOrDefault(RepeatRule.NONE)
                val cal = remember(reminder.triggerAtMillis) {
                    Calendar.getInstance().apply { timeInMillis = reminder.triggerAtMillis }
                }
                val timeText = DateUtils.formatMinutesOfDay(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
                val dateText = DateUtils.formatShortDate(reminder.triggerAtMillis)

                BetterLifeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reminder.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$dateText · $timeText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (reminder.notes.isNotBlank()) {
                                Text(
                                    text = reminder.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (rule != RepeatRule.NONE) {
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusPill(
                                    text = rule.name.lowercase().replaceFirstChar { it.uppercase() },
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Switch(
                            checked = reminder.isEnabled,
                            onCheckedChange = { checked ->
                                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !StudyTimerService.hasNotificationPermission(context)
                                ) {
                                    pendingEnable = reminder
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleReminder(reminder, checked)
                                }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        IconButton(onClick = {
                            editingReminder = reminder
                            showDialog = true
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit reminder", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { deletingReminder = reminder }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDialog) {
        ReminderFormDialog(
            initial = editingReminder,
            onDismiss = { showDialog = false },
            onConfirm = { reminder ->
                onSaveReminder(reminder)
                showDialog = false
            },
        )
    }

    deletingReminder?.let { reminder ->
        AlertDialog(
            onDismissRequest = { deletingReminder = null },
            title = { Text("Delete reminder?") },
            text = { Text("Cancel and delete \"${reminder.title}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteReminder(reminder)
                        deletingReminder = null
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingReminder = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderFormDialog(
    initial: ReminderEntity?,
    onDismiss: () -> Unit,
    onConfirm: (ReminderEntity) -> Unit,
) {
    val context = LocalContext.current
    val initialCal = remember(initial) {
        Calendar.getInstance().apply {
            if (initial != null) timeInMillis = initial.triggerAtMillis
            else add(Calendar.HOUR_OF_DAY, 1)
        }
    }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var dateEpochDay by remember { mutableLongStateOf(DateUtils.millisToEpochDay(initialCal.timeInMillis)) }
    var timeMinutes by remember { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY) * 60 + initialCal.get(Calendar.MINUTE)) }
    var repeatRule by remember {
        mutableStateOf(
            initial?.repeatRule?.let { runCatching { RepeatRule.valueOf(it) }.getOrNull() }
                ?: RepeatRule.NONE
        )
    }
    var titleError by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Reminder" else "Edit Reminder") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = false
                    },
                    label = { Text("Reminder title *") },
                    isError = titleError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("reminder_title_input"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                        Text(DateUtils.formatEpochDay(dateEpochDay), maxLines = 1)
                    }
                    OutlinedButton(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f)) {
                        Text(DateUtils.formatMinutesOfDay(timeMinutes), maxLines = 1)
                    }
                }
                Text("Repeat", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(RepeatRule.NONE, RepeatRule.DAILY, RepeatRule.WEEKDAYS, RepeatRule.WEEKLY)) { rule ->
                        FilterChip(
                            selected = repeatRule == rule,
                            onClick = { repeatRule = rule },
                            label = { Text(rule.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        titleError = true
                        return@Button
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !StudyTimerService.hasNotificationPermission(context)
                    ) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    val triggerMillis = DateUtils.epochDayAndMinutesToMillis(dateEpochDay, timeMinutes)
                    onConfirm(
                        (initial ?: ReminderEntity(title = trimmed, triggerAtMillis = triggerMillis)).copy(
                            title = trimmed,
                            notes = notes.trim(),
                            triggerAtMillis = triggerMillis,
                            repeatRule = repeatRule.name,
                            isEnabled = true,
                        )
                    )
                },
                modifier = Modifier.testTag("save_reminder_button"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(DateUtils.epochDayToUtcMillis(dateEpochDay))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateEpochDay = DateUtils.utcMillisToEpochDay(it) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }

    if (showTimePicker) {
        val tp = rememberTimePickerState(timeMinutes / 60, timeMinutes % 60)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select time") },
            text = { TimePicker(tp) },
            confirmButton = {
                TextButton(onClick = {
                    timeMinutes = tp.hour * 60 + tp.minute
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
        )
    }
}
