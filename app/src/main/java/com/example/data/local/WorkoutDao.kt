package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Transaction
    @Query("SELECT * FROM routine_days ORDER BY orderIndex ASC, id ASC")
    fun observeRoutinesWithExercises(): Flow<List<RoutineDayWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY completedAtMillis DESC")
    fun observeSessionsWithSets(): Flow<List<WorkoutSessionWithSets>>

    @Query(
        "SELECT bodyWeightKg FROM workout_sessions " +
            "WHERE bodyWeightKg IS NOT NULL " +
            "ORDER BY completedAtMillis DESC LIMIT 1"
    )
    fun observeLatestBodyWeight(): Flow<Double?>

    @Query("SELECT COUNT(*) FROM routine_days")
    suspend fun getRoutineCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineDay(day: RoutineDayEntity): Long

    @Update
    suspend fun updateRoutineDay(day: RoutineDayEntity)

    @Update
    suspend fun updateRoutineDays(days: List<RoutineDayEntity>)

    @Query("DELETE FROM routine_days WHERE id = :id")
    suspend fun deleteRoutineDayById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: RoutineExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<RoutineExerciseEntity>)

    @Update
    suspend fun updateExercises(exercises: List<RoutineExerciseEntity>)

    @Query("DELETE FROM routine_exercises WHERE id = :id")
    suspend fun deleteExerciseById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSession(session: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoggedSets(sets: List<LoggedSetEntity>)

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteWorkoutSessionById(id: Long)

    @Transaction
    suspend fun saveCompletedWorkout(
        session: WorkoutSessionEntity,
        sets: List<LoggedSetEntity>
    ): Long {
        val sessionId = insertWorkoutSession(session)
        if (sets.isNotEmpty()) {
            insertLoggedSets(sets.map { it.copy(sessionId = sessionId) })
        }
        return sessionId
    }
}
