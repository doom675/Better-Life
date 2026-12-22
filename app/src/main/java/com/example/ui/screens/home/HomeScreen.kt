package com.example.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TestEntity
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.repository.HomeDashboardData
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.IconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.navigation.AppDestination
import com.example.ui.screens.planner.ReminderFormDialog
import com.example.ui.screens.planner.TaskFormDialog
import com.example.ui.theme.FreshGreenPrimary
import com.example.ui.theme.FreshGreenPrimaryDarker
import com.example.ui.theme.LocalBetterLifeColors
import com.example.ui.theme.MonoTextStyle
import com.example.util.DateUtils
import com.example.util.PrayerTimeHelper
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    preferences: UserPreferences,
    dashboard: HomeDashboardData,
    onNavigateToTab: (AppDestination) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onQuickAddWater: (Int) -> Unit,
    onQuickToggleTask: (TaskEntity) -> Unit,
    onQuickAddTask: (TaskEntity) -> Unit,
    onQuickAddReminder: (ReminderEntity) -> Unit,
    onQuickAddTest: (TestEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = preferences.themeMode == ThemeMode.DARK
    val extraColors = LocalBetterLifeColors.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val todayDateKey = remember(nowMillis / 60_000L) { DateUtils.formatDateKey(nowMillis) }
    val greeting = remember(nowMillis / 60_000L) { DateUtils.greetingForNow(nowMillis) }
    val displayDate = remember(todayDateKey) { DateUtils.formatDisplayDate(nowMillis) }
    var visible by remember { mutableStateOf(false) }

    var showQuickAddSheet by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showTestDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val nextPrayer = remember(
        preferences.prayerLatitude,
        preferences.prayerLongitude,
        preferences.prayerMethod,
        preferences.prayerMadhab,
        nowMillis / 1000L,
    ) {
        PrayerTimeHelper.findNextPrayer(preferences, nowMillis)
    }

    val waterProgress by animateFloatAsState(
        targetValue = (dashboard.todayWaterMl.toFloat() / preferences.waterTargetMl.coerceAtLeast(1)).coerceIn(0f, 1f),
        label = "home_water_progress",
    )

    val heading = if (preferences.userName.isNotBlank()) "$greeting, ${preferences.userName}" else greeting

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Greeting & date header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayDate,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("home_theme_toggle"),
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = stringResource(R.string.toggle_theme),
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.open_settings),
                        )
                    }
                }
            }

            // Next Prayer Hero Card
            item {
                AnimatedVisibility(visible = visible, enter = fadeIn() + slideInVertically { it / 6 }) {
                    val heroBrush = if (isDark) {
                        Brush.linearGradient(listOf(Color(0xFF14532D), Color(0xFF1C3B28)))
                    } else {
                        Brush.linearGradient(listOf(FreshGreenPrimary, FreshGreenPrimaryDarker))
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onNavigateToTab(AppDestination.Life) }
                            .testTag("home_next_prayer_card"),
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                    ) {
                        Row(
                            modifier = Modifier
                                .background(heroBrush)
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Mosque,
                                        contentDescription = null,
                                        tint = extraColors.limeAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (nextPrayer.isTomorrow) "NEXT PRAYER · TOMORROW" else "NEXT PRAYER",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${nextPrayer.prayer.displayName} · ${nextPrayer.formattedTime}",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                                Text(
                                    text = "${preferences.prayerCityName} · ${dashboard.prayersDoneToday}/5 prayed today",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = extraColors.limeAccent,
                            ) {
                                Text(
                                    text = PrayerTimeHelper.formatCountdown(nextPrayer.timeMillis, nowMillis),
                                    style = MonoTextStyle.copy(
                                        fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF14291F),
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Streaks Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BetterLifeCard(
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(AppDestination.Fitness) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = extraColors.orangeAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Workout", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${dashboard.workoutStreak}d streak",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    BetterLifeCard(
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(AppDestination.Life) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Loop, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Habits", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${dashboard.bestHabitStreak}d best",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    BetterLifeCard(
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(AppDestination.Study) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = extraColors.orangeAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Revisions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${dashboard.dueRevisionsCount} due",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Next Class & Today's Workout side-by-side
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BetterLifeCard(
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(AppDestination.Planner) },
                    ) {
                        IconBadge(
                            icon = Icons.Rounded.CalendarMonth,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Next class", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val cls = dashboard.nextClass
                        Text(
                            text = cls?.subject ?: "No classes left",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = if (cls != null) {
                                val room = if (cls.room.isNotBlank()) " · ${cls.room}" else ""
                                "${DateUtils.formatMinutesOfDay(cls.startMinutes)}$room"
                            } else "Enjoy your day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    BetterLifeCard(
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(AppDestination.Fitness) },
                    ) {
                        IconBadge(
                            icon = Icons.Rounded.FitnessCenter,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            iconTint = extraColors.orangeAccent,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Today's workout", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val workout = dashboard.todayWorkout
                        Text(
                            text = workout?.name ?: "Rest day",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = if (workout != null) "${dashboard.todayWorkoutExerciseCount} exercises" else "Tap to schedule",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Water progress card with inline +250 ml
            item {
                BetterLifeCard(onClick = { onNavigateToTab(AppDestination.Life) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = extraColors.waterAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Water progress", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${dashboard.todayWaterMl} / ${preferences.waterTargetMl} ml",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FilledTonalButton(
                            onClick = { onQuickAddWater(250) },
                            modifier = Modifier.testTag("home_add_water_250"),
                        ) {
                            Text("+250 ml")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { waterProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = extraColors.waterAccent,
                        trackColor = extraColors.waterAccent.copy(alpha = 0.16f),
                    )
                }
            }

            // Upcoming Test
            item {
                val test = dashboard.upcomingTest
                val todayEpoch = remember(todayDateKey) { DateUtils.millisToEpochDay(nowMillis) }
                BetterLifeCard(onClick = { onNavigateToTab(AppDestination.Study) }) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(
                            icon = Icons.Rounded.Quiz,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Upcoming test", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (test != null) {
                                Text(test.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(
                                    text = "${DateUtils.formatEpochDay(test.dateEpochDay)} · ${DateUtils.formatMinutesOfDay(test.timeMinutes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text("No upcoming tests", style = MaterialTheme.typography.titleSmall)
                                Text("Tap to schedule in Study", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (test != null) {
                            val daysLeft = test.dateEpochDay - todayEpoch
                            StatusPill(
                                text = when (daysLeft) {
                                    0L -> "Today"
                                    1L -> "Tomorrow"
                                    else -> "${daysLeft}d"
                                },
                                containerColor = if (daysLeft <= 2L) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (daysLeft <= 2L) extraColors.orangeAccent else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // Pending Tasks
            item {
                SectionHeader(
                    title = "Pending tasks",
                    trailingText = "${dashboard.pendingTasks.size} open",
                )
            }
            if (dashboard.pendingTasks.isEmpty()) {
                item {
                    BetterLifeCard(onClick = { onNavigateToTab(AppDestination.Planner) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "All caught up! Tap + to add a task.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                dashboard.pendingTasks.take(4).forEach { task ->
                    item(key = "home_task_${task.id}") {
                        BetterLifeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = task.isCompleted,
                                    onCheckedChange = { onQuickToggleTask(task) },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    val dueLabel = task.dueDateEpochDay?.let { DateUtils.formatEpochDay(it) } ?: task.category
                                    Text(dueLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick-add (+) FAB
        FloatingActionButton(
            onClick = { showQuickAddSheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("home_quick_add_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.quick_add))
        }
    }

    if (showQuickAddSheet) {
        ModalBottomSheet(onDismissRequest = { showQuickAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Quick add", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            onQuickAddWater(250)
                            showQuickAddSheet = false
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp), tint = extraColors.waterAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+250 ml")
                    }
                    OutlinedButton(
                        onClick = {
                            onQuickAddWater(500)
                            showQuickAddSheet = false
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp), tint = extraColors.waterAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+500 ml")
                    }
                }
                Button(
                    onClick = {
                        showQuickAddSheet = false
                        showTaskDialog = true
                    },
                    modifier = Modifier.fillMaxWidth().testTag("quick_add_task"),
                ) {
                    Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Task")
                }
                FilledTonalButton(
                    onClick = {
                        showQuickAddSheet = false
                        showReminderDialog = true
                    },
                    modifier = Modifier.fillMaxWidth().testTag("quick_add_reminder"),
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Reminder")
                }
                FilledTonalButton(
                    onClick = {
                        showQuickAddSheet = false
                        showTestDialog = true
                    },
                    modifier = Modifier.fillMaxWidth().testTag("quick_add_test"),
                ) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Test")
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showTaskDialog) {
        TaskFormDialog(
            initial = null,
            onDismiss = { showTaskDialog = false },
            onConfirm = { task ->
                onQuickAddTask(task)
                showTaskDialog = false
            },
        )
    }

    if (showReminderDialog) {
        ReminderFormDialog(
            initial = null,
            onDismiss = { showReminderDialog = false },
            onConfirm = { reminder ->
                onQuickAddReminder(reminder)
                showReminderDialog = false
            },
        )
    }

    if (showTestDialog) {
        QuickTestDialog(
            onDismiss = { showTestDialog = false },
            onConfirm = { test ->
                onQuickAddTest(test)
                showTestDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickTestDialog(
    onDismiss: () -> Unit,
    onConfirm: (TestEntity) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var syllabus by remember { mutableStateOf("") }
    var dateEpochDay by remember { mutableLongStateOf(DateUtils.todayEpochDay() + 1) }
    var timeMinutes by remember { mutableIntStateOf(9 * 60) }
    var error by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick add test") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = false },
                    label = { Text("Test title *") },
                    isError = error,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = syllabus,
                    onValueChange = { syllabus = it },
                    label = { Text("Syllabus (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                        Text(DateUtils.formatEpochDay(dateEpochDay), maxLines = 1)
                    }
                    OutlinedButton(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f)) {
                        Text(DateUtils.formatMinutesOfDay(timeMinutes), maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val trimmed = title.trim()
                if (trimmed.isEmpty()) {
                    error = true
                    return@Button
                }
                onConfirm(
                    TestEntity(
                        title = trimmed,
                        dateEpochDay = dateEpochDay,
                        timeMinutes = timeMinutes,
                        syllabus = syllabus.trim(),
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(DateUtils.epochDayToUtcMillis(dateEpochDay))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateEpochDay = DateUtils.utcMillisToEpochDay(it) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }

    if (showTimePicker) {
        val tp = rememberTimePickerState(timeMinutes / 60, timeMinutes % 60)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select time") },
            text = { TimePicker(tp) },
            confirmButton = {
                TextButton(onClick = {
                    timeMinutes = tp.hour * 60 + tp.minute
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
        )
    }
}
