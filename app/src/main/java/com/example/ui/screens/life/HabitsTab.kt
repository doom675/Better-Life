package com.example.ui.screens.life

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.repository.LifeRepository
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.screens.study.SubjectColorPalette
import com.example.ui.screens.study.parseHexColor
import com.example.ui.theme.LocalBetterLifeColors
import com.example.util.DateUtils

@Composable
fun HabitsTab(
    habits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onToggleToday: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var deletingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val todayKey = remember { DateUtils.todayDateKey() }
    val todayDoneIds = remember(habitLogs, todayKey) {
        habitLogs.filter { it.dateKey == todayKey }.map { it.habitId }.toSet()
    }
    val extraColors = LocalBetterLifeColors.current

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
                Text("Daily Habits", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = {
                        editingHabit = null
                        showDialog = true
                    },
                    modifier = Modifier.testTag("add_habit_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        if (habits.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Loop,
                    title = "No habits yet",
                    description = "Build daily consistency with one-tap check-ins and automatic streak tracking.",
                )
            }
        } else {
            items(habits, key = { it.id }) { habit ->
                val isDone = habit.id in todayDoneIds
                val (currentStreak, bestStreak) = remember(habit.id, habitLogs) {
                    LifeRepository.computeHabitStreak(habit.id, habitLogs)
                }
                val color = parseHexColor(habit.colorHex, MaterialTheme.colorScheme.primary)
                BetterLifeCard(onClick = { onToggleToday(habit.id, isDone) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (isDone) "Done today" else "Mark done",
                            tint = if (isDone) color else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(habit.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = extraColors.orangeAccent, modifier = Modifier.size(14.dp))
                                StatusPill(
                                    text = "$currentStreak day streak",
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = extraColors.orangeAccent,
                                )
                                Text("Best: $bestStreak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = {
                            editingHabit = habit
                            showDialog = true
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit habit", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { deletingHabit = habit }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete habit", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDialog) {
        HabitFormDialog(
            initial = editingHabit,
            onDismiss = { showDialog = false },
            onConfirm = { habit ->
                onSaveHabit(habit)
                showDialog = false
            },
        )
    }

    deletingHabit?.let { habit ->
        AlertDialog(
            onDismissRequest = { deletingHabit = null },
            title = { Text("Delete habit?") },
            text = { Text("Remove \"${habit.name}\" and its streak history?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteHabit(habit)
                    deletingHabit = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deletingHabit = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun HabitFormDialog(
    initial: HabitEntity?,
    onDismiss: () -> Unit,
    onConfirm: (HabitEntity) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: SubjectColorPalette.first()) }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Habit" else "Edit Habit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = false
                    },
                    label = { Text("Habit name *") },
                    isError = error,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("habit_name_input"),
                )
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
            Button(onClick = {
                val trimmed = name.trim()
                if (trimmed.isEmpty()) {
                    error = true
                    return@Button
                }
                onConfirm((initial ?: HabitEntity(name = trimmed)).copy(name = trimmed, colorHex = colorHex))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
