package com.example.ui.screens.fitness

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ExerciseTrackingType
import com.example.ui.components.BetterLifeCard
import com.example.ui.theme.LocalBetterLifeColors
import com.example.ui.theme.MonoTextStyle

@Composable
fun WorkoutModeView(
    workout: ActiveWorkoutState,
    onToggleSet: (Long, Int) -> Unit,
    onUpdateReps: (Long, Int, String) -> Unit,
    onUpdateWeight: (Long, Int, String) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onAddRest: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmDiscard by remember { mutableStateOf(false) }
    val extraColors = LocalBetterLifeColors.current
    val totalSets = workout.blocks.sumOf { it.sets.size }
    val completedSets = workout.blocks.sumOf { block -> block.sets.count { it.completed } }

    BackHandler { confirmDiscard = true }

    Column(modifier = modifier.fillMaxSize()) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { confirmDiscard = true }) {
                Icon(Icons.Rounded.Close, contentDescription = "Discard workout")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workout.planName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "$completedSets / $totalSets sets done",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onFinish,
                modifier = Modifier.testTag("finish_workout_button"),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Finish")
            }
        }

        // Rest timer bar
        if (workout.isResting) {
            val progress = if (workout.restTotalSeconds > 0) {
                workout.restRemainingSeconds.toFloat() / workout.restTotalSeconds.toFloat()
            } else 0f
            BetterLifeCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Rest: ${workout.restRemainingSeconds}s",
                        style = MonoTextStyle.copy(
                            fontSize = MaterialTheme.typography.titleMedium.fontSize,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onAddRest(15) }) { Text("+15s") }
                    TextButton(onClick = onSkipRest) { Text("Skip") }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(workout.blocks, key = { it.exerciseId }) { block ->
                val isTime = block.trackingType == ExerciseTrackingType.TIME
                BetterLifeCard {
                    Text(
                        text = block.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Rest ${block.restSeconds}s between sets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Set", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(32.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Last", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(68.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (isTime) "Sec" else "Reps", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("kg (opt)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(48.dp))
                    }
                    Spacer(modifier = Modifier.height(4.dp))

                    block.sets.forEach { set ->
                        val lastLabel = if (set.lastRepsOrSeconds != null) {
                            val wt = set.lastWeightKg?.let { "@${FitnessViewModel.formatWeight(it)}" } ?: ""
                            "${set.lastRepsOrSeconds}${if (isTime) "s" else ""}$wt"
                        } else "—"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${set.setNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (set.completed) extraColors.orangeAccent else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(32.dp),
                            )
                            Text(
                                text = lastLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(68.dp),
                            )
                            OutlinedTextField(
                                value = set.repsOrSeconds,
                                onValueChange = { onUpdateReps(block.exerciseId, set.setNumber, it) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedTextField(
                                value = set.weightKg,
                                onValueChange = { onUpdateWeight(block.exerciseId, set.setNumber, it) },
                                placeholder = { Text("BW") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Checkbox(
                                checked = set.completed,
                                onCheckedChange = { onToggleSet(block.exerciseId, set.setNumber) },
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = workout.notes,
                    onValueChange = onUpdateNotes,
                    label = { Text("Session notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard workout?") },
            text = { Text("Leave without saving this session?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDiscard = false
                        onDiscard()
                    },
                ) { Text("Discard", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text("Keep going") }
            },
        )
    }
}
