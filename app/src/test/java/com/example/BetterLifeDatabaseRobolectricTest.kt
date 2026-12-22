package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ExerciseEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.GoalTerm
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.PrayerName
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.RepeatRule
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskPriority
import com.example.data.local.entity.TestEntity
import com.example.data.local.entity.TimetableEntryEntity
import com.example.data.local.entity.TopicEntity
import com.example.data.local.entity.TopicStatus
import com.example.data.local.entity.WorkoutPlanEntity
import com.example.data.local.entity.WorkoutPlanExerciseEntity
import com.example.data.local.entity.WorkoutSetLogEntity
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.FitnessRepository
import com.example.data.repository.HomeDashboardData
import com.example.data.repository.LifeRepository
import com.example.data.repository.MilestoneItem
import com.example.data.repository.PlannerRepository
import com.example.data.repository.StudyRepository
import com.example.data.repository.SubtaskItem
import com.example.notifications.NotificationChannels
import com.example.ui.screens.home.HomeScreen
import com.example.ui.theme.BetterLifeTheme
import com.example.util.DateUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class BetterLifeDatabaseRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var prefsRepo: UserPreferencesRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefsRepo = UserPreferencesRepository(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ---- JSON Encoding / Decoding (uses org.json) ----

    @Test
    fun `subtask and milestone json encode decode handle valid and malformed payloads`() {
        val subtasks = listOf(SubtaskItem("Read Ch 1", false), SubtaskItem("Solve problems", true))
        val encodedSub = PlannerRepository.encodeSubtasks(subtasks)
        assertEquals(subtasks, PlannerRepository.decodeSubtasks(encodedSub))
        assertTrue(PlannerRepository.decodeSubtasks("not-json").isEmpty())
        assertTrue(PlannerRepository.decodeSubtasks("[{\"title\":\"  \"}]").isEmpty())

        val milestones = listOf(MilestoneItem("Draft outline", true), MilestoneItem("Final submission", false))
        val encodedMilestones = LifeRepository.encodeMilestones(milestones)
        assertEquals(milestones, LifeRepository.decodeMilestones(encodedMilestones))
        assertTrue(LifeRepository.decodeMilestones("{").isEmpty())
    }

    // ---- Study CRUD & Cascade ----

    @Test
    fun `study module supports crud spaced repetition and cascade delete`() = runTest {
        val repo = StudyRepository(db.studyDao())
        val subjectId = repo.saveSubject(SubjectEntity(name = "Calculus II", teacher = "Dr. Khan", colorHex = "#15803D"))
        val topicId = repo.saveTopic(TopicEntity(subjectId = subjectId, title = "Integration by Parts"))

        val savedTopic = repo.topics.first().first { it.id == topicId }
        repo.updateTopicStatus(savedTopic, TopicStatus.LEARNING)
        val learning = repo.topics.first().first { it.id == topicId }
        assertEquals(TopicStatus.LEARNING.name, learning.status)
        assertNotNull(learning.nextRevisionAt)

        repo.markTopicRevisedNow(learning)
        val revised = repo.topics.first().first { it.id == topicId }
        assertEquals(TopicStatus.REVISED.name, revised.status)
        assertEquals(1, revised.revisionStage)

        val subject = repo.subjects.first().first { it.id == subjectId }
        repo.deleteSubject(subject)
        assertTrue("Topics must cascade-delete with subject", repo.topics.first().isEmpty())
    }

    // ---- Fitness CRUD & Reordering ----

    @Test
    fun `fitness module supports plans reordering weekday assignment and workout logging`() = runTest {
        val repo = FitnessRepository(db.fitnessDao())
        val pushupId = repo.saveExercise(ExerciseEntity(name = "Push-up", muscleGroup = "Chest", trackingType = "REPS"))
        val plankId = repo.saveExercise(ExerciseEntity(name = "Plank", muscleGroup = "Core", trackingType = "TIME"))
        val planId = repo.savePlan(WorkoutPlanEntity(name = "Workout A"))

        val pe1 = repo.savePlanExercise(WorkoutPlanExerciseEntity(planId = planId, exerciseId = pushupId, targetSets = 3, targetRepsOrSeconds = 12, restSeconds = 60, sortOrder = 0))
        val pe2 = repo.savePlanExercise(WorkoutPlanExerciseEntity(planId = planId, exerciseId = plankId, targetSets = 2, targetRepsOrSeconds = 45, restSeconds = 45, sortOrder = 1))

        val initialOrder = repo.planExercises.first().sortedBy { it.sortOrder }
        assertEquals(listOf(pe1, pe2), initialOrder.map { it.id })

        repo.reorderPlanExercises(initialOrder.reversed())
        val reordered = repo.planExercises.first().sortedBy { it.sortOrder }
        assertEquals(listOf(pe2, pe1), reordered.map { it.id })

        repo.assignPlanToWeekday(1, planId)
        assertEquals(planId, repo.weekdayAssignments.first().first { it.dayOfWeek == 1 }.planId)

        repo.saveCompletedWorkout(
            planId = planId,
            planName = "Workout A",
            startedAt = System.currentTimeMillis() - 600_000L,
            notes = "Felt strong",
            setLogs = listOf(
                WorkoutSetLogEntity(sessionId = 0L, exerciseId = pushupId, exerciseName = "Push-up", setNumber = 1, repsOrSeconds = 15, weightKg = null, completed = true),
            ),
        )
        assertEquals(1, repo.sessions.first().size)
        assertEquals(1, repo.setLogs.first().size)
    }

    // ---- Planner repeating task auto-advance ----

    @Test
    fun `completing a repeating task creates next occurrence with reset subtasks`() = runTest {
        val repo = PlannerRepository(db.plannerDao())
        val today = DateUtils.todayEpochDay()
        val taskId = repo.saveTask(
            TaskEntity(
                title = "Review flashcards",
                dueDateEpochDay = today,
                priority = TaskPriority.HIGH.name,
                category = "Study",
                subtasksJson = PlannerRepository.encodeSubtasks(listOf(SubtaskItem("Deck A", true))),
                repeatRule = RepeatRule.DAILY.name,
            )
        )
        val saved = repo.tasks.first().first { it.id == taskId }
        repo.toggleTaskCompleted(saved)

        val all = repo.tasks.first()
        assertEquals(2, all.size)
        val completed = all.first { it.id == taskId }
        val next = all.first { it.id != taskId }
        assertTrue(completed.isCompleted)
        assertFalse(next.isCompleted)
        assertEquals(today + 1, next.dueDateEpochDay)
        assertFalse(PlannerRepository.decodeSubtasks(next.subtasksJson).first().done)
    }

    // ---- Life CRUD ----

    @Test
    fun `life module tracks goals habits sleep water and prayers`() = runTest {
        val repo = LifeRepository(db.lifeDao())
        val todayKey = DateUtils.todayDateKey()

        val goalId = repo.saveGoal(
            GoalEntity(
                title = "Ace finals",
                term = GoalTerm.SHORT.name,
                milestonesJson = LifeRepository.encodeMilestones(listOf(MilestoneItem("Past papers", false))),
            )
        )
        repo.toggleMilestone(repo.goals.first().first { it.id == goalId }, 0)
        assertTrue(LifeRepository.decodeMilestones(repo.goals.first().first().milestonesJson).first().done)

        val habitId = repo.saveHabit(HabitEntity(name = "Read 20 pages"))
        repo.toggleHabitForDate(habitId, todayKey, false)
        assertEquals(1, repo.habitLogs.first().size)
        repo.toggleHabitForDate(habitId, todayKey, true)
        assertTrue(repo.habitLogs.first().isEmpty())

        repo.saveSleepLog(todayKey, 23 * 60, 7 * 60, "Restful")
        assertEquals(480, repo.sleepLogs.first().first().durationMinutes)

        repo.addWater(250, todayKey)
        repo.addWater(500, todayKey)
        assertEquals(750, db.lifeDao().observeWaterTotalForDate(todayKey).first())

        repo.togglePrayer(todayKey, PrayerName.FAJR, false)
        assertEquals(1, repo.prayerLogs.first().size)
    }

    // ---- DataStore defaults & Backup atomic round-trip ----

    @Test
    fun `preferences default to Karachi Hanafi and backup round-trip is atomic`() = runTest {
        // Verify Karachi / Hanafi defaults
        val defaults = prefsRepo.userPreferences.first()
        assertEquals("KARACHI", defaults.prayerMethod)
        assertEquals("HANAFI", defaults.prayerMadhab)

        // Populate representative rows across all 4 modules
        db.studyDao().insertSubject(SubjectEntity(id = 1, name = "Physics", teacher = "Prof. Ali"))
        db.studyDao().insertStudySession(StudySessionEntity(id = 1, subjectId = 1, subjectNameSnapshot = "Physics", mode = "POMODORO", durationSeconds = 1500, startedAt = 1L, endedAt = 1501L, dateKey = DateUtils.todayDateKey()))
        db.studyDao().insertTest(TestEntity(id = 1, subjectId = 1, subjectNameSnapshot = "Physics", title = "Midterm", dateEpochDay = DateUtils.todayEpochDay() + 3))
        db.plannerDao().insertTimetableEntry(TimetableEntryEntity(id = 1, dayOfWeek = 1, subject = "Physics", room = "B-201", startMinutes = 540, endMinutes = 600))
        db.plannerDao().insertReminder(ReminderEntity(id = 1, title = "Submit lab", triggerAtMillis = System.currentTimeMillis() + 60_000L))
        prefsRepo.setUserName("Amina")
        prefsRepo.setThemeMode(ThemeMode.DARK)
        prefsRepo.setWaterTargetMl(3000)

        val (json, exportedCount) = BackupManager.exportToJson(db, prefsRepo).getOrThrow()
        assertEquals(5, exportedCount)

        // Corrupt backup must FAIL and MUST NOT wipe existing DB rows
        val corruptResult = BackupManager.restoreFromJson("{broken json", db, prefsRepo)
        assertTrue(corruptResult.isFailure)
        assertEquals("Physics must survive corrupt restore", 1, db.studyDao().observeSubjects().first().size)

        // Missing version must FAIL and MUST NOT wipe existing DB rows
        val invalidVersion = BackupManager.restoreFromJson("""{"subjects":[]}""", db, prefsRepo)
        assertTrue(invalidVersion.isFailure)
        assertEquals(1, db.studyDao().observeSubjects().first().size)

        // Wipe and restore validly
        db.clearAllTables()
        prefsRepo.setUserName("")
        prefsRepo.setThemeMode(ThemeMode.LIGHT)
        assertTrue(db.studyDao().observeSubjects().first().isEmpty())

        val restoredCount = BackupManager.restoreFromJson(json, db, prefsRepo).getOrThrow()
        assertEquals(exportedCount, restoredCount)
        assertEquals("Physics", db.studyDao().observeSubjects().first().first().name)
        assertEquals("Amina", prefsRepo.userPreferences.first().userName)
        assertEquals(ThemeMode.DARK, prefsRepo.userPreferences.first().themeMode)
        assertEquals(3000, prefsRepo.userPreferences.first().waterTargetMl)
    }

    // ---- Notification Channels ----

    @Test
    fun `notification channels are registered cleanly`() {
        NotificationChannels.ensureCreated(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertNotNull(manager.getNotificationChannel(NotificationChannels.STUDY_TIMER))
        assertNotNull(manager.getNotificationChannel(NotificationChannels.STUDY_ALERTS))
        assertNotNull(manager.getNotificationChannel(NotificationChannels.REMINDERS))
        assertNotNull(manager.getNotificationChannel(NotificationChannels.PRAYERS))
    }

    // ---- Compose UI Smoke Test ----

    @Test
    fun `home screen renders greeting quick add water and opens quick add sheet`() {
        var addedWater = 0
        composeRule.setContent {
            BetterLifeTheme(darkTheme = false) {
                HomeScreen(
                    preferences = UserPreferences(userName = "Sara", waterTargetMl = 2500),
                    dashboard = HomeDashboardData(todayWaterMl = 500, prayersDoneToday = 2),
                    onNavigateToTab = {},
                    onOpenSettings = {},
                    onToggleTheme = {},
                    onQuickAddWater = { addedWater += it },
                    onQuickToggleTask = {},
                    onQuickAddTask = {},
                    onQuickAddReminder = {},
                    onQuickAddTest = {},
                )
            }
        }

        composeRule.onNodeWithText("500 / 2500 ml").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_add_water_250").performScrollTo().performClick()
        assertEquals(250, addedWater)

        composeRule.onNodeWithTag("home_quick_add_fab").performClick()
        composeRule.onNodeWithTag("quick_add_task").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_reminder").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_test").assertIsDisplayed()
    }
}
