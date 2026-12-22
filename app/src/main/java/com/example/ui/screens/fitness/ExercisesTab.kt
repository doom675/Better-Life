package com.example.ui.screens.fitness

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
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ExerciseEntity
import com.example.data.local.entity.ExerciseTrackingType
import com.example.data.repository.FitnessRepository
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBetterLifeColors

@Composable
fun ExercisesTab(
    exercises: List<ExerciseEntity>,
    onSaveExercise: (ExerciseEntity) -> Unit,
    onDeleteExercise: (ExerciseEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedGroup by remember { mutableStateOf("All") }
    var showDialog by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var deletingExercise by remember { mutableStateOf<ExerciseEntity?>(null) }

    val availableGroups = remember(exercises) {
        val present = exercises.map { it.muscleGroup }.distinct().sorted()
        listOf("All") + present
    }
    val filtered = remember(exercises, selectedGroup) {
        if (selectedGroup == "All") exercises
        else exercises.filter { it.muscleGroup == selectedGroup }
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
                Text(
                    text = "Exercise Library",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Button(
                    onClick = {
                        editingExercise = null
                        showDialog = true
                    },
                    modifier = Modifier.testTag("add_exercise_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        if (availableGroups.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableGroups) { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { selectedGroup = group },
                            label = { Text(group) },
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.FitnessCenter,
                    title = if (exercises.isEmpty()) "Your exercise library is empty" else "No exercises in $selectedGroup",
                    description = "Add your own home exercises (push-ups, squats, plank, pull-ups) as rep-based or time-based.",
                    accentColor = extraColors.orangeAccent,
                    accentContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                )
            }
        } else {
            items(filtered, key = { it.id }) { exercise ->
                val isTime = exercise.trackingType == ExerciseTrackingType.TIME.name
                BetterLifeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = exercise.muscleGroup,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = extraColors.orangeAccent,
                                )
                                StatusPill(
                                    text = if (isTime) "Time-based" else "Reps-based",
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (exercise.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = exercise.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = {
                            editingExercise = exercise
                            showDialog = true
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit exercise", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { deletingExercise = exercise }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Delete exercise",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDialog) {
        ExerciseFormDialog(
            initial = editingExercise,
            onDismiss = { showDialog = false },
            onConfirm = { exercise ->
                onSaveExercise(exercise)
                showDialog = false
            },
        )
    }

    deletingExercise?.let { exercise ->
        AlertDialog(
            onDismissRequest = { deletingExercise = null },
            title = { Text("Delete exercise?") },
            text = { Text("Remove \"${exercise.name}\" from your library and any workout plans using it?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteExercise(exercise)
                        deletingExercise = null
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingExercise = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ExerciseFormDialog(
    initial: ExerciseEntity?,
    onDismiss: () -> Unit,
    onConfirm: (ExerciseEntity) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var muscleGroup by remember { mutableStateOf(initial?.muscleGroup ?: FitnessRepository.MUSCLE_GROUPS.first()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var trackingType by remember {
        mutableStateOf(
            initial?.trackingType?.let { runCatching { ExerciseTrackingType.valueOf(it) }.getOrNull() }
                ?: ExerciseTrackingType.REPS
        )
    }
    var nameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Exercise" else "Edit Exercise") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text("Exercise name *") },
                    isError = nameError,
                    supportingText = if (nameError) { { Text("Enter an exercise name") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("exercise_name_input"),
                )
                Text("Muscle group", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FitnessRepository.MUSCLE_GROUPS) { group ->
                        FilterChip(
                            selected = muscleGroup == group,
                            onClick = { muscleGroup = group },
                            label = { Text(group) },
                        )
                    }
                }
                Text("Tracking type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = trackingType == ExerciseTrackingType.REPS,
                        onClick = { trackingType = ExerciseTrackingType.REPS },
                        label = { Text("Reps") },
                    )
                    FilterChip(
                        selected = trackingType == ExerciseTrackingType.TIME,
                        onClick = { trackingType = ExerciseTrackingType.TIME },
                        label = { Text("Time (sec)") },
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Form notes / cue") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        nameError = true
                        return@Button
                    }
                    onConfirm(
                        (initial ?: ExerciseEntity(name = trimmed, muscleGroup = muscleGroup)).copy(
                            name = trimmed,
                            muscleGroup = muscleGroup,
                            notes = notes.trim(),
                            trackingType = trackingType.name,
                        )
                    )
                },
                modifier = Modifier.testTag("save_exercise_button"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
