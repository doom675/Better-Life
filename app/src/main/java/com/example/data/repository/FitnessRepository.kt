package com.example.data.repository

import com.example.data.local.dao.FitnessDao
import com.example.data.local.entity.ExerciseEntity
import com.example.data.local.entity.WorkoutPlanEntity
import com.example.data.local.entity.WorkoutPlanExerciseEntity
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.data.local.entity.WorkoutSetLogEntity
import com.example.data.local.entity.WorkoutWeekdayAssignmentEntity
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow

data class ExercisePR(
    val exerciseId: Long?,
    val exerciseName: String,
    val bestRepsOrSeconds: Int,
    val bestWeightKg: Double?,
    val bestDateMillis: Long,
)

class FitnessRepository(private val fitnessDao: FitnessDao) {

    val exercises: Flow<List<ExerciseEntity>> = fitnessDao.observeExercises()
    val plans: Flow<List<WorkoutPlanEntity>> = fitnessDao.observeWorkoutPlans()
    val planExercises: Flow<List<WorkoutPlanExerciseEntity>> = fitnessDao.observeAllPlanExercises()
    val weekdayAssignments: Flow<List<WorkoutWeekdayAssignmentEntity>> = fitnessDao.observeWeekdayAssignments()
    val sessions: Flow<List<WorkoutSessionEntity>> = fitnessDao.observeWorkoutSessions()
    val setLogs: Flow<List<WorkoutSetLogEntity>> = fitnessDao.observeAllSetLogs()

    suspend fun saveExercise(exercise: ExerciseEntity): Long {
        return if (exercise.id == 0L) {
            fitnessDao.insertExercise(exercise)
        } else {
            fitnessDao.updateExercise(exercise)
            exercise.id
        }
    }

    suspend fun deleteExercise(exercise: ExerciseEntity) = fitnessDao.deleteExercise(exercise)

    suspend fun savePlan(plan: WorkoutPlanEntity): Long {
        return if (plan.id == 0L) {
            fitnessDao.insertWorkoutPlan(plan)
        } else {
            fitnessDao.updateWorkoutPlan(plan)
            plan.id
        }
    }

    suspend fun deletePlan(plan: WorkoutPlanEntity) = fitnessDao.deleteWorkoutPlan(plan)

    suspend fun savePlanExercise(item: WorkoutPlanExerciseEntity): Long {
        return if (item.id == 0L) {
            fitnessDao.insertPlanExercise(item)
        } else {
            fitnessDao.updatePlanExercise(item)
            item.id
        }
    }

    suspend fun deletePlanExercise(item: WorkoutPlanExerciseEntity) = fitnessDao.deletePlanExercise(item)

    suspend fun reorderPlanExercises(reordered: List<WorkoutPlanExerciseEntity>) {
        val updated = reordered.mapIndexed { index, item -> item.copy(sortOrder = index) }
        fitnessDao.updatePlanExercises(updated)
    }

    suspend fun assignPlanToWeekday(dayOfWeek: Int, planId: Long?) {
        if (planId == null) {
            fitnessDao.clearWeekdayAssignment(dayOfWeek)
        } else {
            fitnessDao.assignPlanToWeekday(
                WorkoutWeekdayAssignmentEntity(dayOfWeek = dayOfWeek, planId = planId)
            )
        }
    }

    suspend fun saveCompletedWorkout(
        planId: Long?,
        planName: String,
        startedAt: Long,
        notes: String,
        setLogs: List<WorkoutSetLogEntity>,
    ) {
        val endedAt = System.currentTimeMillis()
        val sessionId = fitnessDao.insertWorkoutSession(
            WorkoutSessionEntity(
                planId = planId,
                planName = planName,
                startedAt = startedAt,
                endedAt = endedAt,
                dateKey = DateUtils.formatDateKey(endedAt),
                notes = notes,
            )
        )
        val linkedLogs = setLogs.map { it.copy(sessionId = sessionId) }
        if (linkedLogs.isNotEmpty()) {
            fitnessDao.insertSetLogs(linkedLogs)
        }
    }

    suspend fun deleteSession(session: WorkoutSessionEntity) = fitnessDao.deleteWorkoutSession(session)

    companion object {
        val MUSCLE_GROUPS = listOf(
            "Chest",
            "Back",
            "Shoulders",
            "Arms",
            "Legs",
            "Core",
            "Full Body",
            "Cardio",
        )

        fun computeWorkoutStreaks(sessions: List<WorkoutSessionEntity>): Pair<Int, Int> {
            val dateKeys = sessions.map { it.dateKey }.toSet()
            if (dateKeys.isEmpty()) return 0 to 0

            val today = DateUtils.todayDateKey()
            val yesterday = DateUtils.addDaysToDateKey(today, -1)

            var currentStreak = 0
            var cursor = when {
                today in dateKeys -> today
                yesterday in dateKeys -> yesterday
                else -> null
            }
            while (cursor != null && cursor in dateKeys) {
                currentStreak++
                cursor = DateUtils.addDaysToDateKey(cursor, -1)
            }

            val sortedKeys = dateKeys.sorted()
            var bestStreak = 0
            var run = 0
            var prev: String? = null
            for (key in sortedKeys) {
                if (prev != null && DateUtils.addDaysToDateKey(prev, 1) == key) {
                    run++
                } else {
                    run = 1
                }
                if (run > bestStreak) bestStreak = run
                prev = key
            }
            return currentStreak to bestStreak
        }

        fun computePersonalRecords(logs: List<WorkoutSetLogEntity>): List<ExercisePR> {
            return logs
                .filter { it.completed }
                .groupBy { it.exerciseId ?: -it.exerciseName.hashCode().toLong() }
                .values
                .mapNotNull { group ->
                    val best = group.maxWithOrNull(
                        compareBy<WorkoutSetLogEntity> { it.weightKg ?: 0.0 }
                            .thenBy { it.repsOrSeconds }
                    ) ?: return@mapNotNull null
                    ExercisePR(
                        exerciseId = best.exerciseId,
                        exerciseName = best.exerciseName,
                        bestRepsOrSeconds = best.repsOrSeconds,
                        bestWeightKg = best.weightKg,
                        bestDateMillis = best.completedAt,
                    )
                }
                .sortedBy { it.exerciseName.lowercase() }
        }
    }
}
