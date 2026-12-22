package com.example

import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.PrayerName
import com.example.data.local.entity.RepeatRule
import com.example.data.local.entity.StudyTimerMode
import com.example.data.local.entity.TopicEntity
import com.example.data.local.entity.TopicStatus
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.data.local.entity.WorkoutSetLogEntity
import com.example.data.prefs.UserPreferences
import com.example.data.repository.FitnessRepository
import com.example.data.repository.LifeRepository
import com.example.data.repository.StudyRepository
import com.example.notifications.AlarmScheduler
import com.example.service.PomodoroPhase
import com.example.service.StudyTimerService
import com.example.service.StudyTimerState
import com.example.ui.screens.fitness.FitnessViewModel
import com.example.util.DateUtils
import com.example.util.PrayerTimeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class BetterLifeLogicTest {

    private fun withTimeZone(tzId: String, block: () -> Unit) {
        val original = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(tzId))
        try {
            block()
        } finally {
            TimeZone.setDefault(original)
        }
    }

    // ---- DateUtils ----

    @Test
    fun `epochDay round-trip holds in negative UTC and positive timezones`() {
        for (tz in listOf("America/Los_Angeles", "UTC", "Asia/Karachi", "Pacific/Auckland")) {
            withTimeZone(tz) {
                val cal = Calendar.getInstance().apply {
                    clear()
                    set(2026, Calendar.MARCH, 15, 23, 30, 0)
                }
                val epochDay = DateUtils.millisToEpochDay(cal.timeInMillis)
                val startMillis = DateUtils.epochDayToStartMillis(epochDay)
                val back = Calendar.getInstance().apply { timeInMillis = startMillis }

                assertEquals("tz=$tz year", 2026, back.get(Calendar.YEAR))
                assertEquals("tz=$tz month", Calendar.MARCH, back.get(Calendar.MONTH))
                assertEquals("tz=$tz day", 15, back.get(Calendar.DAY_OF_MONTH))
                assertEquals("tz=$tz hour", 0, back.get(Calendar.HOUR_OF_DAY))
                assertEquals("tz=$tz minute", 0, back.get(Calendar.MINUTE))
                assertEquals("tz=$tz round-trip", epochDay, DateUtils.millisToEpochDay(startMillis))
            }
        }
    }

    @Test
    fun `utc date picker helpers never shift date across timezones`() {
        for (tz in listOf("America/Los_Angeles", "America/New_York", "UTC", "Asia/Karachi", "Asia/Tokyo")) {
            withTimeZone(tz) {
                val utcPicked = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    clear()
                    set(2026, Calendar.DECEMBER, 25, 0, 0, 0)
                }.timeInMillis

                val epochDay = DateUtils.utcMillisToEpochDay(utcPicked)
                val backUtc = DateUtils.epochDayToUtcMillis(epochDay)
                assertEquals("tz=$tz utc round-trip", utcPicked, backUtc)

                val localStart = Calendar.getInstance().apply {
                    timeInMillis = DateUtils.epochDayToStartMillis(epochDay)
                }
                assertEquals("tz=$tz year", 2026, localStart.get(Calendar.YEAR))
                assertEquals("tz=$tz month", Calendar.DECEMBER, localStart.get(Calendar.MONTH))
                assertEquals("tz=$tz day", 25, localStart.get(Calendar.DAY_OF_MONTH))
            }
        }
    }

    @Test
    fun `epochDayAndMinutesToMillis stays accurate on DST transition days`() {
        withTimeZone("America/Los_Angeles") {
            // US DST spring-forward date: 2026-03-08 (2am skips to 3am)
            val cal = Calendar.getInstance().apply {
                clear()
                set(2026, Calendar.MARCH, 8, 12, 0, 0)
            }
            val epochDay = DateUtils.millisToEpochDay(cal.timeInMillis)
            val targetMillis = DateUtils.epochDayAndMinutesToMillis(epochDay, 9 * 60 + 30)
            val verify = Calendar.getInstance().apply { timeInMillis = targetMillis }

            assertEquals(2026, verify.get(Calendar.YEAR))
            assertEquals(Calendar.MARCH, verify.get(Calendar.MONTH))
            assertEquals(8, verify.get(Calendar.DAY_OF_MONTH))
            assertEquals(9, verify.get(Calendar.HOUR_OF_DAY))
            assertEquals(30, verify.get(Calendar.MINUTE))
        }
    }

    @Test
    fun `addDaysToDateKey handles leap year and DST boundaries`() {
        withTimeZone("America/New_York") {
            assertEquals("2024-02-29", DateUtils.addDaysToDateKey("2024-02-28", 1))
            assertEquals("2024-03-01", DateUtils.addDaysToDateKey("2024-02-29", 1))
            assertEquals("2026-03-09", DateUtils.addDaysToDateKey("2026-03-08", 1))
            assertEquals("2026-11-02", DateUtils.addDaysToDateKey("2026-11-01", 1))
            assertEquals("2025-12-31", DateUtils.addDaysToDateKey("2026-01-01", -1))
        }
    }

    @Test
    fun `formatMinutesOfDay handles midnight noon end-of-day and wrap-around`() {
        assertEquals("12:00 AM", DateUtils.formatMinutesOfDay(0))
        assertEquals("12:00 PM", DateUtils.formatMinutesOfDay(720))
        assertEquals("11:59 PM", DateUtils.formatMinutesOfDay(1439))
        assertEquals("12:00 AM", DateUtils.formatMinutesOfDay(1440))
        assertEquals("11:30 PM", DateUtils.formatMinutesOfDay(-30))
    }

    @Test
    fun `greetingForNow matches all time bands`() {
        fun millisForHour(h: Int): Long = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.MAY, 1, h, 15, 0)
        }.timeInMillis

        assertEquals("Good morning", DateUtils.greetingForNow(millisForHour(6)))
        assertEquals("Good afternoon", DateUtils.greetingForNow(millisForHour(13)))
        assertEquals("Good evening", DateUtils.greetingForNow(millisForHour(19)))
        assertEquals("Good night", DateUtils.greetingForNow(millisForHour(23)))
        assertEquals("Good night", DateUtils.greetingForNow(millisForHour(2)))
    }

    // ---- StudyRepository spaced repetition ----

    @Test
    fun `spaced repetition progresses 1 3 7 14 days and clamps at stage 4`() {
        val baseTime = 1_700_000_000_000L
        val t0 = TopicEntity(id = 1, subjectId = 1, title = "Derivatives", status = TopicStatus.NOT_STARTED.name)

        val t1 = StudyRepository.advanceRevision(t0, baseTime)
        assertEquals(1, t1.revisionStage)
        assertEquals(TopicStatus.REVISED.name, t1.status)
        assertEquals(baseTime + TimeUnit.DAYS.toMillis(1), t1.nextRevisionAt)

        val t2 = StudyRepository.advanceRevision(t1, baseTime)
        assertEquals(2, t2.revisionStage)
        assertEquals(baseTime + TimeUnit.DAYS.toMillis(3), t2.nextRevisionAt)

        val t3 = StudyRepository.advanceRevision(t2, baseTime)
        assertEquals(3, t3.revisionStage)
        assertEquals(baseTime + TimeUnit.DAYS.toMillis(7), t3.nextRevisionAt)

        val t4 = StudyRepository.advanceRevision(t3, baseTime)
        assertEquals(4, t4.revisionStage)
        assertEquals(baseTime + TimeUnit.DAYS.toMillis(14), t4.nextRevisionAt)

        val t5 = StudyRepository.advanceRevision(t4, baseTime)
        assertEquals(4, t5.revisionStage)
        assertEquals(baseTime + TimeUnit.DAYS.toMillis(14), t5.nextRevisionAt)

        assertEquals("1 day", StudyRepository.nextIntervalLabel(0))
        assertEquals("1 day", StudyRepository.nextIntervalLabel(1))
        assertEquals("3 days", StudyRepository.nextIntervalLabel(2))
        assertEquals("7 days", StudyRepository.nextIntervalLabel(3))
        assertEquals("14 days", StudyRepository.nextIntervalLabel(4))
    }

    // ---- FitnessRepository streaks & PRs ----

    @Test
    fun `workout streaks handle empty today yesterday duplicate and gaps`() {
        assertEquals(0 to 0, FitnessRepository.computeWorkoutStreaks(emptyList()))

        val today = DateUtils.todayDateKey()
        val d1 = DateUtils.addDaysToDateKey(today, -1)
        val d2 = DateUtils.addDaysToDateKey(today, -2)
        val d5 = DateUtils.addDaysToDateKey(today, -5)
        val d6 = DateUtils.addDaysToDateKey(today, -6)
        val d7 = DateUtils.addDaysToDateKey(today, -7)
        val d8 = DateUtils.addDaysToDateKey(today, -8)

        fun session(key: String) = WorkoutSessionEntity(
            planId = 1, planName = "A", startedAt = 1L, endedAt = 2L, dateKey = key
        )

        val (current, best) = FitnessRepository.computeWorkoutStreaks(
            listOf(session(today), session(today), session(d1), session(d2), session(d5), session(d6), session(d7), session(d8))
        )
        assertEquals(3, current)
        assertEquals(4, best)

        // Streak still alive if last workout was yesterday
        val (yesterdayCurrent, yesterdayBest) = FitnessRepository.computeWorkoutStreaks(
            listOf(session(d1), session(d2))
        )
        assertEquals(2, yesterdayCurrent)
        assertEquals(2, yesterdayBest)

        // Streak breaks after missing yesterday
        val (brokenCurrent, brokenBest) = FitnessRepository.computeWorkoutStreaks(
            listOf(session(d5), session(d6))
        )
        assertEquals(0, brokenCurrent)
        assertEquals(2, brokenBest)
    }

    @Test
    fun `personal records pick best weight then reps and ignore incomplete sets`() {
        val logs = listOf(
            WorkoutSetLogEntity(sessionId = 1, exerciseId = 10, exerciseName = "Push-up", setNumber = 1, repsOrSeconds = 15, weightKg = null, completed = true, completedAt = 100L),
            WorkoutSetLogEntity(sessionId = 2, exerciseId = 10, exerciseName = "Push-up", setNumber = 1, repsOrSeconds = 20, weightKg = null, completed = true, completedAt = 200L),
            WorkoutSetLogEntity(sessionId = 3, exerciseId = 10, exerciseName = "Push-up", setNumber = 1, repsOrSeconds = 50, weightKg = null, completed = false, completedAt = 300L),
            WorkoutSetLogEntity(sessionId = 1, exerciseId = 20, exerciseName = "Goblet Squat", setNumber = 1, repsOrSeconds = 12, weightKg = 12.0, completed = true, completedAt = 100L),
            WorkoutSetLogEntity(sessionId = 2, exerciseId = 20, exerciseName = "Goblet Squat", setNumber = 1, repsOrSeconds = 8, weightKg = 16.0, completed = true, completedAt = 200L),
        )
        val prs = FitnessRepository.computePersonalRecords(logs)
        assertEquals(2, prs.size)
        val squatPr = prs.first { it.exerciseName == "Goblet Squat" }
        assertEquals(16.0, squatPr.bestWeightKg!!, 0.001)
        assertEquals(8, squatPr.bestRepsOrSeconds)

        val pushupPr = prs.first { it.exerciseName == "Push-up" }
        assertEquals(20, pushupPr.bestRepsOrSeconds)
    }

    @Test
    fun `formatWeight formats integers and decimals cleanly`() {
        assertEquals("10", FitnessViewModel.formatWeight(10.0))
        assertEquals("12.5", FitnessViewModel.formatWeight(12.5))
    }

    // ---- LifeRepository sleep & habit streaks ----

    @Test
    fun `sleep duration handles overnight and same-day sleep`() {
        assertEquals(450, LifeRepository.computeSleepDurationMinutes(23 * 60 + 30, 7 * 60))
        assertEquals(450, LifeRepository.computeSleepDurationMinutes(1 * 60, 8 * 60 + 30))
        assertEquals(1440, LifeRepository.computeSleepDurationMinutes(0, 0))
        assertEquals(90, LifeRepository.computeSleepDurationMinutes(14 * 60, 15 * 60 + 30))
        assertEquals("7h 30m", LifeRepository.formatDurationHoursMinutes(450))
        assertEquals("8h", LifeRepository.formatDurationHoursMinutes(480))
    }

    @Test
    fun `habit streaks count consecutive days accurately`() {
        val today = DateUtils.todayDateKey()
        val y1 = DateUtils.addDaysToDateKey(today, -1)
        val y2 = DateUtils.addDaysToDateKey(today, -2)
        val logs = listOf(
            HabitLogEntity(habitId = 1, dateKey = today),
            HabitLogEntity(habitId = 1, dateKey = y1),
            HabitLogEntity(habitId = 1, dateKey = y2),
            HabitLogEntity(habitId = 2, dateKey = today),
        )
        assertEquals(3 to 3, LifeRepository.computeHabitStreak(1, logs))
        assertEquals(1 to 1, LifeRepository.computeHabitStreak(2, logs))
        assertEquals(0 to 0, LifeRepository.computeHabitStreak(99, logs))
    }

    // ---- PrayerTimeHelper offline Adhan calculations ----

    @Test
    fun `offline adhan returns ordered prayers and Hanafi Asr is later than Shafi`() {
        val date = Calendar.getInstance(TimeZone.getTimeZone("Asia/Karachi")).apply {
            clear()
            set(2026, Calendar.JUNE, 21, 12, 0, 0)
        }.time

        val hanafiPrefs = UserPreferences(
            prayerMethod = "KARACHI",
            prayerMadhab = "HANAFI",
            prayerLatitude = 24.8607,
            prayerLongitude = 67.0011,
        )
        val shafiPrefs = hanafiPrefs.copy(prayerMadhab = "SHAFI")

        val hanafiList = PrayerTimeHelper.calculateForDate(hanafiPrefs, date)
        val shafiList = PrayerTimeHelper.calculateForDate(shafiPrefs, date)

        assertEquals(5, hanafiList.size)
        assertEquals(
            listOf(PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA),
            hanafiList.map { it.prayer },
        )
        for (i in 0 until hanafiList.lastIndex) {
            assertTrue(
                "${hanafiList[i].prayer} should precede ${hanafiList[i + 1].prayer}",
                hanafiList[i].timeMillis < hanafiList[i + 1].timeMillis,
            )
        }

        val hanafiAsr = hanafiList.first { it.prayer == PrayerName.ASR }.timeMillis
        val shafiAsr = shafiList.first { it.prayer == PrayerName.ASR }.timeMillis
        assertTrue("Hanafi Asr must be later than Shafi Asr", hanafiAsr > shafiAsr)
    }

    @Test
    fun `findNextPrayer rolls over to tomorrow Fajr after Isha`() {
        val prefs = UserPreferences(
            prayerMethod = "KARACHI",
            prayerMadhab = "HANAFI",
            prayerLatitude = 24.8607,
            prayerLongitude = 67.0011,
        )
        val sampleDate = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.JUNE, 21, 12, 0, 0)
        }.time
        val ishaMillis = PrayerTimeHelper.calculateForDate(prefs, sampleDate)
            .first { it.prayer == PrayerName.ISHA }.timeMillis

        val next = PrayerTimeHelper.findNextPrayer(prefs, ishaMillis + 60_000L)
        assertEquals(PrayerName.FAJR, next.prayer)
        assertTrue(next.isTomorrow)
        assertTrue(next.timeMillis > ishaMillis)
    }

    @Test
    fun `formatCountdown formats hours and sub-hour minutes`() {
        assertEquals("2h 05m", PrayerTimeHelper.formatCountdown(7_500_000L, 0L))
        assertEquals("04m 09s", PrayerTimeHelper.formatCountdown(249_000L, 0L))
        assertEquals("00m 00s", PrayerTimeHelper.formatCountdown(0L, 50_000L))
    }

    // ---- AlarmScheduler repeat logic ----

    @Test
    fun `computeNextOccurrence skips weekends for WEEKDAYS and advances DAILY WEEKLY MONTHLY`() {
        // Friday 2026-05-01 09:00
        val fri = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.MAY, 1, 9, 0, 0)
        }.timeInMillis

        val nextWeekday = Calendar.getInstance().apply {
            timeInMillis = AlarmScheduler.computeNextOccurrence(fri, RepeatRule.WEEKDAYS, fri + 1000L)
        }
        assertEquals(Calendar.MONDAY, nextWeekday.get(Calendar.DAY_OF_WEEK))
        assertEquals(4, nextWeekday.get(Calendar.DAY_OF_MONTH))

        val nextDaily = Calendar.getInstance().apply {
            timeInMillis = AlarmScheduler.computeNextOccurrence(fri, RepeatRule.DAILY, fri + 1000L)
        }
        assertEquals(2, nextDaily.get(Calendar.DAY_OF_MONTH))

        val nextWeekly = Calendar.getInstance().apply {
            timeInMillis = AlarmScheduler.computeNextOccurrence(fri, RepeatRule.WEEKLY, fri + 1000L)
        }
        assertEquals(8, nextWeekly.get(Calendar.DAY_OF_MONTH))

        val nextMonthly = Calendar.getInstance().apply {
            timeInMillis = AlarmScheduler.computeNextOccurrence(fri, RepeatRule.MONTHLY, fri + 1000L)
        }
        assertEquals(Calendar.JUNE, nextMonthly.get(Calendar.MONTH))
        assertEquals(1, nextMonthly.get(Calendar.DAY_OF_MONTH))
    }

    // ---- StudyTimerService helpers ----

    @Test
    fun `study timer formatting and target calculation work cleanly`() {
        assertEquals("00:00", StudyTimerService.formatClock(0))
        assertEquals("25:00", StudyTimerService.formatClock(1500))
        assertEquals("1:02:03", StudyTimerService.formatClock(3723))
        assertEquals("45s", StudyTimerService.formatDurationShort(45))
        assertEquals("5m 10s", StudyTimerService.formatDurationShort(310))
        assertEquals("1h 15m", StudyTimerService.formatDurationShort(4500))

        assertEquals(1500, StudyTimerService.targetSecondsFor(PomodoroPhase.FOCUS, 25, 5, 15))
        assertEquals(300, StudyTimerService.targetSecondsFor(PomodoroPhase.SHORT_BREAK, 25, 5, 15))
        assertEquals(900, StudyTimerService.targetSecondsFor(PomodoroPhase.LONG_BREAK, 25, 5, 15))

        val pomoState = StudyTimerState(mode = StudyTimerMode.POMODORO, targetSeconds = 600, elapsedSeconds = 150)
        assertEquals(450, pomoState.displaySeconds)
        assertEquals(0.25f, pomoState.progressFraction, 0.001f)

        val swState = StudyTimerState(mode = StudyTimerMode.STOPWATCH, elapsedSeconds = 120)
        assertEquals(120, swState.displaySeconds)
        assertNotNull(swState.progressFraction)
        assertFalse(swState.isRunning)
    }
}
