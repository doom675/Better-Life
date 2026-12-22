package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.PrayerLogEntity
import com.example.data.local.entity.SleepLogEntity
import com.example.data.local.entity.WaterLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeDao {
    // Goals
    @Query("SELECT * FROM goals ORDER BY createdAt DESC")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity): Long

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)

    // Habits
    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("SELECT * FROM habit_logs ORDER BY dateKey DESC")
    fun observeHabitLogs(): Flow<List<HabitLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateKey = :dateKey")
    suspend fun deleteHabitLog(habitId: Long, dateKey: String)

    // Sleep
    @Query("SELECT * FROM sleep_logs ORDER BY dateKey DESC")
    fun observeSleepLogs(): Flow<List<SleepLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSleepLog(log: SleepLogEntity)

    @Delete
    suspend fun deleteSleepLog(log: SleepLogEntity)

    // Water
    @Query("SELECT * FROM water_logs ORDER BY timestamp DESC")
    fun observeAllWaterLogs(): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey ORDER BY timestamp DESC")
    fun observeWaterLogsForDate(dateKey: String): Flow<List<WaterLogEntity>>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_logs WHERE dateKey = :dateKey")
    fun observeWaterTotalForDate(dateKey: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLog(log: WaterLogEntity): Long

    @Delete
    suspend fun deleteWaterLog(log: WaterLogEntity)

    // Prayers
    @Query("SELECT * FROM prayer_logs ORDER BY dateKey DESC")
    fun observePrayerLogs(): Flow<List<PrayerLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrayerLog(log: PrayerLogEntity)

    @Query("DELETE FROM prayer_logs WHERE dateKey = :dateKey AND prayerName = :prayerName")
    suspend fun deletePrayerLog(dateKey: String, prayerName: String)
}
