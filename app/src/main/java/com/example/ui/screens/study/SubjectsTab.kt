package com.example.ui.screens.study

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TopicEntity
import com.example.data.local.entity.TopicStatus
import com.example.data.repository.StudyRepository
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBetterLifeColors
import com.example.util.DateUtils

@Composable
fun SubjectsTab(
    subjects: List<SubjectEntity>,
    allTopics: List<TopicEntity>,
    dueRevisions: List<TopicEntity>,
    selectedSubject: SubjectEntity?,
    onSelectSubject: (Long?) -> Unit,
    onSaveSubject: (SubjectEntity) -> Unit,
    onDeleteSubject: (SubjectEntity) -> Unit,
    onSaveTopic: (TopicEntity) -> Unit,
    onDeleteTopic: (TopicEntity) -> Unit,
    onUpdateTopicStatus: (TopicEntity, TopicStatus) -> Unit,
    onMarkRevised: (TopicEntity) -> Unit,
    onStartTimerForSubject: (SubjectEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var showSubjectDialog by remember { mutableStateOf(false) }
    var subjectToDelete by remember { mutableStateOf<SubjectEntity?>(null) }

    var editingTopic by remember { mutableStateOf<TopicEntity?>(null) }
    var showTopicDialog by remember { mutableStateOf(false) }
    var topicToDelete by remember { mutableStateOf<TopicEntity?>(null) }

    if (selectedSubject != null) {
        BackHandler { onSelectSubject(null) }
        SubjectDetailView(
            subject = selectedSubject,
            topics = allTopics.filter { it.subjectId == selectedSubject.id },
            onBack = { onSelectSubject(null) },
            onEditSubject = {
                editingSubject = selectedSubject
                showSubjectDialog = true
            },
            onDeleteSubject = { subjectToDelete = selectedSubject },
            onAddTopic = {
                editingTopic = null
                showTopicDialog = true
            },
            onEditTopic = { topic ->
                editingTopic = topic
                showTopicDialog = true
            },
            onDeleteTopic = { topic -> topicToDelete = topic },
            onUpdateTopicStatus = onUpdateTopicStatus,
            onMarkRevised = onMarkRevised,
            onStartTimer = { onStartTimerForSubject(selectedSubject) },
            modifier = modifier,
        )
    } else {
        val extraColors = LocalBetterLifeColors.current
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (dueRevisions.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Due for revision",
                        trailingText = "${dueRevisions.size} due",
                    )
                }
                items(dueRevisions.take(5), key = { "due_${it.id}" }) { topic ->
                    val subject = subjects.firstOrNull { it.id == topic.subjectId }
                    BetterLifeCard(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = extraColors.orangeAccent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = topic.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${subject?.name ?: "Subject"} · Next interval: ${StudyRepository.nextIntervalLabel(topic.revisionStage)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = { onMarkRevised(topic) },
                                modifier = Modifier.testTag("revise_now_${topic.id}"),
                            ) {
                                Text("Revised")
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Subjects",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Button(
                        onClick = {
                            editingSubject = null
                            showSubjectDialog = true
                        },
                        modifier = Modifier.testTag("add_subject_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Subject")
                    }
                }
            }

            if (subjects.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = "No subjects yet",
                        description = "Add your college courses to track chapters, progress, and spaced-repetition revisions (1, 3, 7, 14 days).",
                    )
                }
            } else {
                items(subjects, key = { it.id }) { subject ->
                    val subjectTopics = allTopics.filter { it.subjectId == subject.id }
                    val revisedCount = subjectTopics.count { it.status == TopicStatus.REVISED.name }
                    val progress = if (subjectTopics.isEmpty()) 0f else revisedCount.toFloat() / subjectTopics.size
                    val color = parseHexColor(subject.colorHex, MaterialTheme.colorScheme.primary)

                    BetterLifeCard(
                        onClick = { onSelectSubject(subject.id) },
                        modifier = Modifier.testTag("subject_card_${subject.id}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(color),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (subject.teacher.isNotBlank()) {
                                    Text(
                                        text = subject.teacher,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            StatusPill(
                                text = "${revisedCount}/${subjectTopics.size} revised",
                                containerColor = color.copy(alpha = 0.14f),
                                contentColor = color,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = color,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                        if (subject.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = subject.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showSubjectDialog) {
        SubjectFormDialog(
            initial = editingSubject,
            onDismiss = { showSubjectDialog = false },
            onConfirm = { subject ->
                onSaveSubject(subject)
                showSubjectDialog = false
            },
        )
    }

    if (showTopicDialog && selectedSubject != null) {
        TopicFormDialog(
            subjectId = selectedSubject.id,
            initial = editingTopic,
            nextSortOrder = allTopics.count { it.subjectId == selectedSubject.id },
            onDismiss = { showTopicDialog = false },
            onConfirm = { topic ->
                onSaveTopic(topic)
                showTopicDialog = false
            },
        )
    }

    subjectToDelete?.let { subject ->
        AlertDialog(
            onDismissRequest = { subjectToDelete = null },
            title = { Text("Delete subject?") },
            text = { Text("This deletes \"${subject.name}\" and all of its chapters/topics.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSubject(subject)
                        subjectToDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_subject"),
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { subjectToDelete = null }) { Text("Cancel") }
            },
        )
    }

    topicToDelete?.let { topic ->
        AlertDialog(
            onDismissRequest = { topicToDelete = null },
            title = { Text("Delete topic?") },
            text = { Text("Remove \"${topic.title}\" from this subject?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTopic(topic)
                        topicToDelete = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { topicToDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SubjectDetailView(
    subject: SubjectEntity,
    topics: List<TopicEntity>,
    onBack: () -> Unit,
    onEditSubject: () -> Unit,
    onDeleteSubject: () -> Unit,
    onAddTopic: () -> Unit,
    onEditTopic: (TopicEntity) -> Unit,
    onDeleteTopic: (TopicEntity) -> Unit,
    onUpdateTopicStatus: (TopicEntity, TopicStatus) -> Unit,
    onMarkRevised: (TopicEntity) -> Unit,
    onStartTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = parseHexColor(subject.colorHex, MaterialTheme.colorScheme.primary)
    val revisedCount = topics.count { it.status == TopicStatus.REVISED.name }
    val progress = if (topics.isEmpty()) 0f else revisedCount.toFloat() / topics.size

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
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("subject_detail_back"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = subject.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onEditSubject, modifier = Modifier.testTag("edit_subject_button")) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit subject")
                }
                IconButton(onClick = onDeleteSubject, modifier = Modifier.testTag("delete_subject_button")) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete subject", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        item {
            BetterLifeCard {
                if (subject.teacher.isNotBlank()) {
                    Text(
                        text = "Teacher: ${subject.teacher}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                if (subject.notes.isNotBlank()) {
                    Text(
                        text = subject.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$revisedCount of ${topics.size} topics revised",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = color,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = color,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onStartTimer,
                    modifier = Modifier.testTag("start_timer_for_subject"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Study ${subject.name}")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Chapters & Topics",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Button(
                    onClick = onAddTopic,
                    modifier = Modifier.testTag("add_topic_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Topic")
                }
            }
        }

        if (topics.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "No chapters added",
                    description = "Break this subject into chapters or topics to mark them Not started, Learning, or Revised.",
                )
            }
        } else {
            items(topics, key = { it.id }) { topic ->
                val currentStatus = runCatching { TopicStatus.valueOf(topic.status) }
                    .getOrDefault(TopicStatus.NOT_STARTED)
                BetterLifeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = topic.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (topic.notes.isNotBlank()) {
                                Text(
                                    text = topic.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { onEditTopic(topic) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit topic", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDeleteTopic(topic) }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Delete topic",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = currentStatus == TopicStatus.NOT_STARTED,
                                onClick = { onUpdateTopicStatus(topic, TopicStatus.NOT_STARTED) },
                                label = { Text("Not started") },
                            )
                        }
                        item {
                            FilterChip(
                                selected = currentStatus == TopicStatus.LEARNING,
                                onClick = { onUpdateTopicStatus(topic, TopicStatus.LEARNING) },
                                label = { Text("Learning") },
                            )
                        }
                        item {
                            FilterChip(
                                selected = currentStatus == TopicStatus.REVISED,
                                onClick = { onUpdateTopicStatus(topic, TopicStatus.REVISED) },
                                label = { Text("Revised") },
                            )
                        }
                    }
                    if (topic.nextRevisionAt != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Next revision: ${DateUtils.formatShortDate(topic.nextRevisionAt)} (Stage ${topic.revisionStage}/4)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { onMarkRevised(topic) }) {
                                Text("Revise (+${StudyRepository.nextIntervalLabel(topic.revisionStage)})")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SubjectFormDialog(
    initial: SubjectEntity?,
    onDismiss: () -> Unit,
    onConfirm: (SubjectEntity) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var teacher by remember { mutableStateOf(initial?.teacher ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: SubjectColorPalette.first()) }
    var nameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Subject" else "Edit Subject") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text("Subject name *") },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text("Please enter a subject name") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("subject_name_input"),
                )
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text("Teacher") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Color", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SubjectColorPalette) { hex ->
                        val c = parseHexColor(hex)
                        val selected = hex.equals(colorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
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
                        (initial ?: SubjectEntity(name = trimmed)).copy(
                            name = trimmed,
                            teacher = teacher.trim(),
                            notes = notes.trim(),
                            colorHex = colorHex,
                        )
                    )
                },
                modifier = Modifier.testTag("save_subject_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun TopicFormDialog(
    subjectId: Long,
    initial: TopicEntity?,
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onConfirm: (TopicEntity) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var titleError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Chapter / Topic" else "Edit Topic") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = false
                    },
                    label = { Text("Chapter or topic title *") },
                    isError = titleError,
                    supportingText = if (titleError) {
                        { Text("Please enter a title") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("topic_title_input"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                        (initial ?: TopicEntity(subjectId = subjectId, title = trimmed, sortOrder = nextSortOrder)).copy(
                            title = trimmed,
                            notes = notes.trim(),
                        )
                    )
                },
                modifier = Modifier.testTag("save_topic_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
