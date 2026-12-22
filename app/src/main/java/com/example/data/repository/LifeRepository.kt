package com.example.data.repository

import com.example.data.local.dao.LifeDao
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.PrayerLogEntity
import com.example.data.local.entity.PrayerName
import com.example.data.local.entity.SleepLogEntity
import com.example.data.local.entity.WaterLogEntity
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

data class MilestoneItem(
    val title: String,
    val done: Boolean = false,
)

class LifeRepository(private val lifeDao: LifeDao) {

    val goals: Flow<List<GoalEntity>> = lifeDao.observeGoals()
    val habits: Flow<List<HabitEntity>> = lifeDao.observeHabits()
    val habitLogs: Flow<List<HabitLogEntity>> = lifeDao.observeHabitLogs()
    val sleepLogs: Flow<List<SleepLogEntity>> = lifeDao.observeSleepLogs()
    val waterLogs: Flow<List<WaterLogEntity>> = lifeDao.observeAllWaterLogs()
    val prayerLogs: Flow<List<PrayerLogEntity>> = lifeDao.observePrayerLogs()

    // Goals
    suspend fun saveGoal(goal: GoalEntity): Long {
        return if (goal.id == 0L) lifeDao.insertGoal(goal)
        else {
            lifeDao.updateGoal(goal)
            goal.id
        }
    }

    suspend fun toggleMilestone(goal: GoalEntity, index: Int) {
        val list = decodeMilestones(goal.milestonesJson).toMutableList()
        if (index !in list.indices) return
        list[index] = list[index].copy(done = !list[index].done)
        lifeDao.updateGoal(goal.copy(milestonesJson = encodeMilestones(list)))
    }

    suspend fun deleteGoal(goal: GoalEntity) = lifeDao.deleteGoal(goal)

    // Habits
    suspend fun saveHabit(habit: HabitEntity): Long {
        return if (habit.id == 0L) lifeDao.insertHabit(habit)
        else {
            lifeDao.updateHabit(habit)
            habit.id
        }
    }

    suspend fun deleteHabit(habit: HabitEntity) = lifeDao.deleteHabit(habit)

    suspend fun toggleHabitForDate(habitId: Long, dateKey: String, isCurrentlyDone: Boolean) {
        if (isCurrentlyDone) {
            lifeDao.deleteHabitLog(habitId, dateKey)
        } else {
            lifeDao.insertHabitLog(HabitLogEntity(habitId = habitId, dateKey = dateKey))
        }
    }

    // Sleep
    suspend fun saveSleepLog(dateKey: String, bedtimeMinutes: Int, wakeMinutes: Int, notes: String) {
        val duration = computeSleepDurationMinutes(bedtimeMinutes, wakeMinutes)
        lifeDao.upsertSleepLog(
            SleepLogEntity(
                dateKey = dateKey,
                bedtimeMinutes = bedtimeMinutes,
                wakeMinutes = wakeMinutes,
                durationMinutes = duration,
                notes = notes.trim(),
            )
        )
    }

    suspend fun deleteSleepLog(log: SleepLogEntity) = lifeDao.deleteSleepLog(log)

    // Water
    suspend fun addWater(amountMl: Int, dateKey: String = DateUtils.todayDateKey()) {
        if (amountMl <= 0) return
        lifeDao.insertWaterLog(WaterLogEntity(dateKey = dateKey, amountMl = amountMl))
    }

    suspend fun deleteWaterLog(log: WaterLogEntity) = lifeDao.deleteWaterLog(log)

    // Prayers
    suspend fun togglePrayer(dateKey: String, prayer: PrayerName, isCurrentlyDone: Boolean) {
        if (isCurrentlyDone) {
            lifeDao.deletePrayerLog(dateKey, prayer.name)
        } else {
            lifeDao.insertPrayerLog(PrayerLogEntity(dateKey = dateKey, prayerName = prayer.name))
        }
    }

    companion object {
        fun decodeMilestones(json: String): List<MilestoneItem> {
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).mapNotNull { i ->
                    val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                    val title = obj.optString("title").trim()
                    if (title.isEmpty()) null else MilestoneItem(title, obj.optBoolean("done", false))
                }
            }.getOrDefault(emptyList())
        }

        fun encodeMilestones(items: List<MilestoneItem>): String {
            val arr = JSONArray()
            items.forEach { item ->
                val obj = JSONObject()
                obj.put("title", item.title)
                obj.put("done", item.done)
                arr.put(obj)
            }
            return arr.toString()
        }

        fun computeSleepDurationMinutes(bedtimeMinutes: Int, wakeMinutes: Int): Int {
            val raw = wakeMinutes - bedtimeMinutes
            return if (raw <= 0) raw + 1440 else raw
        }

        fun formatDurationHoursMinutes(minutes: Int): String {
            val h = minutes / 60
            val m = minutes % 60
            return if (m == 0) "${h}h" else "${h}h ${m}m"
        }

        fun computeHabitStreak(habitId: Long, logs: List<HabitLogEntity>): Pair<Int, Int> {
            val dates = logs.filter { it.habitId == habitId }.map { it.dateKey }.toSet()
            if (dates.isEmpty()) return 0 to 0

            val today = DateUtils.todayDateKey()
            val yesterday = DateUtils.addDaysToDateKey(today, -1)
            var current = 0
            var cursor = when {
                today in dates -> today
                yesterday in dates -> yesterday
                else -> null
            }
            while (cursor != null && cursor in dates) {
                current++
                cursor = DateUtils.addDaysToDateKey(cursor, -1)
            }

            var best = 0
            var run = 0
            var prev: String? = null
            for (d in dates.sorted()) {
                run = if (prev != null && DateUtils.addDaysToDateKey(prev, 1) == d) run + 1 else 1
                if (run > best) best = run
                prev = d
            }
            return current to best
        }
    }
}
