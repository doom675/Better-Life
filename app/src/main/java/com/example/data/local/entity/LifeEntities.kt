package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class GoalTerm {
    SHORT,
    LONG,
}

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val term: String = GoalTerm.SHORT.name,
    val deadlineEpochDay: Long? = null,
    val milestonesJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String = "#15803D",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "dateKey"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("dateKey")],
)
data class HabitLogEntity(
    val habitId: Long,
    val dateKey: String,
    val completedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sleep_logs")
data class SleepLogEntity(
    @PrimaryKey val dateKey: String,
    val bedtimeMinutes: Int,
    val wakeMinutes: Int,
    val durationMinutes: Int,
    val notes: String = "",
)

@Entity(
    tableName = "water_logs",
    indices = [Index("dateKey")],
)
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val amountMl: Int,
    val timestamp: Long = System.currentTimeMillis(),
)

enum class PrayerName(val displayName: String) {
    FAJR("Fajr"),
    DHUHR("Dhuhr"),
    ASR("Asr"),
    MAGHRIB("Maghrib"),
    ISHA("Isha"),
}

@Entity(
    tableName = "prayer_logs",
    primaryKeys = ["dateKey", "prayerName"],
    indices = [Index("dateKey")],
)
data class PrayerLogEntity(
    val dateKey: String,
    val prayerName: String,
    val completedAt: Long = System.currentTimeMillis(),
)
