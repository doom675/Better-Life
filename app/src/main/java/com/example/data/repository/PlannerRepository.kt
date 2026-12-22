package com.example.data.repository

import com.example.data.local.dao.PlannerDao
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.RepeatRule
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimetableEntryEntity
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class SubtaskItem(
    val title: String,
    val done: Boolean = false,
)

class PlannerRepository(private val plannerDao: PlannerDao) {

    val timetable: Flow<List<TimetableEntryEntity>> = plannerDao.observeTimetable()
    val tasks: Flow<List<TaskEntity>> = plannerDao.observeTasks()
    val reminders: Flow<List<ReminderEntity>> = plannerDao.observeReminders()

    suspend fun saveTimetableEntry(entry: TimetableEntryEntity): Long {
        return if (entry.id == 0L) plannerDao.insertTimetableEntry(entry)
        else {
            plannerDao.updateTimetableEntry(entry)
            entry.id
        }
    }

    suspend fun deleteTimetableEntry(entry: TimetableEntryEntity) = plannerDao.deleteTimetableEntry(entry)

    suspend fun saveTask(task: TaskEntity): Long {
        return if (task.id == 0L) plannerDao.insertTask(task)
        else {
            plannerDao.updateTask(task)
            task.id
        }
    }

    suspend fun toggleTaskCompleted(task: TaskEntity) {
        val nextDone = !task.isCompleted
        plannerDao.updateTask(
            task.copy(
                isCompleted = nextDone,
                completedAt = if (nextDone) System.currentTimeMillis() else null,
            )
        )
        // If completing a repeating task, schedule the next occurrence automatically.
        val rule = runCatching { RepeatRule.valueOf(task.repeatRule) }.getOrDefault(RepeatRule.NONE)
        if (nextDone && rule != RepeatRule.NONE) {
            val baseDay = task.dueDateEpochDay ?: DateUtils.todayEpochDay()
            val nextDay = nextEpochDay(baseDay, rule)
            val resetSubtasks = encodeSubtasks(decodeSubtasks(task.subtasksJson).map { it.copy(done = false) })
            plannerDao.insertTask(
                task.copy(
                    id = 0L,
                    dueDateEpochDay = nextDay,
                    subtasksJson = resetSubtasks,
                    isCompleted = false,
                    completedAt = null,
                    createdAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun toggleSubtask(task: TaskEntity, index: Int) {
        val items = decodeSubtasks(task.subtasksJson).toMutableList()
        if (index !in items.indices) return
        items[index] = items[index].copy(done = !items[index].done)
        plannerDao.updateTask(task.copy(subtasksJson = encodeSubtasks(items)))
    }

    suspend fun deleteTask(task: TaskEntity) = plannerDao.deleteTask(task)

    suspend fun saveReminder(reminder: ReminderEntity): Long {
        return if (reminder.id == 0L) plannerDao.insertReminder(reminder)
        else {
            plannerDao.updateReminder(reminder)
            reminder.id
        }
    }

    suspend fun deleteReminder(reminder: ReminderEntity) = plannerDao.deleteReminder(reminder)

    companion object {
        val TASK_CATEGORIES = listOf("College", "Study", "Personal", "Fitness", "Errands", "General")

        fun decodeSubtasks(json: String): List<SubtaskItem> {
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).mapNotNull { i ->
                    val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                    val title = obj.optString("title").trim()
                    if (title.isEmpty()) null else SubtaskItem(title, obj.optBoolean("done", false))
                }
            }.getOrDefault(emptyList())
        }

        fun encodeSubtasks(items: List<SubtaskItem>): String {
            val arr = JSONArray()
            items.forEach { item ->
                val obj = JSONObject()
                obj.put("title", item.title)
                obj.put("done", item.done)
                arr.put(obj)
            }
            return arr.toString()
        }

        private fun nextEpochDay(baseEpochDay: Long, rule: RepeatRule): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = DateUtils.epochDayToStartMillis(baseEpochDay)
                set(Calendar.HOUR_OF_DAY, 12)
            }
            when (rule) {
                RepeatRule.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
                RepeatRule.WEEKDAYS -> {
                    do {
                        cal.add(Calendar.DAY_OF_YEAR, 1)
                    } while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                        cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                    )
                }
                RepeatRule.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                RepeatRule.MONTHLY -> cal.add(Calendar.MONTH, 1)
                RepeatRule.NONE -> Unit
            }
            return DateUtils.millisToEpochDay(cal.timeInMillis)
        }
    }
}
