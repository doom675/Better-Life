package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    const val STUDY_TIMER = "study_timer_channel"
    const val STUDY_ALERTS = "study_alerts_channel"
    const val REMINDERS = "reminders_channel"
    const val PRAYERS = "prayers_channel"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channels = listOf(
            NotificationChannel(
                STUDY_TIMER,
                "Study Timer",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Shows the running stopwatch or Pomodoro countdown"
                setShowBadge(false)
            },
            NotificationChannel(
                STUDY_ALERTS,
                "Study & Test Alerts",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Notifies when a Pomodoro ends or an upcoming test is due"
            },
            NotificationChannel(
                REMINDERS,
                "Planner Reminders",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "One-time and repeating reminders from Planner"
            },
            NotificationChannel(
                PRAYERS,
                "Prayer Times",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Daily prayer time reminders"
            },
        )
        manager.createNotificationChannels(channels)
    }
}
