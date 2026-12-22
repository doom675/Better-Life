package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.FitnessDao
import com.example.data.local.dao.LifeDao
import com.example.data.local.dao.PlannerDao
import com.example.data.local.dao.StudyDao
import com.example.data.local.entity.ExerciseEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.PrayerLogEntity
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.SleepLogEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TestEntity
import com.example.data.local.entity.TimetableEntryEntity
import com.example.data.local.entity.TopicEntity
import com.example.data.local.entity.WaterLogEntity
import com.example.data.local.entity.WorkoutPlanEntity
import com.example.data.local.entity.WorkoutPlanExerciseEntity
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.data.local.entity.WorkoutSetLogEntity
import com.example.data.local.entity.WorkoutWeekdayAssignmentEntity

@Database(
    entities = [
        // Study
        SubjectEntity::class,
        TopicEntity::class,
        StudySessionEntity::class,
        TestEntity::class,
        // Fitness
        ExerciseEntity::class,
        WorkoutPlanEntity::class,
        WorkoutPlanExerciseEntity::class,
        WorkoutWeekdayAssignmentEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetLogEntity::class,
        // Planner
        TimetableEntryEntity::class,
        TaskEntity::class,
        ReminderEntity::class,
        // Life
        GoalEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        SleepLogEntity::class,
        WaterLogEntity::class,
        PrayerLogEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao
    abstract fun fitnessDao(): FitnessDao
    abstract fun plannerDao(): PlannerDao
    abstract fun lifeDao(): LifeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "better_life.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
