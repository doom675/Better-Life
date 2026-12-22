package com.example.ui.screens.life

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.WaterLogEntity
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalBetterLifeColors
import com.example.ui.theme.MonoTextStyle
import com.example.util.DateUtils

@Composable
fun WaterTab(
    todayTotalMl: Int,
    targetMl: Int,
    logs: List<WaterLogEntity>,
    onAddWater: (Int) -> Unit,
    onDeleteLog: (WaterLogEntity) -> Unit,
    onSetTarget: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extraColors = LocalBetterLifeColors.current
    val progress by animateFloatAsState(
        targetValue = (todayTotalMl.toFloat() / targetMl.coerceAtLeast(1)).coerceIn(0f, 1f),
        label = "water_progress",
    )
    var showTargetDialog by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    val todayKey = remember { DateUtils.todayDateKey() }
    val todayLogs = remember(logs, todayKey) { logs.filter { it.dateKey == todayKey } }
    val dailyTotals = remember(logs) {
        logs.groupBy { it.dateKey }
            .mapValues { it.value.sumOf { log -> log.amountMl } }
            .entries
            .sortedByDescending { it.key }
            .take(7)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BetterLifeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = extraColors.waterAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Daily hydration", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = { showTargetDialog = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Edit water target")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$todayTotalMl / $targetMl ml",
                    style = MonoTextStyle.copy(
                        fontSize = MaterialTheme.typography.headlineLarge.fontSize,
                        fontWeight = FontWeight.Bold,
                        color = extraColors.waterAccent,
                    ),
                )
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
                    color = extraColors.waterAccent,
                    trackColor = extraColors.waterAccent.copy(alpha = 0.16f),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(onClick = { onAddWater(150) }, modifier = Modifier.weight(1f).testTag("water_add_150")) {
                        Text("+150")
                    }
                    Button(onClick = { onAddWater(250) }, modifier = Modifier.weight(1f).testTag("water_add_250")) {
                        Text("+250")
                    }
                    FilledTonalButton(onClick = { onAddWater(500) }, modifier = Modifier.weight(1f).testTag("water_add_500")) {
                        Text("+500")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { showCustomDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add custom ml")
                }
            }
        }

        item { SectionHeader(title = "Today's logs", trailingText = "${todayLogs.size}") }
        if (todayLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.WaterDrop,
                    title = "No water logged today",
                    description = "Tap +150, +250, or +500 ml above whenever you drink a glass.",
                    accentColor = extraColors.waterAccent,
                    accentContainerColor = extraColors.waterAccent.copy(alpha = 0.14f),
                )
            }
        } else {
            items(todayLogs, key = { it.id }) { log ->
                BetterLifeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = extraColors.waterAccent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${log.amountMl} ml", style = MaterialTheme.typography.titleSmall)
                            Text(DateUtils.formatShortDate(log.timestamp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteLog(log) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete log", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        if (dailyTotals.isNotEmpty()) {
            item { SectionHeader(title = "Recent days") }
            items(dailyTotals, key = { it.key }) { (dateKey, total) ->
                val frac = (total.toFloat() / targetMl.coerceAtLeast(1)).coerceIn(0f, 1f)
                BetterLifeCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(dateKey, style = MaterialTheme.typography.labelMedium)
                        Text("$total / $targetMl ml", style = MaterialTheme.typography.labelMedium, color = extraColors.waterAccent)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = extraColors.waterAccent,
                        trackColor = extraColors.waterAccent.copy(alpha = 0.16f),
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showTargetDialog) {
        var input by remember { mutableStateOf(targetMl.toString()) }
        AlertDialog(
            onDismissRequest = { showTargetDialog = false },
            title = { Text("Daily water target") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter(Char::isDigit) },
                    label = { Text("Target (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    input.toIntOrNull()?.let { onSetTarget(it.coerceIn(500, 10000)) }
                    showTargetDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTargetDialog = false }) { Text("Cancel") } },
        )
    }

    if (showCustomDialog) {
        var input by remember { mutableStateOf("350") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Add water") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter(Char::isDigit) },
                    label = { Text("Amount (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    input.toIntOrNull()?.takeIf { it > 0 }?.let(onAddWater)
                    showCustomDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") } },
        )
    }
}
