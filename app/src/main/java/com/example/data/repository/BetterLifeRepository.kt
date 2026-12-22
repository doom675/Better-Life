package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.dao.FitnessDao
import com.example.data.local.dao.LifeDao
import com.example.data.local.dao.PlannerDao
import com.example.data.local.dao.StudyDao
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TestEntity
import com.example.data.local.entity.TimetableEntryEntity
import com.example.data.local.entity.WorkoutPlanEntity
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.util.Calendar

data class HomeDashboardData(
    val nextClass: TimetableEntryEntity? = null,
    val todayWorkout: WorkoutPlanEntity? = null,
    val todayWorkoutExerciseCount: Int = 0,
    val pendingTasks: List<TaskEntity> = emptyList(),
    val todayWaterMl: Int = 0,
    val upcomingTest: TestEntity? = null,
    val workoutStreak: Int = 0,
    val bestHabitStreak: Int = 0,
    val prayersDoneToday: Int = 0,
    val subjectCount: Int = 0,
    val dueRevisionsCount: Int = 0,
)

class BetterLifeRepository(
    val database: AppDatabase,
) {
    val studyDao: StudyDao = database.studyDao()
    val fitnessDao: FitnessDao = database.fitnessDao()
    val plannerDao: PlannerDao = database.plannerDao()
    val lifeDao: LifeDao = database.lifeDao()

    fun observeHomeDashboard(): Flow<HomeDashboardData> {
        val todayKey = DateUtils.todayDateKey()
        val todayDayOfWeek = DateUtils.todayDayOfWeek()
        val todayEpochDay = DateUtils.todayEpochDay()

        val studyFlow = combine(
            studyDao.observeSubjectCount(),
            studyDao.observeUpcomingTests(todayEpochDay),
            studyDao.observeAllTopics(),
        ) { subjectCount, upcomingTests, topics ->
            val now = System.currentTimeMillis()
            Triple(
                subjectCount,
                upcomingTests.firstOrNull(),
                topics.count { it.nextRevisionAt != null && it.nextRevisionAt <= now },
            )
        }

        val fitnessFlow = combine(
            fitnessDao.observeWorkoutPlans(),
            fitnessDao.observeAllPlanExercises(),
            fitnessDao.observeWeekdayAssignments(),
            fitnessDao.observeWorkoutSessions(),
        ) { plans, planExercises, assignments, sessions ->
            val todayAssignment = assignments.firstOrNull { it.dayOfWeek == todayDayOfWeek }
            val todayPlan = todayAssignment?.let { a -> plans.firstOrNull { it.id == a.planId } }
            val count = todayPlan?.let { p -> planExercises.count { it.planId == p.id } } ?: 0
            val streak = FitnessRepository.computeWorkoutStreaks(sessions).first
            Triple(todayPlan, count, streak)
        }

        val plannerFlow = combine(
            plannerDao.observeTimetableForDay(todayDayOfWeek),
            plannerDao.observeTasks(),
        ) { todayClasses, tasks ->
            val cal = Calendar.getInstance()
            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val nextClass = todayClasses.firstOrNull { it.endMinutes > nowMinutes }
            val pending = tasks.filter { !it.isCompleted }
            nextClass to pending
        }

        val lifeFlow = combine(
            lifeDao.observeWaterTotalForDate(todayKey),
            lifeDao.observeHabits(),
            lifeDao.observeHabitLogs(),
            lifeDao.observePrayerLogs(),
        ) { waterMl, habits, habitLogs, prayerLogs ->
            val bestHabit = habits.maxOfOrNull { h ->
                LifeRepository.computeHabitStreak(h.id, habitLogs).first
            } ?: 0
            val prayersDone = prayerLogs.count { it.dateKey == todayKey }
            Triple(waterMl, bestHabit, prayersDone)
        }

        return combine(studyFlow, fitnessFlow, plannerFlow, lifeFlow) { study, fitness, planner, life ->
            HomeDashboardData(
                nextClass = planner.first,
                todayWorkout = fitness.first,
                todayWorkoutExerciseCount = fitness.second,
                pendingTasks = planner.second,
                todayWaterMl = life.first,
                upcomingTest = study.second,
                workoutStreak = fitness.third,
                bestHabitStreak = life.second,
                prayersDoneToday = life.third,
                subjectCount = study.first,
                dueRevisionsCount = study.third,
            )
        }
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        database.clearAllTables()
    }
}
