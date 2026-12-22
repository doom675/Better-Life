package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.RepeatRule
import com.example.data.local.entity.TestEntity
import com.example.util.DateUtils
import java.util.Calendar

object AlarmScheduler {
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_REPEAT_RULE = "extra_repeat_rule"
    const val EXTRA_TRIGGER_MILLIS = "extra_trigger_millis"

    private const val TEST_REQUEST_CODE_BASE = 20_000
    private const val REMINDER_REQUEST_CODE_BASE = 40_000
    private const val PRAYER_REQUEST_CODE_BASE = 60_000
    private const val REQUEST_CODE_BUCKET_SIZE = 10_000L

    private fun testRequestCode(testId: Long): Int =
        TEST_REQUEST_CODE_BASE + (testId.coerceAtLeast(0L) % REQUEST_CODE_BUCKET_SIZE).toInt()

    private fun reminderRequestCode(reminderId: Long): Int =
        REMINDER_REQUEST_CODE_BASE + (reminderId.coerceAtLeast(0L) % REQUEST_CODE_BUCKET_SIZE).toInt()

    fun schedulePrayerReminders(
        context: Context,
        prefs: com.example.data.prefs.UserPreferences,
    ) {
        cancelPrayerReminders(context)
        if (!prefs.prayerNotificationsEnabled) return
        val now = System.currentTimeMillis()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val todayPrayers = com.example.util.PrayerTimeHelper.calculateForDate(prefs, java.util.Date(now))
        val tomorrowCal = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrowPrayers = com.example.util.PrayerTimeHelper.calculateForDate(prefs, tomorrowCal.time)

        todayPrayers.forEachIndexed { idx, entry ->
            val target = if (entry.timeMillis > now) entry else tomorrowPrayers[idx]
            val reqCode = PRAYER_REQUEST_CODE_BASE + idx
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra(EXTRA_TITLE, "Time for ${target.prayer.displayName}")
                putExtra(EXTRA_BODY, "${target.formattedTime} · ${prefs.prayerCityName}")
                putExtra(EXTRA_CHANNEL_ID, NotificationChannels.PRAYERS)
                putExtra(EXTRA_NOTIFICATION_ID, reqCode)
                putExtra(EXTRA_REPEAT_RULE, RepeatRule.DAILY.name)
                putExtra(EXTRA_TRIGGER_MILLIS, target.timeMillis)
                putExtra(EXTRA_REMINDER_ID, -(idx + 1).toLong())
            }
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            setAlarmCompat(alarmManager, target.timeMillis, pi)
        }
    }

    fun cancelPrayerReminders(context: Context) {
        for (idx in 0..4) {
            cancelPending(context, PRAYER_REQUEST_CODE_BASE + idx)
        }
    }

    fun scheduleTestReminder(context: Context, test: TestEntity) {
        cancelTestReminder(context, test.id)
        if (!test.reminderEnabled) return

        val triggerMillis = DateUtils.epochDayAndMinutesToMillis(test.dateEpochDay, test.timeMinutes) -
            (test.reminderLeadMinutes * 60_000L)

        if (triggerMillis <= System.currentTimeMillis()) return

        val reqCode = testRequestCode(test.id)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, "Upcoming test: ${test.title}")
            val subjectPart = if (test.subjectNameSnapshot.isNotBlank()) "${test.subjectNameSnapshot} · " else ""
            putExtra(
                EXTRA_BODY,
                "${subjectPart}Starts at ${DateUtils.formatMinutesOfDay(test.timeMinutes)}",
            )
            putExtra(EXTRA_CHANNEL_ID, NotificationChannels.STUDY_ALERTS)
            putExtra(EXTRA_NOTIFICATION_ID, reqCode)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        setAlarmCompat(alarmManager, triggerMillis, pendingIntent)
    }

    fun cancelTestReminder(context: Context, testId: Long) {
        cancelPending(context, testRequestCode(testId))
    }

    fun schedulePlannerReminder(context: Context, reminder: ReminderEntity) {
        cancelPlannerReminder(context, reminder.id)
        if (!reminder.isEnabled) return

        val rule = runCatching { RepeatRule.valueOf(reminder.repeatRule) }.getOrDefault(RepeatRule.NONE)
        val now = System.currentTimeMillis()
        var triggerMillis = reminder.triggerAtMillis

        if (triggerMillis <= now) {
            if (rule == RepeatRule.NONE) return
            triggerMillis = computeNextOccurrence(triggerMillis, rule, now)
        }

        val reqCode = reminderRequestCode(reminder.id)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_BODY, reminder.notes.ifBlank { "Scheduled reminder" })
            putExtra(EXTRA_CHANNEL_ID, NotificationChannels.REMINDERS)
            putExtra(EXTRA_NOTIFICATION_ID, reqCode)
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_REPEAT_RULE, rule.name)
            putExtra(EXTRA_TRIGGER_MILLIS, triggerMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        setAlarmCompat(alarmManager, triggerMillis, pendingIntent)
    }

    fun cancelPlannerReminder(context: Context, reminderId: Long) {
        cancelPending(context, reminderRequestCode(reminderId))
    }

    fun computeNextOccurrence(baseMillis: Long, rule: RepeatRule, afterMillis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = baseMillis }
        var guard = 0
        while (cal.timeInMillis <= afterMillis && guard < 400) {
            guard++
            when (rule) {
                RepeatRule.NONE -> return cal.timeInMillis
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
            }
        }
        return cal.timeInMillis
    }

    private fun cancelPending(context: Context, requestCode: Int) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun setAlarmCompat(
        alarmManager: AlarmManager,
        triggerMillis: Long,
        pendingIntent: PendingIntent,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent,
                )
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent,
            )
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
    }
}
