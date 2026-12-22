package com.example.ui.screens.planner

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimetableEntryEntity
import com.example.data.repository.PlannerRepository
import com.example.notifications.AlarmScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PlannerTab(val label: String) {
    TIMETABLE("Timetable"),
    TASKS("To-do"),
    REMINDERS("Reminders"),
}

data class PlannerUiState(
    val timetable: List<TimetableEntryEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val selectedTab: PlannerTab = PlannerTab.TIMETABLE,
    val selectedDayOfWeek: Int = DateUtils.todayDayOfWeek(),
)

class PlannerViewModel(
    private val plannerRepository: PlannerRepository,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(PlannerTab.TIMETABLE)
    private val selectedDay = MutableStateFlow(DateUtils.todayDayOfWeek())

    val uiState: StateFlow<PlannerUiState> = combine(
        plannerRepository.timetable,
        plannerRepository.tasks,
        plannerRepository.reminders,
        selectedTab,
        selectedDay,
    ) { timetable, tasks, reminders, tab, day ->
        PlannerUiState(
            timetable = timetable,
            tasks = tasks,
            reminders = reminders,
            selectedTab = tab,
            selectedDayOfWeek = day,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlannerUiState(),
    )

    fun selectTab(tab: PlannerTab) {
        selectedTab.value = tab
    }

    fun selectDay(dayOfWeek: Int) {
        selectedDay.value = dayOfWeek
    }

    // Timetable
    fun saveTimetableEntry(entry: TimetableEntryEntity) {
        viewModelScope.launch { plannerRepository.saveTimetableEntry(entry) }
    }

    fun deleteTimetableEntry(entry: TimetableEntryEntity) {
        viewModelScope.launch { plannerRepository.deleteTimetableEntry(entry) }
    }

    // Tasks
    fun saveTask(task: TaskEntity) {
        viewModelScope.launch { plannerRepository.saveTask(task) }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch { plannerRepository.toggleTaskCompleted(task) }
    }

    fun toggleSubtask(task: TaskEntity, index: Int) {
        viewModelScope.launch { plannerRepository.toggleSubtask(task, index) }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch { plannerRepository.deleteTask(task) }
    }

    // Reminders
    fun saveReminder(context: Context, reminder: ReminderEntity) {
        viewModelScope.launch {
            val id = plannerRepository.saveReminder(reminder)
            val saved = reminder.copy(id = id)
            AlarmScheduler.schedulePlannerReminder(context, saved)
        }
    }

    fun toggleReminder(context: Context, reminder: ReminderEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updated = reminder.copy(isEnabled = enabled)
            plannerRepository.saveReminder(updated)
            if (enabled) {
                AlarmScheduler.schedulePlannerReminder(context, updated)
            } else {
                AlarmScheduler.cancelPlannerReminder(context, updated.id)
            }
        }
    }

    fun deleteReminder(context: Context, reminder: ReminderEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelPlannerReminder(context, reminder.id)
            plannerRepository.deleteReminder(reminder)
        }
    }

    class Factory(
        private val plannerRepository: PlannerRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlannerViewModel(plannerRepository) as T
        }
    }
}
