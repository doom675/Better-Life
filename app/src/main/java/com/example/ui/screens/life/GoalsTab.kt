package com.example.ui.screens.life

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.GoalTerm
import com.example.data.repository.LifeRepository
import com.example.data.repository.MilestoneItem
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.util.DateUtils

@Composable
fun GoalsTab(
    goals: List<GoalEntity>,
    onSaveGoal: (GoalEntity) -> Unit,
    onToggleMilestone: (GoalEntity, Int) -> Unit,
    onDeleteGoal: (GoalEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filterTerm by remember { mutableStateOf<GoalTerm?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var deletingGoal by remember { mutableStateOf<GoalEntity?>(null) }

    val filtered = remember(goals, filterTerm) {
        if (filterTerm == null) goals else goals.filter { it.term == filterTerm!!.name }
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = filterTerm == null, onClick = { filterTerm = null }, label = { Text("All") })
                    FilterChip(selected = filterTerm == GoalTerm.SHORT, onClick = { filterTerm = GoalTerm.SHORT }, label = { Text("Short") })
                    FilterChip(selected = filterTerm == GoalTerm.LONG, onClick = { filterTerm = GoalTerm.LONG }, label = { Text("Long") })
                }
                Button(
                    onClick = {
                        editingGoal = null
                        showDialog = true
                    },
                    modifier = Modifier.testTag("add_goal_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Flag,
                    title = "No goals yet",
                    description = "Set short-term and long-term goals with deadlines and milestones to track your progress.",
                )
            }
        } else {
            items(filtered, key = { it.id }) { goal ->
                val milestones = remember(goal.milestonesJson) { LifeRepository.decodeMilestones(goal.milestonesJson) }
                val doneCount = milestones.count { it.done }
                val progress = if (milestones.isEmpty()) 0f else doneCount.toFloat() / milestones.size
                val isShort = goal.term == GoalTerm.SHORT.name

                BetterLifeCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = if (isShort) "Short-term" else "Long-term",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                )
                                goal.deadlineEpochDay?.let { d ->
                                    StatusPill(
                                        text = DateUtils.formatEpochDay(d),
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        IconButton(onClick = {
                            editingGoal = goal
                            showDialog = true
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit goal", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { deletingGoal = goal }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete goal", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }

                    if (goal.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(goal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    if (milestones.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Milestones", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${(progress * 100).toInt()}% ($doneCount/${milestones.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        milestones.forEachIndexed { idx, m ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = m.done, onCheckedChange = { onToggleMilestone(goal, idx) })
                                Text(
                                    text = m.title,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDecoration = if (m.done) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (m.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDialog) {
        GoalFormDialog(
            initial = editingGoal,
            onDismiss = { showDialog = false },
            onConfirm = { goal ->
                onSaveGoal(goal)
                showDialog = false
            },
        )
    }

    deletingGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = { deletingGoal = null },
            title = { Text("Delete goal?") },
            text = { Text("Remove \"${goal.title}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteGoal(goal)
                    deletingGoal = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deletingGoal = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalFormDialog(
    initial: GoalEntity?,
    onDismiss: () -> Unit,
    onConfirm: (GoalEntity) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var term by remember {
        mutableStateOf(
            initial?.term?.let { runCatching { GoalTerm.valueOf(it) }.getOrNull() }
                ?: GoalTerm.SHORT
        )
    }
    var deadlineEpochDay by remember { mutableStateOf(initial?.deadlineEpochDay) }
    var milestoneInput by remember { mutableStateOf("") }
    val milestones = remember {
        mutableStateListOf<MilestoneItem>().apply {
            addAll(initial?.let { LifeRepository.decodeMilestones(it.milestonesJson) } ?: emptyList())
        }
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Goal" else "Edit Goal") },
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
                    label = { Text("Goal title *") },
                    isError = titleError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("goal_title_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Why / notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = term == GoalTerm.SHORT, onClick = { term = GoalTerm.SHORT }, label = { Text("Short-term") })
                    FilterChip(selected = term == GoalTerm.LONG, onClick = { term = GoalTerm.LONG }, label = { Text("Long-term") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                        Text(deadlineEpochDay?.let(DateUtils::formatEpochDay) ?: "Set deadline", maxLines = 1)
                    }
                    if (deadlineEpochDay != null) {
                        TextButton(onClick = { deadlineEpochDay = null }) { Text("Clear") }
                    }
                }
                Text("Milestones", style = MaterialTheme.typography.labelMedium)
                milestones.forEachIndexed { idx, m ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("• ${m.title}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { milestones.removeAt(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = milestoneInput,
                        onValueChange = { milestoneInput = it },
                        placeholder = { Text("Add milestone") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        val trimmed = milestoneInput.trim()
                        if (trimmed.isNotEmpty()) {
                            milestones.add(MilestoneItem(trimmed, false))
                            milestoneInput = ""
                        }
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add milestone")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val trimmed = title.trim()
                if (trimmed.isEmpty()) {
                    titleError = true
                    return@Button
                }
                onConfirm(
                    (initial ?: GoalEntity(title = trimmed)).copy(
                        title = trimmed,
                        description = description.trim(),
                        term = term.name,
                        deadlineEpochDay = deadlineEpochDay,
                        milestonesJson = LifeRepository.encodeMilestones(milestones),
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            DateUtils.epochDayToUtcMillis(deadlineEpochDay ?: DateUtils.todayEpochDay())
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { deadlineEpochDay = DateUtils.utcMillisToEpochDay(it) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}
