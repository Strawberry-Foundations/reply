package org.strawberryfoundations.reply.room.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import org.strawberryfoundations.reply.room.entities.Exercise

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM trainings WHERE archived = 0 AND deleted_at IS NULL")
    fun getAll(): Flow<List<Exercise>>

    @Query("SELECT * FROM trainings WHERE archived = 1 AND deleted_at IS NULL ORDER BY updated_at DESC")
    fun getAllArchived(): Flow<List<Exercise>>

    @Query("SELECT * FROM trainings WHERE deleted_at IS NULL")
    suspend fun getAllIncludingArchivedOnce(): List<Exercise>

    @Query("SELECT * FROM trainings")
    suspend fun getAllIncludingDeletedOnce(): List<Exercise>

    @Query("UPDATE trainings SET archived = :archived, updated_at = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE trainings SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE trainings SET weight = :weight, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateWeight(id: Long, weight: Double, updatedAt: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(training: Exercise): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(trainings: List<Exercise>)

    @Update
    suspend fun update(training: Exercise)

    @Delete
    suspend fun delete(training: Exercise)

    @Query("DELETE FROM trainings")
    suspend fun deleteAll()

    @Query("SELECT * FROM trainings WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Exercise?

    @Query("SELECT COUNT(*) FROM trainings WHERE archived = 0 AND deleted_at IS NULL")
    suspend fun countActiveExercises(): Int

    @Query("SELECT * FROM trainings WHERE archived = 0 AND deleted_at IS NULL ORDER BY created_at DESC LIMIT 1")
    suspend fun getLatestOnce(): Exercise?

    @Query("SELECT * FROM trainings WHERE archived = 0 AND deleted_at IS NULL ORDER BY COALESCE(updated_at, created_at) DESC LIMIT :limit")
    suspend fun getRecentExercisesOnce(limit: Int = 3): List<Exercise>

    @Query("DELETE FROM trainings WHERE deleted_at IS NOT NULL AND deleted_at < :cutoffMillis")
    suspend fun purgeDeletedBefore(cutoffMillis: Long): Int
}
