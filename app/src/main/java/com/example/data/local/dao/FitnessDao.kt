package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ExerciseEntity
import com.example.data.local.entity.WorkoutPlanEntity
import com.example.data.local.entity.WorkoutPlanExerciseEntity
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.data.local.entity.WorkoutSetLogEntity
import com.example.data.local.entity.WorkoutWeekdayAssignmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FitnessDao {
    // Exercises
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE ASC")
    fun observeExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT COUNT(*) FROM exercises")
    fun observeExerciseCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Delete
    suspend fun deleteExercise(exercise: ExerciseEntity)

    // Workout plans
    @Query("SELECT * FROM workout_plans ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeWorkoutPlans(): Flow<List<WorkoutPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutPlan(plan: WorkoutPlanEntity): Long

    @Update
    suspend fun updateWorkoutPlan(plan: WorkoutPlanEntity)

    @Delete
    suspend fun deleteWorkoutPlan(plan: WorkoutPlanEntity)

    // Plan exercises
    @Query("SELECT * FROM workout_plan_exercises ORDER BY sortOrder ASC, id ASC")
    fun observeAllPlanExercises(): Flow<List<WorkoutPlanExerciseEntity>>

    @Query("SELECT * FROM workout_plan_exercises WHERE planId = :planId ORDER BY sortOrder ASC, id ASC")
    fun observePlanExercises(planId: Long): Flow<List<WorkoutPlanExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlanExercise(item: WorkoutPlanExerciseEntity): Long

    @Update
    suspend fun updatePlanExercise(item: WorkoutPlanExerciseEntity)

    @Update
    suspend fun updatePlanExercises(items: List<WorkoutPlanExerciseEntity>)

    @Delete
    suspend fun deletePlanExercise(item: WorkoutPlanExerciseEntity)

    // Weekday assignments
    @Query("SELECT * FROM workout_weekday_assignments ORDER BY dayOfWeek ASC")
    fun observeWeekdayAssignments(): Flow<List<WorkoutWeekdayAssignmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun assignPlanToWeekday(assignment: WorkoutWeekdayAssignmentEntity)

    @Query("DELETE FROM workout_weekday_assignments WHERE dayOfWeek = :dayOfWeek")
    suspend fun clearWeekdayAssignment(dayOfWeek: Int)

    // Sessions & set logs
    @Query("SELECT * FROM workout_sessions ORDER BY startedAt DESC")
    fun observeWorkoutSessions(): Flow<List<WorkoutSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSession(session: WorkoutSessionEntity): Long

    @Delete
    suspend fun deleteWorkoutSession(session: WorkoutSessionEntity)

    @Query("SELECT * FROM workout_set_logs ORDER BY completedAt DESC")
    fun observeAllSetLogs(): Flow<List<WorkoutSetLogEntity>>

    @Query("SELECT * FROM workout_set_logs WHERE sessionId = :sessionId ORDER BY id ASC")
    fun observeSetLogsForSession(sessionId: Long): Flow<List<WorkoutSetLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetLogs(logs: List<WorkoutSetLogEntity>)

    @Delete
    suspend fun deleteSetLog(log: WorkoutSetLogEntity)
}
