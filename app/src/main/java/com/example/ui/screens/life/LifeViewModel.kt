package com.example.ui.screens.life

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.PrayerLogEntity
import com.example.data.local.entity.PrayerName
import com.example.data.local.entity.SleepLogEntity
import com.example.data.local.entity.WaterLogEntity
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.LifeRepository
import com.example.notifications.AlarmScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LifeTab(val label: String) {
    PRAYERS("Prayers"),
    WATER("Water"),
    SLEEP("Sleep"),
    HABITS("Habits"),
    GOALS("Goals"),
}

data class LifeUiState(
    val goals: List<GoalEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val sleepLogs: List<SleepLogEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val prayerLogs: List<PrayerLogEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val selectedTab: LifeTab = LifeTab.PRAYERS,
) {
    val todayKey: String
        get() = DateUtils.todayDateKey()

    val todayWaterMl: Int
        get() = waterLogs.filter { it.dateKey == todayKey }.sumOf { it.amountMl }

    val todayCompletedPrayers: Set<String>
        get() = prayerLogs.filter { it.dateKey == todayKey }.map { it.prayerName }.toSet()
}

class LifeViewModel(
    private val lifeRepository: LifeRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(LifeTab.PRAYERS)

    val uiState: StateFlow<LifeUiState> = combine(
        lifeRepository.goals,
        lifeRepository.habits,
        lifeRepository.habitLogs,
        lifeRepository.sleepLogs,
        lifeRepository.waterLogs,
    ) { goals, habits, habitLogs, sleepLogs, waterLogs ->
        LifeUiState(
            goals = goals,
            habits = habits,
            habitLogs = habitLogs,
            sleepLogs = sleepLogs,
            waterLogs = waterLogs,
        )
    }.combine(lifeRepository.prayerLogs) { state, prayers ->
        state.copy(prayerLogs = prayers)
    }.combine(preferencesRepository.userPreferences) { state, prefs ->
        state.copy(preferences = prefs)
    }.combine(selectedTab) { state, tab ->
        state.copy(selectedTab = tab)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LifeUiState(),
    )

    fun selectTab(tab: LifeTab) {
        selectedTab.value = tab
    }

    // Goals
    fun saveGoal(goal: GoalEntity) {
        viewModelScope.launch { lifeRepository.saveGoal(goal) }
    }

    fun toggleMilestone(goal: GoalEntity, index: Int) {
        viewModelScope.launch { lifeRepository.toggleMilestone(goal, index) }
    }

    fun deleteGoal(goal: GoalEntity) {
        viewModelScope.launch { lifeRepository.deleteGoal(goal) }
    }

    // Habits
    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch { lifeRepository.saveHabit(habit) }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch { lifeRepository.deleteHabit(habit) }
    }

    fun toggleHabitToday(habitId: Long, isDone: Boolean) {
        viewModelScope.launch {
            lifeRepository.toggleHabitForDate(habitId, DateUtils.todayDateKey(), isDone)
        }
    }

    // Sleep
    fun saveSleepLog(dateKey: String, bedtimeMinutes: Int, wakeMinutes: Int, notes: String) {
        viewModelScope.launch {
            lifeRepository.saveSleepLog(dateKey, bedtimeMinutes, wakeMinutes, notes)
        }
    }

    fun deleteSleepLog(log: SleepLogEntity) {
        viewModelScope.launch { lifeRepository.deleteSleepLog(log) }
    }

    // Water
    fun addWater(amountMl: Int) {
        viewModelScope.launch { lifeRepository.addWater(amountMl) }
    }

    fun deleteWaterLog(log: WaterLogEntity) {
        viewModelScope.launch { lifeRepository.deleteWaterLog(log) }
    }

    fun setWaterTarget(targetMl: Int) {
        viewModelScope.launch { preferencesRepository.setWaterTargetMl(targetMl) }
    }

    // Prayers
    fun togglePrayerToday(prayer: PrayerName, isDone: Boolean) {
        viewModelScope.launch {
            lifeRepository.togglePrayer(DateUtils.todayDateKey(), prayer, isDone)
        }
    }

    fun setPrayerMethod(context: Context, method: String) {
        viewModelScope.launch {
            preferencesRepository.setPrayerMethod(method)
            val updated = preferencesRepository.userPreferences.first()
            AlarmScheduler.schedulePrayerReminders(context, updated)
        }
    }

    fun setPrayerMadhab(context: Context, madhab: String) {
        viewModelScope.launch {
            preferencesRepository.setPrayerMadhab(madhab)
            val updated = preferencesRepository.userPreferences.first()
            AlarmScheduler.schedulePrayerReminders(context, updated)
        }
    }

    fun setPrayerLocation(context: Context, useGps: Boolean, cityName: String, lat: Double, lon: Double) {
        viewModelScope.launch {
            preferencesRepository.setPrayerLocation(useGps, cityName, lat, lon)
            val updated = preferencesRepository.userPreferences.first()
            AlarmScheduler.schedulePrayerReminders(context, updated)
        }
    }

    fun setPrayerNotifications(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerNotificationsEnabled(enabled)
            val updated = preferencesRepository.userPreferences.first()
            AlarmScheduler.schedulePrayerReminders(context, updated)
        }
    }

    class Factory(
        private val lifeRepository: LifeRepository,
        private val preferencesRepository: UserPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LifeViewModel(lifeRepository, preferencesRepository) as T
        }
    }
}
