package com.example.ui.screens.fitness

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.data.local.entity.WorkoutSetLogEntity
import com.example.data.repository.ExercisePR
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBetterLifeColors
import com.example.ui.theme.MonoTextStyle
import com.example.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ProgressTab(
    sessions: List<WorkoutSessionEntity>,
    setLogs: List<WorkoutSetLogEntity>,
    streaks: Pair<Int, Int>,
    personalRecords: List<ExercisePR>,
    onDeleteSession: (WorkoutSessionEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extraColors = LocalBetterLifeColors.current
    var monthOffset by remember { mutableIntStateOf(0) }
    val workoutDates = remember(sessions) { sessions.map { it.dateKey }.toSet() }
    val exerciseNamesWithLogs = remember(setLogs) {
        setLogs.filter { it.completed }.map { it.exerciseName }.distinct().sorted()
    }
    var selectedChartExercise by remember(exerciseNamesWithLogs) {
        mutableStateOf(exerciseNamesWithLogs.firstOrNull())
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Streak cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BetterLifeCard(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = extraColors.orangeAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Current streak", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${streaks.first} days",
                        style = MonoTextStyle.copy(
                            fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
                BetterLifeCard(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Best streak", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${streaks.second} days",
                        style = MonoTextStyle.copy(
                            fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
        }

        // Calendar
        item {
            WorkoutMonthCalendar(
                monthOffset = monthOffset,
                workoutDates = workoutDates,
                onPrevMonth = { monthOffset-- },
                onNextMonth = { monthOffset++ },
            )
        }

        if (sessions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ShowChart,
                    title = "No workouts logged yet",
                    description = "Start a workout plan to track streaks, personal records, progress charts, and history.",
                    accentColor = extraColors.orangeAccent,
                    accentContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                )
            }
        } else {
            // Progress Chart
            if (exerciseNamesWithLogs.isNotEmpty()) {
                item { SectionHeader(title = "Progress chart") }
                item {
                    BetterLifeCard {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(exerciseNamesWithLogs) { name ->
                                FilterChip(
                                    selected = selectedChartExercise == name,
                                    onClick = { selectedChartExercise = name },
                                    label = { Text(name) },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val chosen = selectedChartExercise
                        if (chosen != null) {
                            val points = remember(setLogs, chosen) {
                                setLogs
                                    .filter { it.completed && it.exerciseName == chosen }
                                    .groupBy { it.sessionId }
                                    .values
                                    .mapNotNull { group ->
                                        val best = group.maxByOrNull { (it.weightKg ?: 0.0) * 100 + it.repsOrSeconds }
                                            ?: return@mapNotNull null
                                        best.completedAt to ((best.weightKg?.takeIf { it > 0 } ?: best.repsOrSeconds.toDouble()))
                                    }
                                    .sortedBy { it.first }
                            }
                            ExerciseTrendChart(
                                points = points,
                                lineColor = extraColors.orangeAccent,
                            )
                        }
                    }
                }
            }

            // Personal Records
            if (personalRecords.isNotEmpty()) {
                item { SectionHeader(title = "Personal records") }
                items(personalRecords, key = { "${it.exerciseId}_${it.exerciseName}" }) { pr ->
                    val scoreLabel = if (pr.bestWeightKg != null && pr.bestWeightKg > 0) {
                        "${FitnessViewModel.formatWeight(pr.bestWeightKg)} kg × ${pr.bestRepsOrSeconds}"
                    } else {
                        "${pr.bestRepsOrSeconds} reps/s"
                    }
                    BetterLifeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = extraColors.orangeAccent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pr.exerciseName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(DateUtils.formatShortDate(pr.bestDateMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = scoreLabel,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = extraColors.orangeAccent,
                            )
                        }
                    }
                }
            }

            // History
            item { SectionHeader(title = "Workout history", trailingText = "${sessions.size}") }
            items(sessions, key = { it.id }) { session ->
                val countSets = setLogs.count { it.sessionId == session.id && it.completed }
                val mins = ((session.endedAt - session.startedAt) / 60_000L).coerceAtLeast(1L)
                BetterLifeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.planName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = "${DateUtils.formatShortDate(session.endedAt)} · $countSets sets · ${mins}m",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (session.notes.isNotBlank()) {
                                Text(
                                    text = session.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteSession(session) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete session", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun WorkoutMonthCalendar(
    monthOffset: Int,
    workoutDates: Set<String>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    val calendar = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(monthOffset) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.time)
    }
    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Mon=0..Sun=6
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH) + 1
    val todayKey = remember { DateUtils.todayDateKey() }

    BetterLifeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onPrevMonth) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
            }
            Text(monthTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            IconButton(onClick = onNextMonth) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        val totalCells = firstDayOffset + daysInMonth
        val rows = (totalCells + 6) / 7
        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val cellIdx = row * 7 + col
                    val dayNum = cellIdx - firstDayOffset + 1
                    if (dayNum in 1..daysInMonth) {
                        val key = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayNum)
                        val didWorkout = key in workoutDates
                        val isToday = key == todayKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        didWorkout -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.primaryContainer
                                        else -> Color.Transparent
                                    }
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$dayNum",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    didWorkout -> MaterialTheme.colorScheme.onPrimary
                                    isToday -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseTrendChart(
    points: List<Pair<Long, Double>>,
    lineColor: Color,
) {
    if (points.isEmpty()) {
        Text("No data points yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val minVal = points.minOf { it.second }
    val maxVal = points.maxOf { it.second }
    val range = (maxVal - minVal).coerceAtLeast(1.0)
    val gridColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
        ) {
            drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)
            drawLine(gridColor, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1f)

            val padX = 12.dp.toPx()
            val padY = 12.dp.toPx()
            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2).coerceAtLeast(1f)

            val coords = points.mapIndexed { idx, (_, value) ->
                val x = if (points.size == 1) size.width / 2f else padX + (idx.toFloat() / (points.size - 1)) * usableW
                val y = padY + (1f - ((value - minVal) / range).toFloat()) * usableH
                Offset(x, y)
            }

            if (coords.size > 1) {
                val path = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) lineTo(coords[i].x, coords[i].y)
                }
                drawPath(path, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }
            coords.forEach { pt ->
                drawCircle(color = lineColor, radius = 5.dp.toPx(), center = pt)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Min: ${FitnessViewModel.formatWeight(minVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Best: ${FitnessViewModel.formatWeight(maxVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = lineColor,
            )
        }
    }
}
