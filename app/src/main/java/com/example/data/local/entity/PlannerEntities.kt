package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "timetable_entries",
    indices = [Index("dayOfWeek")],
)
data class TimetableEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val subject: String,
    val room: String = "",
    val teacher: String = "",
    val startMinutes: Int,
    val endMinutes: Int,
    val colorHex: String = "#15803D",
)

enum class TaskPriority {
    LOW,
    MEDIUM,
    HIGH,
}

enum class RepeatRule {
    NONE,
    DAILY,
    WEEKDAYS,
    WEEKLY,
    MONTHLY,
}

@Entity(
    tableName = "tasks",
    indices = [Index("dueDateEpochDay")],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dueDateEpochDay: Long? = null,
    val priority: String = TaskPriority.MEDIUM.name,
    val category: String = "General",
    val subtasksJson: String = "[]",
    val repeatRule: String = RepeatRule.NONE.name,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val triggerAtMillis: Long,
    val repeatRule: String = RepeatRule.NONE.name,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)
