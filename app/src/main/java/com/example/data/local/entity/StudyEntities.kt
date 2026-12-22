package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val teacher: String = "",
    val colorHex: String = "#15803D",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

enum class TopicStatus {
    NOT_STARTED,
    LEARNING,
    REVISED,
}

@Entity(
    tableName = "topics",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("subjectId")],
)
data class TopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val title: String,
    val status: String = TopicStatus.NOT_STARTED.name,
    val notes: String = "",
    val lastRevisedAt: Long? = null,
    val nextRevisionAt: Long? = null,
    val revisionStage: Int = 0,
    val sortOrder: Int = 0,
)

enum class StudyTimerMode {
    STOPWATCH,
    POMODORO,
}

@Entity(
    tableName = "study_sessions",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL,
        )
    ],
    indices = [Index("subjectId"), Index("dateKey")],
)
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long? = null,
    val subjectNameSnapshot: String = "General",
    val mode: String = StudyTimerMode.POMODORO.name,
    val durationSeconds: Int,
    val startedAt: Long,
    val endedAt: Long,
    val dateKey: String,
)

@Entity(
    tableName = "tests",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL,
        )
    ],
    indices = [Index("subjectId"), Index("dateEpochDay")],
)
data class TestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long? = null,
    val subjectNameSnapshot: String = "",
    val title: String,
    val dateEpochDay: Long,
    val timeMinutes: Int = 9 * 60,
    val syllabus: String = "",
    val reminderEnabled: Boolean = false,
    val reminderLeadMinutes: Int = 60,
    val totalMarks: Double? = null,
    val obtainedMarks: Double? = null,
    val notes: String = "",
)
