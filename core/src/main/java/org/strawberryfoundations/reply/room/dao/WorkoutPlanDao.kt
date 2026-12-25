package org.strawberryfoundations.reply.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import org.strawberryfoundations.reply.room.entities.WorkoutPlan

@Dao
interface WorkoutPlanDao {
    @Query("SELECT * FROM workout_plans WHERE deleted_at IS NULL ORDER BY updated_at DESC")
    fun getAll(): Flow<List<WorkoutPlan>>

    @Query("SELECT * FROM workout_plans WHERE deleted_at IS NULL ORDER BY updated_at DESC")
    suspend fun getAllOnce(): List<WorkoutPlan>

    @Query("SELECT * FROM workout_plans")
    suspend fun getAllIncludingDeletedOnce(): List<WorkoutPlan>

    @Query("SELECT * FROM workout_plans WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WorkoutPlan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(plan: WorkoutPlan): Long

    @Update
    suspend fun update(plan: WorkoutPlan)

    @Query("UPDATE workout_plans SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM workout_plans")
    suspend fun deleteAll()

    @Query("DELETE FROM workout_plans WHERE deleted_at IS NOT NULL AND deleted_at < :cutoffMillis")
    suspend fun purgeDeletedBefore(cutoffMillis: Long): Int
}
