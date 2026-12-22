package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object DateUtils {
    private const val DATE_KEY_PATTERN = "yyyy-MM-dd"
    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")

    fun todayDateKey(): String = formatDateKey(System.currentTimeMillis())

    fun formatDateKey(millis: Long): String {
        return SimpleDateFormat(DATE_KEY_PATTERN, Locale.US).format(Date(millis))
    }

    fun formatDisplayDate(millis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        return SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(millis))
    }

    fun formatEpochDay(epochDay: Long): String {
        val millis = epochDayToStartMillis(epochDay)
        return SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(millis))
    }

    fun todayEpochDay(): Long = millisToEpochDay(System.currentTimeMillis())

    /**
     * Converts a local timestamp to a timezone-safe integer epoch day representing
     * the local calendar date (year, month, day).
     */
    fun millisToEpochDay(millis: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = millis }
        val year = local.get(Calendar.YEAR)
        val month = local.get(Calendar.MONTH)
        val day = local.get(Calendar.DAY_OF_MONTH)
        return ymdToEpochDay(year, month, day)
    }

    /**
     * Converts a UTC midnight timestamp (such as Material 3 DatePicker.selectedDateMillis)
     * directly to the matching integer epoch day without shifting dates across timezones.
     */
    fun utcMillisToEpochDay(utcMillis: Long): Long {
        val utc = Calendar.getInstance(UTC).apply { timeInMillis = utcMillis }
        return ymdToEpochDay(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
        )
    }

    /**
     * Converts an integer epoch day to UTC midnight millis (ideal for Material 3 DatePicker).
     */
    fun epochDayToUtcMillis(epochDay: Long): Long {
        val (year, month, day) = epochDayToYmd(epochDay)
        return Calendar.getInstance(UTC).apply {
            clear()
            set(year, month, day, 0, 0, 0)
        }.timeInMillis
    }

    /**
     * Converts an integer epoch day to local timezone start-of-day (00:00:00.000).
     */
    fun epochDayToStartMillis(epochDay: Long): Long {
        val (year, month, day) = epochDayToYmd(epochDay)
        return Calendar.getInstance().apply {
            clear()
            set(year, month, day, 0, 0, 0)
        }.timeInMillis
    }

    /**
     * Converts an integer epoch day and local minute-of-day (0..1439) to a DST-safe local timestamp.
     */
    fun epochDayAndMinutesToMillis(epochDay: Long, minutesOfDay: Int): Long {
        val (year, month, day) = epochDayToYmd(epochDay)
        val clamped = minutesOfDay.coerceIn(0, 1439)
        return Calendar.getInstance().apply {
            clear()
            set(year, month, day, clamped / 60, clamped % 60, 0)
        }.timeInMillis
    }

    private fun ymdToEpochDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utcMillis = Calendar.getInstance(UTC).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, 12, 0, 0)
        }.timeInMillis
        return TimeUnit.MILLISECONDS.toDays(utcMillis)
    }

    private fun epochDayToYmd(epochDay: Long): Triple<Int, Int, Int> {
        val utc = Calendar.getInstance(UTC).apply {
            timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
        }
        return Triple(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
        )
    }

    /** Returns 1 = Monday .. 7 = Sunday */
    fun todayDayOfWeek(): Int {
        val cal = Calendar.getInstance()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun dayOfWeekShortName(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        6 -> "Sat"
        7 -> "Sun"
        else -> ""
    }

    fun dayOfWeekFullName(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        6 -> "Saturday"
        7 -> "Sunday"
        else -> ""
    }

    fun formatMinutesOfDay(minutes: Int): String {
        val clamped = ((minutes % 1440) + 1440) % 1440
        val hour24 = clamped / 60
        val min = clamped % 60
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", hour12, min, amPm)
    }

    fun greetingForNow(millis: Long = System.currentTimeMillis()): String {
        val hour = Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Good night"
        }
    }

    fun addDaysToDateKey(dateKey: String, days: Int): String {
        val sdf = SimpleDateFormat(DATE_KEY_PATTERN, Locale.US)
        val parsed = runCatching { sdf.parse(dateKey) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 12)
            add(Calendar.DAY_OF_YEAR, days)
        }
        return sdf.format(cal.time)
    }
}
