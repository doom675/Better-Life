package com.example.ui.screens.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.TimetableEntryEntity
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.screens.study.SubjectColorPalette
import com.example.ui.screens.study.parseHexColor
import com.example.util.DateUtils

@Composable
fun TimetableTab(
    entries: List<TimetableEntryEntity>,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onSaveEntry: (TimetableEntryEntity) -> Unit,
    onDeleteEntry: (TimetableEntryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<TimetableEntryEntity?>(null) }
    var deletingEntry by remember { mutableStateOf<TimetableEntryEntity?>(null) }

    val dayEntries = remember(entries, selectedDay) {
        entries.filter { it.dayOfWeek == selectedDay }.sortedBy { it.startMinutes }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Day picker strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items((1..7).toList()) { day ->
                    val count = entries.count { it.dayOfWeek == day }
                    FilterChip(
                        selected = selectedDay == day,
                        onClick = { onSelectDay(day) },
                        label = {
                            Text(if (count > 0) "${DateUtils.dayOfWeekShortName(day)} ($count)" else DateUtils.dayOfWeekShortName(day))
                        },
                        modifier = Modifier.testTag("timetable_day_$day"),
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = DateUtils.dayOfWeekFullName(selectedDay),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Button(
                    onClick = {
                        editingEntry = null
                        showDialog = true
                    },
                    modifier = Modifier.testTag("add_class_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Class")
                }
            }
        }

        if (dayEntries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "No classes on ${DateUtils.dayOfWeekFullName(selectedDay)}",
                    description = "Add lectures and labs with room, teacher, and start/end times to build your weekly college timetable.",
                )
            }
        } else {
            items(dayEntries, key = { it.id }) { entry ->
                val accent = parseHexColor(entry.colorHex, MaterialTheme.colorScheme.primary)
                BetterLifeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(54.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${DateUtils.formatMinutesOfDay(entry.startMinutes)} – ${DateUtils.formatMinutesOfDay(entry.endMinutes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                            )
                            Text(
                                text = entry.subject,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (entry.room.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Room, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(entry.room, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (entry.teacher.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(entry.teacher, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        IconButton(onClick = {
                            editingEntry = entry
                            showDialog = true
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit class", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { deletingEntry = entry }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete class", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDialog) {
        TimetableFormDialog(
            initial = editingEntry,
            defaultDay = selectedDay,
            onDismiss = { showDialog = false },
            onConfirm = { entry ->
                onSaveEntry(entry)
                showDialog = false
            },
        )
    }

    deletingEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { deletingEntry = null },
            title = { Text("Delete class?") },
            text = { Text("Remove \"${entry.subject}\" from ${DateUtils.dayOfWeekFullName(entry.dayOfWeek)}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteEntry(entry)
                        deletingEntry = null
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingEntry = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimetableFormDialog(
    initial: TimetableEntryEntity?,
    defaultDay: Int,
    onDismiss: () -> Unit,
    onConfirm: (TimetableEntryEntity) -> Unit,
) {
    var day by remember { mutableIntStateOf(initial?.dayOfWeek ?: defaultDay) }
    var subject by remember { mutableStateOf(initial?.subject ?: "") }
    var room by remember { mutableStateOf(initial?.room ?: "") }
    var teacher by remember { mutableStateOf(initial?.teacher ?: "") }
    var startMinutes by remember { mutableIntStateOf(initial?.startMinutes ?: (9 * 60)) }
    var endMinutes by remember { mutableIntStateOf(initial?.endMinutes ?: (10 * 60)) }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: SubjectColorPalette.first()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Class" else "Edit Class") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = {
                        subject = it
                        errorMsg = null
                    },
                    label = { Text("Subject *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("class_subject_input"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((1..7).toList()) { d ->
                        FilterChip(
                            selected = day == d,
                            onClick = { day = d },
                            label = { Text(DateUtils.dayOfWeekShortName(d)) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickingStart = true }, modifier = Modifier.weight(1f)) {
                        Text("Start: ${DateUtils.formatMinutesOfDay(startMinutes)}", maxLines = 1)
                    }
                    OutlinedButton(onClick = { pickingEnd = true }, modifier = Modifier.weight(1f)) {
                        Text("End: ${DateUtils.formatMinutesOfDay(endMinutes)}", maxLines = 1)
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it },
                        label = { Text("Room") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = teacher,
                        onValueChange = { teacher = it },
                        label = { Text("Teacher") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SubjectColorPalette) { hex ->
                        val c = parseHexColor(hex)
                        val selected = hex.equals(colorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = subject.trim()
                    if (trimmed.isEmpty()) {
                        errorMsg = "Please enter a subject name"
                        return@Button
                    }
                    if (endMinutes <= startMinutes) {
                        errorMsg = "End time must be after start time"
                        return@Button
                    }
                    onConfirm(
                        (initial ?: TimetableEntryEntity(
                            dayOfWeek = day,
                            subject = trimmed,
                            startMinutes = startMinutes,
                            endMinutes = endMinutes,
                        )).copy(
                            dayOfWeek = day,
                            subject = trimmed,
                            room = room.trim(),
                            teacher = teacher.trim(),
                            startMinutes = startMinutes,
                            endMinutes = endMinutes,
                            colorHex = colorHex,
                        )
                    )
                },
                modifier = Modifier.testTag("save_class_button"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )

    if (pickingStart) {
        val tp = rememberTimePickerState(startMinutes / 60, startMinutes % 60)
        AlertDialog(
            onDismissRequest = { pickingStart = false },
            title = { Text("Start time") },
            text = { TimePicker(tp) },
            confirmButton = {
                TextButton(onClick = {
                    startMinutes = tp.hour * 60 + tp.minute
                    if (endMinutes <= startMinutes) endMinutes = (startMinutes + 60).coerceAtMost(1439)
                    errorMsg = null
                    pickingStart = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingStart = false }) { Text("Cancel") } },
        )
    }

    if (pickingEnd) {
        val tp = rememberTimePickerState(endMinutes / 60, endMinutes % 60)
        AlertDialog(
            onDismissRequest = { pickingEnd = false },
            title = { Text("End time") },
            text = { TimePicker(tp) },
            confirmButton = {
                TextButton(onClick = {
                    endMinutes = tp.hour * 60 + tp.minute
                    errorMsg = null
                    pickingEnd = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingEnd = false }) { Text("Cancel") } },
        )
    }
}
