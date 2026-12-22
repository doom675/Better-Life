package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context.applicationContext)
                val reminders = db.plannerDao().getEnabledRemindersOnce()
                reminders.forEach { reminder ->
                    AlarmScheduler.schedulePlannerReminder(context.applicationContext, reminder)
                }
                val tests = db.studyDao().observeTests().first()
                tests.filter { it.reminderEnabled }.forEach { test ->
                    AlarmScheduler.scheduleTestReminder(context.applicationContext, test)
                }
                val prefs = com.example.data.prefs.UserPreferencesRepository(context.applicationContext)
                    .userPreferences.first()
                AlarmScheduler.schedulePrayerReminders(context.applicationContext, prefs)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
