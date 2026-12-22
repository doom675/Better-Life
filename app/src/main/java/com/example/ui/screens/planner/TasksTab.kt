package com.example.ui.screens.planner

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
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.RepeatRule
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskPriority
import com.example.data.repository.PlannerRepository
import com.example.data.repository.SubtaskItem
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBetterLifeColors
import com.example.util.DateUtils

private enum class TaskFilter(val label: String) {
    ACTIVE("Active"),
    ALL("All"),
    DONE("Done"),
}

@Composable
fun TasksTab(
    tasks: List<TaskEntity>,
    onSaveTask: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleSubtask: (TaskEntity, Int) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf(TaskFilter.ACTIVE) }
    var showDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var deletingTask by remember { mutableStateOf<TaskEntity?>(null) }

    val filteredTasks = remember(tasks, filter) {
        when (filter) {
            TaskFilter.ACTIVE -> tasks.filter { !it.isCompleted }
            TaskFilter.DONE -> tasks.filter { it.isCompleted }
            TaskFilter.ALL -> tasks
        }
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskFilter.entries.forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(option.label) },
                        )
                    }
                }
                Button(
                    onClick = {
                        editingTask = null
                        showDialog = true
                    },
                    modifier = Modifier.testTag("add_task_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        if (filteredTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CheckCircleOutline,
                    title = if (filter == TaskFilter.DONE) "No completed tasks yet" else "All clear!",
                    description = "Add assignments and to-dos with due dates, priorities, categories, subtasks, and repeat rules.",
                )
            }
        } else {
            items(filteredTasks, key = { it.id }) { task ->
                val priority = runCatching { TaskPriority.valueOf(task.priority) }.getOrDefault(TaskPriority.MEDIUM)
                val repeat = runCatching { RepeatRule.valueOf(task.repeatRule) }.getOrDefault(RepeatRule.NONE)
                val subtasks = remember(task.subtasksJson) { PlannerRepository.decodeSubtasks(task.subtasksJson) }

                val (pBg, pFg) = when (priority) {
                    TaskPriority.HIGH -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                    TaskPriority.MEDIUM -> MaterialTheme.colorScheme.tertiaryContainer to extraColors.orangeAccent
                    TaskPriority.LOW -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                }

                BetterLifeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = task.isCompleted,
                            onCheckedChange = { onToggleTask(task) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item { StatusPill(priority.name.lowercase().replaceFirstChar { it.uppercase() }, pBg, pFg) }
                                item {
                                    StatusPill(
                                        task.category,
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                task.dueDateEpochDay?.let { due ->
                                    item {
                                        StatusPill(
                                            DateUtils.formatEpochDay(due),
                                            MaterialTheme.colorScheme.secondaryContainer,
                                            MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                                if (repeat != RepeatRule.NONE) {
                                    item {
                                        StatusPill(
                                            repeat.name.lowercase().replaceFirstChar { it.uppercase() },
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(onClick = {
                            editingTask = task
                            showDialog = true
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { deletingTask = task }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }

                    if (subtasks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        subtasks.forEachIndexed { idx, sub ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Spacer(modifier = Modifier.width(24.dp))
                                Checkbox(
                                    checked = sub.done,
                                    onCheckedChange = { onToggleSubtask(task, idx) },
                                )
                                Text(
                                    text = sub.title,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDecoration = if (sub.done) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (sub.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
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
        TaskFormDialog(
            initial = editingTask,
            onDismiss = { showDialog = false },
            onConfirm = { task ->
                onSaveTask(task)
                showDialog = false
            },
        )
    }

    deletingTask?.let { task ->
        AlertDialog(
            onDismissRequest = { deletingTask = null },
            title = { Text("Delete task?") },
            text = { Text("Remove \"${task.title}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTask(task)
                        deletingTask = null
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingTask = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFormDialog(
    initial: TaskEntity?,
    onDismiss: () -> Unit,
    onConfirm: (TaskEntity) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var priority by remember {
        mutableStateOf(
            initial?.priority?.let { runCatching { TaskPriority.valueOf(it) }.getOrNull() }
                ?: TaskPriority.MEDIUM
        )
    }
    var category by remember { mutableStateOf(initial?.category ?: "College") }
    var repeatRule by remember {
        mutableStateOf(
            initial?.repeatRule?.let { runCatching { RepeatRule.valueOf(it) }.getOrNull() }
                ?: RepeatRule.NONE
        )
    }
    var dueDateEpochDay by remember { mutableStateOf(initial?.dueDateEpochDay) }
    var subtaskInput by remember { mutableStateOf("") }
    val subtasks = remember {
        mutableStateListOf<SubtaskItem>().apply {
            addAll(initial?.let { PlannerRepository.decodeSubtasks(it.subtasksJson) } ?: emptyList())
        }
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Task" else "Edit Task") },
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
                    label = { Text("Task title *") },
                    isError = titleError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
                )

                Text("Priority", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PlannerRepository.TASK_CATEGORIES) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                        Text(dueDateEpochDay?.let(DateUtils::formatEpochDay) ?: "Set due date", maxLines = 1)
                    }
                    if (dueDateEpochDay != null) {
                        TextButton(onClick = { dueDateEpochDay = null }) { Text("Clear") }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Repeat", style = MaterialTheme.typography.labelMedium)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RepeatRule.entries) { rule ->
                        FilterChip(
                            selected = repeatRule == rule,
                            onClick = { repeatRule = rule },
                            label = { Text(rule.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }

                Text("Subtasks", style = MaterialTheme.typography.labelMedium)
                subtasks.forEachIndexed { idx, sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("• ${sub.title}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { subtasks.removeAt(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove subtask", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = subtaskInput,
                        onValueChange = { subtaskInput = it },
                        placeholder = { Text("Add subtask") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            val trimmed = subtaskInput.trim()
                            if (trimmed.isNotEmpty()) {
                                subtasks.add(SubtaskItem(trimmed, false))
                                subtaskInput = ""
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add subtask")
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
                    onConfirm(
                        (initial ?: TaskEntity(title = trimmed)).copy(
                            title = trimmed,
                            priority = priority.name,
                            category = category,
                            dueDateEpochDay = dueDateEpochDay,
                            repeatRule = repeatRule.name,
                            subtasksJson = PlannerRepository.encodeSubtasks(subtasks),
                        )
                    )
                },
                modifier = Modifier.testTag("save_task_button"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(dueDateEpochDay ?: DateUtils.todayEpochDay())
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueDateEpochDay = DateUtils.utcMillisToEpochDay(it) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}
