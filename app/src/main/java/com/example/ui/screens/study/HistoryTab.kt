package com.example.ui.screens.study

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.service.StudyTimerService
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoTextStyle
import com.example.util.DateUtils

private enum class HistoryRange(val label: String) {
    DAILY("Today"),
    WEEKLY("7 Days"),
}

@Composable
fun HistoryTab(
    sessions: List<StudySessionEntity>,
    subjects: List<SubjectEntity>,
    onDeleteSession: (StudySessionEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var range by remember { mutableStateOf(HistoryRange.WEEKLY) }
    val todayKey = remember { DateUtils.todayDateKey() }
    val last7Keys = remember(todayKey) {
        (6 downTo 0).map { DateUtils.addDaysToDateKey(todayKey, -it) }
    }

    val filteredSessions = remember(sessions, range, todayKey, last7Keys) {
        if (range == HistoryRange.DAILY) {
            sessions.filter { it.dateKey == todayKey }
        } else {
            val keySet = last7Keys.toSet()
            sessions.filter { it.dateKey in keySet }
        }
    }

    val totalSeconds = filteredSessions.sumOf { it.durationSeconds }
    val subjectColorMap = remember(subjects) {
        subjects.associate { it.id to parseHexColor(it.colorHex) }
    }
    val defaultColor = MaterialTheme.colorScheme.primary

    val subjectTotals = remember(filteredSessions, subjectColorMap, defaultColor) {
        filteredSessions
            .groupBy { it.subjectNameSnapshot.ifBlank { "General" } }
            .map { (name, list) ->
                val color = list.firstNotNullOfOrNull { it.subjectId?.let(subjectColorMap::get) } ?: defaultColor
                Triple(name, list.sumOf { it.durationSeconds }, color)
            }
            .sortedByDescending { it.second }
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
                    text = "Study History",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HistoryRange.entries.forEach { option ->
                        FilterChip(
                            selected = range == option,
                            onClick = { range = option },
                            label = { Text(option.label) },
                        )
                    }
                }
            }
        }

        if (filteredSessions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.BarChart,
                    title = "No study sessions logged",
                    description = "Start a Pomodoro or Stopwatch session in the Timer tab to see daily and weekly charts per subject.",
                )
            }
        } else {
            item {
                BetterLifeCard {
                    Text(
                        text = if (range == HistoryRange.DAILY) "Total today" else "Last 7 days",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = StudyTimerService.formatDurationShort(totalSeconds),
                        style = MonoTextStyle.copy(
                            fontSize = MaterialTheme.typography.headlineLarge.fontSize,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )
                    if (range == HistoryRange.WEEKLY) {
                        Spacer(modifier = Modifier.height(14.dp))
                        WeeklyStackedBarChart(
                            dayKeys = last7Keys,
                            sessions = filteredSessions,
                            subjectColorMap = subjectColorMap,
                            fallbackColor = defaultColor,
                        )
                    }
                }
            }

            item { SectionHeader(title = "By subject") }
            items(subjectTotals, key = { it.first }) { (name, seconds, color) ->
                val fraction = if (totalSeconds > 0) seconds.toFloat() / totalSeconds else 0f
                BetterLifeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${StudyTimerService.formatDurationShort(seconds)} (${(fraction * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = color,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
            }

            item { SectionHeader(title = "Recent sessions", trailingText = "${filteredSessions.size}") }
            items(filteredSessions, key = { it.id }) { session ->
                val color = session.subjectId?.let(subjectColorMap::get) ?: defaultColor
                BetterLifeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.subjectNameSnapshot.ifBlank { "General" },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${session.mode.lowercase().replaceFirstChar { it.uppercase() }} · ${DateUtils.formatShortDate(session.endedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = StudyTimerService.formatDurationShort(session.durationSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        IconButton(onClick = { onDeleteSession(session) }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Delete session",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun WeeklyStackedBarChart(
    dayKeys: List<String>,
    sessions: List<StudySessionEntity>,
    subjectColorMap: Map<Long, Color>,
    fallbackColor: Color,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val groupedByDay = remember(dayKeys, sessions) {
        dayKeys.map { key ->
            sessions.filter { it.dateKey == key }
                .groupBy { it.subjectId }
                .map { (subId, list) -> subId to list.sumOf { it.durationSeconds } }
        }
    }
    val maxDaySeconds = remember(groupedByDay) {
        groupedByDay.maxOfOrNull { day -> day.sumOf { it.second } }?.coerceAtLeast(1) ?: 1
    }
    val dayLabels = remember(dayKeys) {
        dayKeys.map { key -> key.takeLast(2) }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            val count = dayKeys.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.56f).coerceAtMost(32.dp.toPx())
            val maxBarHeight = size.height - 8.dp.toPx()

            groupedByDay.forEachIndexed { index, segments ->
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 4.dp.toPx()),
                    size = Size(barWidth, maxBarHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )

                var currentBottom = size.height - 4.dp.toPx()
                segments.forEach { (subjectId, secs) ->
                    val segHeight = (secs.toFloat() / maxDaySeconds.toFloat()) * maxBarHeight
                    val color = subjectId?.let(subjectColorMap::get) ?: fallbackColor
                    if (segHeight > 0f) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, currentBottom - segHeight),
                            size = Size(barWidth, segHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                        currentBottom -= segHeight
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            dayLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
