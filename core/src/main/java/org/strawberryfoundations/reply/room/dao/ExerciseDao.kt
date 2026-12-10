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
    @Query("SELECT * FROM trainings WHERE archived = 0")
    fun getAll(): Flow<List<Exercise>>

    @Query("SELECT * FROM trainings WHERE archived = 1 ORDER BY updated_at DESC")
    fun getAllArchived(): Flow<List<Exercise>>

    @Query("SELECT * FROM trainings")
    suspend fun getAllIncludingArchivedOnce(): List<Exercise>

    @Query("UPDATE trainings SET archived = :archived, updated_at = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(training: Exercise): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(trainings: List<Exercise>)

    @Update
    suspend fun update(training: Exercise)

    @Delete
    suspend fun delete(training: Exercise)

    @Query("SELECT * FROM trainings WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Exercise?

    @Query("SELECT COUNT(*) FROM trainings WHERE archived = 0")
    suspend fun countActiveExercises(): Int

    @Query("SELECT * FROM trainings WHERE archived = 0 ORDER BY created_at DESC LIMIT 1")
    suspend fun getLatestOnce(): Exercise?
}