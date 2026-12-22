package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.entity.RepeatRule
import com.example.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationChannels.ensureCreated(context)

        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Better Life"
        val body = intent.getStringExtra(AlarmScheduler.EXTRA_BODY) ?: ""
        val channelId = intent.getStringExtra(AlarmScheduler.EXTRA_CHANNEL_ID)
            ?: NotificationChannels.STUDY_ALERTS
        val notificationId = intent.getIntExtra(
            AlarmScheduler.EXTRA_NOTIFICATION_ID,
            (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
        )

        val reminderId = intent.getLongExtra(AlarmScheduler.EXTRA_REMINDER_ID, -1L)
        val ruleName = intent.getStringExtra(AlarmScheduler.EXTRA_REPEAT_RULE)
        val triggerMillis = intent.getLongExtra(AlarmScheduler.EXTRA_TRIGGER_MILLIS, 0L)

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val prefs = UserPreferencesRepository(appContext).userPreferences.first()
                val shouldPost = when (channelId) {
                    NotificationChannels.PRAYERS -> prefs.prayerNotificationsEnabled
                    else -> prefs.notificationsEnabled
                }
                val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        appContext,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED

                if (shouldPost && canNotify) {
                    val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val contentIntent = PendingIntent.getActivity(
                        appContext,
                        notificationId,
                        openAppIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )

                    val notification = NotificationCompat.Builder(appContext, channelId)
                        .setSmallIcon(R.drawable.ic_stat_better_life)
                        .setContentTitle(title)
                        .setContentText(body)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(contentIntent)
                        .build()

                    runCatching {
                        NotificationManagerCompat.from(appContext).notify(notificationId, notification)
                    }
                }

                // Reschedule repeating reminder or prayers automatically
                if (channelId == NotificationChannels.PRAYERS) {
                    AlarmScheduler.schedulePrayerReminders(appContext, prefs)
                } else if (reminderId > 0L && ruleName != null && triggerMillis > 0L) {
                    val rule = runCatching { RepeatRule.valueOf(ruleName) }.getOrDefault(RepeatRule.NONE)
                    if (rule != RepeatRule.NONE) {
                        val next = AlarmScheduler.computeNextOccurrence(
                            triggerMillis,
                            rule,
                            System.currentTimeMillis() + 1_000L,
                        )
                        val db = AppDatabase.getInstance(appContext)
                        val existing = db.plannerDao().observeReminders().first()
                            .firstOrNull { it.id == reminderId }
                        if (existing != null && existing.isEnabled) {
                            val updated = existing.copy(triggerAtMillis = next)
                            db.plannerDao().updateReminder(updated)
                            AlarmScheduler.schedulePlannerReminder(appContext, updated)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
