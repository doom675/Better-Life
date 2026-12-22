package com.example.ui.screens.study

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TestEntity
import com.example.service.StudyTimerService
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBetterLifeColors
import com.example.util.DateUtils
import java.util.Locale

@Composable
fun TestsTab(
    tests: List<TestEntity>,
    subjects: List<SubjectEntity>,
    onSaveTest: (TestEntity) -> Unit,
    onDeleteTest: (TestEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingTest by remember { mutableStateOf<TestEntity?>(null) }
    var deletingTest by remember { mutableStateOf<TestEntity?>(null) }

    val todayEpochDay = remember { DateUtils.todayEpochDay() }
    val upcomingTests = tests.filter { it.dateEpochDay >= todayEpochDay }
    val pastTests = tests.filter { it.dateEpochDay < todayEpochDay }.reversed()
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
                    text = "Exams & Tests",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Button(
                    onClick = {
                        editingTest = null
                        showDialog = true
                    },
                    modifier = Modifier.testTag("add_test_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Test")
                }
            }
        }

        if (tests.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Quiz,
                    title = "No tests scheduled",
                    description = "Track upcoming quizzes, midterms, and finals with countdowns, syllabus, reminders, and marks.",
                )
            }
        } else {
            if (upcomingTests.isNotEmpty()) {
                item { SectionHeader(title = "Upcoming", trailingText = "${upcomingTests.size}") }
                items(upcomingTests, key = { it.id }) { test ->
                    val daysLeft = test.dateEpochDay - todayEpochDay
                    val countdownText = when {
                        daysLeft == 0L -> "Today"
                        daysLeft == 1L -> "Tomorrow"
                        else -> "In $daysLeft days"
                    }
                    TestCard(
                        test = test,
                        subject = subjects.firstOrNull { it.id == test.subjectId },
                        badgeText = countdownText,
                        badgeContainerColor = if (daysLeft <= 2L) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        badgeContentColor = if (daysLeft <= 2L) {
                            extraColors.orangeAccent
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        onEdit = {
                            editingTest = test
                            showDialog = true
                        },
                        onDelete = { deletingTest = test },
                    )
                }
            }

            if (pastTests.isNotEmpty()) {
                item { SectionHeader(title = "Past tests", trailingText = "${pastTests.size}") }
                items(pastTests, key = { it.id }) { test ->
                    val scoreBadge = if (test.obtainedMarks != null && test.totalMarks != null && test.totalMarks > 0) {
                        val pct = (test.obtainedMarks / test.totalMarks * 100.0).toInt()
                        "${formatScore(test.obtainedMarks)}/${formatScore(test.totalMarks)} ($pct%)"
                    } else if (test.obtainedMarks != null) {
                        "${formatScore(test.obtainedMarks)} marks"
                    } else {
                        "No marks yet"
                    }
                    TestCard(
                        test = test,
                        subject = subjects.firstOrNull { it.id == test.subjectId },
                        badgeText = scoreBadge,
                        badgeContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        badgeContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onEdit = {
                            editingTest = test
                            showDialog = true
                        },
                        onDelete = { deletingTest = test },
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDialog) {
        TestFormDialog(
            initial = editingTest,
            subjects = subjects,
            onDismiss = { showDialog = false },
            onConfirm = { test ->
                onSaveTest(test)
                showDialog = false
            },
        )
    }

    deletingTest?.let { test ->
        AlertDialog(
            onDismissRequest = { deletingTest = null },
            title = { Text("Delete test?") },
            text = { Text("Remove \"${test.title}\" and cancel any reminder for it?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTest(test)
                        deletingTest = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTest = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun TestCard(
    test: TestEntity,
    subject: SubjectEntity?,
    badgeText: String,
    badgeContainerColor: androidx.compose.ui.graphics.Color,
    badgeContentColor: androidx.compose.ui.graphics.Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    BetterLifeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = test.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val subjectLabel = subject?.name ?: test.subjectNameSnapshot
                if (subjectLabel.isNotBlank()) {
                    Text(
                        text = subjectLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = subject?.let { parseHexColor(it.colorHex, MaterialTheme.colorScheme.primary) }
                            ?: MaterialTheme.colorScheme.primary,
                    )
                }
            }
            StatusPill(
                text = badgeText,
                containerColor = badgeContainerColor,
                contentColor = badgeContentColor,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(4.dp))
                Text(DateUtils.formatEpochDay(test.dateEpochDay), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(4.dp))
                Text(DateUtils.formatMinutesOfDay(test.timeMinutes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (test.reminderEnabled) {
                Icon(
                    Icons.Outlined.NotificationsActive,
                    contentDescription = "Reminder enabled",
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (test.syllabus.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Syllabus: ${test.syllabus}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (test.obtainedMarks != null && test.dateEpochDay >= DateUtils.todayEpochDay()) {
            Spacer(modifier = Modifier.height(4.dp))
            val totalPart = test.totalMarks?.let { "/${formatScore(it)}" } ?: ""
            Text(
                text = "Marks: ${formatScore(test.obtainedMarks)}$totalPart",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit test", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete test", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TestFormDialog(
    initial: TestEntity?,
    subjects: List<SubjectEntity>,
    onDismiss: () -> Unit,
    onConfirm: (TestEntity) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var selectedSubjectId by remember { mutableStateOf(initial?.subjectId) }
    var dateEpochDay by remember { mutableLongStateOf(initial?.dateEpochDay ?: (DateUtils.todayEpochDay() + 1)) }
    var timeMinutes by remember { mutableIntStateOf(initial?.timeMinutes ?: (9 * 60)) }
    var syllabus by remember { mutableStateOf(initial?.syllabus ?: "") }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: false) }
    var totalMarks by remember { mutableStateOf(initial?.totalMarks?.let(::formatScore) ?: "") }
    var obtainedMarks by remember { mutableStateOf(initial?.obtainedMarks?.let(::formatScore) ?: "") }
    var titleError by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Test" else "Edit Test") },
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
                    label = { Text("Test title *") },
                    isError = titleError,
                    supportingText = if (titleError) { { Text("Enter a test title") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("test_title_input"),
                )

                if (subjects.isNotEmpty()) {
                    Text("Subject", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedSubjectId == null,
                                onClick = { selectedSubjectId = null },
                                label = { Text("None") },
                            )
                        }
                        items(subjects, key = { it.id }) { subject ->
                            FilterChip(
                                selected = selectedSubjectId == subject.id,
                                onClick = { selectedSubjectId = subject.id },
                                label = { Text(subject.name) },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(DateUtils.formatEpochDay(dateEpochDay), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(DateUtils.formatMinutesOfDay(timeMinutes), maxLines = 1)
                    }
                }

                OutlinedTextField(
                    value = syllabus,
                    onValueChange = { syllabus = it },
                    label = { Text("Syllabus / chapters") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = obtainedMarks,
                        onValueChange = { obtainedMarks = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Marks got") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = totalMarks,
                        onValueChange = { totalMarks = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Out of") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Reminder (1 hr before)", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { checked ->
                            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !StudyTimerService.hasNotificationPermission(context)
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                reminderEnabled = checked
                            }
                        },
                    )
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
                    val chosenSubject = subjects.firstOrNull { it.id == selectedSubjectId }
                    onConfirm(
                        (initial ?: TestEntity(title = trimmed, dateEpochDay = dateEpochDay)).copy(
                            subjectId = selectedSubjectId,
                            subjectNameSnapshot = chosenSubject?.name ?: "",
                            title = trimmed,
                            dateEpochDay = dateEpochDay,
                            timeMinutes = timeMinutes,
                            syllabus = syllabus.trim(),
                            reminderEnabled = reminderEnabled,
                            obtainedMarks = obtainedMarks.toDoubleOrNull(),
                            totalMarks = totalMarks.toDoubleOrNull(),
                        )
                    )
                },
                modifier = Modifier.testTag("save_test_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(dateEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dateEpochDay = DateUtils.utcMillisToEpochDay(millis)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = timeMinutes / 60,
            initialMinute = timeMinutes % 60,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        timeMinutes = timePickerState.hour * 60 + timePickerState.minute
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
        )
    }
}

private fun formatScore(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.getDefault(), "%.1f", value)
    }
}
