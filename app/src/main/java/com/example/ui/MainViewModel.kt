package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TestEntity
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.BetterLifeRepository
import com.example.data.repository.HomeDashboardData
import com.example.data.repository.LifeRepository
import com.example.data.repository.PlannerRepository
import com.example.data.repository.StudyRepository
import com.example.notifications.AlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: BetterLifeRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val plannerRepository: PlannerRepository,
    private val studyRepository: StudyRepository,
    private val lifeRepository: LifeRepository,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences(),
        )

    val dashboard: StateFlow<HomeDashboardData> = repository
        .observeHomeDashboard()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeDashboardData(),
        )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleTheme() {
        viewModelScope.launch { preferencesRepository.toggleTheme() }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setUserName(name: String) {
        viewModelScope.launch { preferencesRepository.setUserName(name) }
    }

    fun setWaterTarget(targetMl: Int) {
        viewModelScope.launch { preferencesRepository.setWaterTargetMl(targetMl) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotificationsEnabled(enabled) }
    }

    fun setPrayerNotifications(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerNotificationsEnabled(enabled)
            val prefs = preferencesRepository.userPreferences.first()
            AlarmScheduler.schedulePrayerReminders(context, prefs)
        }
    }

    fun setPrayerMethod(context: Context, method: String) {
        viewModelScope.launch {
            preferencesRepository.setPrayerMethod(method)
            val prefs = preferencesRepository.userPreferences.first()
            AlarmScheduler.schedulePrayerReminders(context, prefs)
        }
    }

    fun setPrayerMadhab(context: Context, madhab: String) {
        viewModelScope.launch {
            preferencesRepository.setPrayerMadhab(madhab)
            val prefs = preferencesRepository.userPreferences.first()
            AlarmScheduler.schedulePrayerReminders(context, prefs)
        }
    }

    fun setPrayerLocation(context: Context, useGps: Boolean, cityName: String, lat: Double, lon: Double) {
        viewModelScope.launch {
            preferencesRepository.setPrayerLocation(useGps, cityName, lat, lon)
            val prefs = preferencesRepository.userPreferences.first()
            AlarmScheduler.schedulePrayerReminders(context, prefs)
        }
    }

    // Home Quick Actions
    fun quickAddWater(amountMl: Int) {
        viewModelScope.launch { lifeRepository.addWater(amountMl) }
    }

    fun quickToggleTask(task: TaskEntity) {
        viewModelScope.launch { plannerRepository.toggleTaskCompleted(task) }
    }

    fun quickAddTask(task: TaskEntity) {
        viewModelScope.launch { plannerRepository.saveTask(task) }
    }

    fun quickAddReminder(context: Context, reminder: ReminderEntity) {
        viewModelScope.launch {
            val id = plannerRepository.saveReminder(reminder)
            AlarmScheduler.schedulePlannerReminder(context, reminder.copy(id = id))
        }
    }

    fun quickAddTest(context: Context, test: TestEntity) {
        viewModelScope.launch {
            val id = studyRepository.saveTest(test)
            AlarmScheduler.scheduleTestReminder(context, test.copy(id = id))
        }
    }

    // Backup / Restore / Reset
    fun exportBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.exportToUri(
                context = context,
                uri = uri,
                db = repository.database,
                prefsRepo = preferencesRepository,
            )
            _statusMessage.value = result.fold(
                onSuccess = { "Backup saved ($it records)" },
                onFailure = { "Backup failed: ${it.localizedMessage}" },
            )
        }
    }

    fun importBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.importFromUri(
                context = context,
                uri = uri,
                db = repository.database,
                prefsRepo = preferencesRepository,
            )
            result.onSuccess {
                val prefs = preferencesRepository.userPreferences.first()
                AlarmScheduler.schedulePrayerReminders(context, prefs)
                repository.plannerDao.getEnabledRemindersOnce().forEach {
                    AlarmScheduler.schedulePlannerReminder(context, it)
                }
                repository.studyDao.observeTests().first().filter { t -> t.reminderEnabled }.forEach {
                    AlarmScheduler.scheduleTestReminder(context, it)
                }
            }
            _statusMessage.value = result.fold(
                onSuccess = { "Backup restored ($it records)" },
                onFailure = { "Restore failed: ${it.localizedMessage}" },
            )
        }
    }

    fun resetAllData(context: Context) {
        viewModelScope.launch {
            val reminders = repository.plannerDao.getEnabledRemindersOnce()
            reminders.forEach { AlarmScheduler.cancelPlannerReminder(context, it.id) }
            val tests = repository.studyDao.observeTests().first()
            tests.forEach { AlarmScheduler.cancelTestReminder(context, it.id) }
            AlarmScheduler.cancelPrayerReminders(context)
            repository.clearAllData()
            preferencesRepository.resetAllPreferences()
            _statusMessage.value = "All data has been reset"
        }
    }

    class Factory(
        private val repository: BetterLifeRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val plannerRepository: PlannerRepository,
        private val studyRepository: StudyRepository,
        private val lifeRepository: LifeRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                repository,
                preferencesRepository,
                plannerRepository,
                studyRepository,
                lifeRepository,
            ) as T
        }
    }
}
