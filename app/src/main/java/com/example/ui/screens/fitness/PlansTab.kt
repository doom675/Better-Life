package com.example.ui.screens.fitness

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ExerciseEntity
import com.example.data.local.entity.ExerciseTrackingType
import com.example.data.local.entity.WorkoutPlanEntity
import com.example.data.local.entity.WorkoutPlanExerciseEntity
import com.example.data.local.entity.WorkoutWeekdayAssignmentEntity
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBetterLifeColors
import com.example.util.DateUtils

@Composable
fun PlansTab(
    plans: List<WorkoutPlanEntity>,
    exercises: List<ExerciseEntity>,
    allPlanExercises: List<WorkoutPlanExerciseEntity>,
    weekdayAssignments: List<WorkoutWeekdayAssignmentEntity>,
    todayPlan: WorkoutPlanEntity?,
    selectedPlan: WorkoutPlanEntity?,
    onSelectPlan: (Long?) -> Unit,
    onSavePlan: (WorkoutPlanEntity) -> Unit,
    onDeletePlan: (WorkoutPlanEntity) -> Unit,
    onSavePlanExercise: (WorkoutPlanExerciseEntity) -> Unit,
    onDeletePlanExercise: (WorkoutPlanExerciseEntity) -> Unit,
    onMovePlanExercise: (Long, WorkoutPlanExerciseEntity, Boolean) -> Unit,
    onAssignWeekday: (Int, Long?) -> Unit,
    onStartWorkout: (WorkoutPlanEntity) -> Unit,
    onGoToExercises: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPlanDialog by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<WorkoutPlanEntity?>(null) }
    var deletingPlan by remember { mutableStateOf<WorkoutPlanEntity?>(null) }

    var weekdayToAssign by remember { mutableStateOf<Int?>(null) }
    var showPlanExerciseDialog by remember { mutableStateOf(false) }
    var editingPlanExercise by remember { mutableStateOf<WorkoutPlanExerciseEntity?>(null) }

    val extraColors = LocalBetterLifeColors.current

    if (selectedPlan != null) {
        BackHandler { onSelectPlan(null) }
        val itemsForPlan = allPlanExercises
            .filter { it.planId == selectedPlan.id }
            .sortedBy { it.sortOrder }
        val exerciseMap = exercises.associateBy { it.id }

        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onSelectPlan(null) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = selectedPlan.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        editingPlan = selectedPlan
                        showPlanDialog = true
                    }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit plan")
                    }
                    IconButton(onClick = { deletingPlan = selectedPlan }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete plan", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            item {
                BetterLifeCard {
                    if (selectedPlan.description.isNotBlank()) {
                        Text(
                            text = selectedPlan.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onStartWorkout(selectedPlan) },
                            enabled = itemsForPlan.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("start_selected_workout"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Workout")
                        }
                        Button(
                            onClick = {
                                editingPlanExercise = null
                                showPlanExerciseDialog = true
                            },
                            enabled = exercises.isNotEmpty(),
                            modifier = Modifier.testTag("add_exercise_to_plan"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Exercise")
                        }
                    }
                    if (exercises.isEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = onGoToExercises) {
                            Text("Add exercises in the Exercises tab first →")
                        }
                    }
                }
            }

            if (itemsForPlan.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.FitnessCenter,
                        title = "No exercises in ${selectedPlan.name}",
                        description = "Add exercises with target sets, reps or seconds, and rest timer.",
                        accentColor = extraColors.orangeAccent,
                        accentContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    )
                }
            } else {
                itemsIndexed(itemsForPlan, key = { _, item -> item.id }) { index, item ->
                    val exercise = exerciseMap[item.exerciseId]
                    val isTime = exercise?.trackingType == ExerciseTrackingType.TIME.name
                    BetterLifeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${index + 1}. ${exercise?.name ?: "Exercise"}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${item.targetSets} sets × ${item.targetRepsOrSeconds}${if (isTime) "s" else " reps"} · Rest ${item.restSeconds}s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { onMovePlanExercise(selectedPlan.id, item, true) },
                                enabled = index > 0,
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onMovePlanExercise(selectedPlan.id, item, false) },
                                enabled = index < itemsForPlan.lastIndex,
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                editingPlanExercise = item
                                showPlanExerciseDialog = true
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit targets", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeletePlanExercise(item) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    } else {
        val assignmentMap = weekdayAssignments.associateBy { it.dayOfWeek }
        val todayDay = remember { DateUtils.todayDayOfWeek() }

        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Today's workout card
            if (todayPlan != null) {
                val count = allPlanExercises.count { it.planId == todayPlan.id }
                item {
                    BetterLifeCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TODAY'S WORKOUT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extraColors.orangeAccent,
                                )
                                Text(
                                    text = todayPlan.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "$count exercises scheduled",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Button(
                                onClick = { onStartWorkout(todayPlan) },
                                enabled = count > 0,
                                modifier = Modifier.testTag("start_today_workout"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Start")
                            }
                        }
                    }
                }
            }

            // Weekly Schedule Strip
            item {
                SectionHeader(title = "Weekly schedule", trailingText = "Tap day to assign")
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((1..7).toList()) { day ->
                        val assignedPlanId = assignmentMap[day]?.planId
                        val assignedPlan = plans.firstOrNull { it.id == assignedPlanId }
                        val isToday = day == todayDay
                        Surface(
                            modifier = Modifier
                                .width(84.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { weekdayToAssign = day },
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isToday -> MaterialTheme.colorScheme.primaryContainer
                                assignedPlan != null -> MaterialTheme.colorScheme.surface
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            },
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = DateUtils.dayOfWeekShortName(day),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = assignedPlan?.name ?: "Rest",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (assignedPlan != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Plans list
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Workout Plans",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Button(
                        onClick = {
                            editingPlan = null
                            showPlanDialog = true
                        },
                        modifier = Modifier.testTag("add_plan_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Plan")
                    }
                }
            }

            if (plans.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.EventRepeat,
                        title = "No workout plans yet",
                        description = "Create Workout A, B, C (or Push/Pull/Legs), add exercises from your library, and assign them to weekdays.",
                        accentColor = extraColors.orangeAccent,
                        accentContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    )
                }
            } else {
                items(plans, key = { it.id }) { plan ->
                    val count = allPlanExercises.count { it.planId == plan.id }
                    val days = weekdayAssignments
                        .filter { it.planId == plan.id }
                        .map { DateUtils.dayOfWeekShortName(it.dayOfWeek) }
                    BetterLifeCard(onClick = { onSelectPlan(plan.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = plan.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (days.isNotEmpty()) "$count exercises · ${days.joinToString(", ")}" else "$count exercises · Unassigned",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusPill(
                                text = "Edit",
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showPlanDialog) {
        PlanFormDialog(
            initial = editingPlan,
            onDismiss = { showPlanDialog = false },
            onConfirm = { plan ->
                onSavePlan(plan)
                showPlanDialog = false
            },
        )
    }

    deletingPlan?.let { plan ->
        AlertDialog(
            onDismissRequest = { deletingPlan = null },
            title = { Text("Delete plan?") },
            text = { Text("Delete \"${plan.name}\" and its weekday assignments?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePlan(plan)
                        deletingPlan = null
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingPlan = null }) { Text("Cancel") }
            },
        )
    }

    weekdayToAssign?.let { day ->
        val currentAssignedId = weekdayAssignments.firstOrNull { it.dayOfWeek == day }?.planId
        AlertDialog(
            onDismissRequest = { weekdayToAssign = null },
            title = { Text("${DateUtils.dayOfWeekFullName(day)} workout") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = currentAssignedId == null,
                        onClick = {
                            onAssignWeekday(day, null)
                            weekdayToAssign = null
                        },
                        label = { Text("Rest day") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    plans.forEach { plan ->
                        FilterChip(
                            selected = currentAssignedId == plan.id,
                            onClick = {
                                onAssignWeekday(day, plan.id)
                                weekdayToAssign = null
                            },
                            label = { Text(plan.name) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { weekdayToAssign = null }) { Text("Close") }
            },
        )
    }

    if (showPlanExerciseDialog && selectedPlan != null) {
        PlanExerciseDialog(
            planId = selectedPlan.id,
            exercises = exercises,
            initial = editingPlanExercise,
            nextSortOrder = allPlanExercises.count { it.planId == selectedPlan.id },
            onDismiss = { showPlanExerciseDialog = false },
            onConfirm = { item ->
                onSavePlanExercise(item)
                showPlanExerciseDialog = false
            },
        )
    }
}

@Composable
private fun PlanFormDialog(
    initial: WorkoutPlanEntity?,
    onDismiss: () -> Unit,
    onConfirm: (WorkoutPlanEntity) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Workout Plan" else "Edit Plan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = false
                    },
                    label = { Text("Plan name * (e.g. Workout A)") },
                    isError = error,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("plan_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes / focus") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        error = true
                        return@Button
                    }
                    onConfirm((initial ?: WorkoutPlanEntity(name = trimmed)).copy(name = trimmed, description = description.trim()))
                },
                modifier = Modifier.testTag("save_plan_button"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun PlanExerciseDialog(
    planId: Long,
    exercises: List<ExerciseEntity>,
    initial: WorkoutPlanExerciseEntity?,
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onConfirm: (WorkoutPlanExerciseEntity) -> Unit,
) {
    var selectedExerciseId by remember { mutableStateOf(initial?.exerciseId ?: exercises.firstOrNull()?.id ?: 0L) }
    var sets by remember { mutableStateOf((initial?.targetSets ?: 3).toString()) }
    var reps by remember { mutableStateOf((initial?.targetRepsOrSeconds ?: 10).toString()) }
    var rest by remember { mutableStateOf((initial?.restSeconds ?: 60).toString()) }

    val selectedExercise = exercises.firstOrNull { it.id == selectedExerciseId }
    val isTime = selectedExercise?.trackingType == ExerciseTrackingType.TIME.name

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Exercise to Plan" else "Edit Exercise Targets") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Exercise", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(exercises, key = { it.id }) { ex ->
                        FilterChip(
                            selected = selectedExerciseId == ex.id,
                            onClick = { selectedExerciseId = ex.id },
                            label = { Text(ex.name) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sets,
                        onValueChange = { sets = it.filter(Char::isDigit) },
                        label = { Text("Sets") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { reps = it.filter(Char::isDigit) },
                        label = { Text(if (isTime) "Sec" else "Reps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = rest,
                        onValueChange = { rest = it.filter(Char::isDigit) },
                        label = { Text("Rest (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedExerciseId == 0L) return@Button
                    onConfirm(
                        (initial ?: WorkoutPlanExerciseEntity(
                            planId = planId,
                            exerciseId = selectedExerciseId,
                            sortOrder = nextSortOrder,
                        )).copy(
                            exerciseId = selectedExerciseId,
                            targetSets = sets.toIntOrNull()?.coerceIn(1, 20) ?: 3,
                            targetRepsOrSeconds = reps.toIntOrNull()?.coerceIn(1, 600) ?: 10,
                            restSeconds = rest.toIntOrNull()?.coerceIn(0, 600) ?: 60,
                        )
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
