package org.strawberryfoundations.reply.room.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutSession

@Dao
interface WorkoutSessionDao {
    @Query("SELECT * FROM workout_sessions WHERE deleted_at IS NULL")
    fun getAll(): Flow<List<WorkoutSession>>

    @Query("SELECT * FROM workout_sessions WHERE deleted_at IS NULL")
    suspend fun getAllOnce(): List<WorkoutSession>

    @Query("SELECT * FROM workout_sessions")
    suspend fun getAllIncludingDeletedOnce(): List<WorkoutSession>

    @Query("SELECT * FROM workout_sessions WHERE (status = 'ACTIVE' OR status = 'PAUSED') AND deleted_at IS NULL ORDER BY started_at DESC LIMIT 1")
    fun getActiveSession(): Flow<WorkoutSession?>

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId AND deleted_at IS NULL")
    fun getSessionById(sessionId: Long): Flow<WorkoutSession?>

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId")
    suspend fun getSessionByIdOnce(sessionId: Long): WorkoutSession?

    @Query("""
        SELECT T.*
        FROM workout_sessions
        INNER JOIN trainings AS T ON workout_sessions.exercise_id = T.id
        WHERE workout_sessions.id = :sessionId
    """)
    suspend fun getExerciseById(sessionId: Long): Exercise?

    @Query("SELECT * FROM workout_sessions WHERE exercise_id = :exerciseId AND deleted_at IS NULL ORDER BY started_at DESC")
    fun getSessionsByExercise(exerciseId: Long): Flow<List<WorkoutSession>>

    @Query("SELECT * FROM workout_sessions WHERE exercise_id = :exerciseId AND deleted_at IS NULL ORDER BY started_at DESC")
    suspend fun getSessionsByExerciseOnce(exerciseId: Long): List<WorkoutSession>

    @Query("SELECT * FROM workout_sessions WHERE status = :status AND deleted_at IS NULL ORDER BY started_at DESC")
    fun getSessionsByStatus(status: SessionStatus): Flow<List<WorkoutSession>>

    @Query("SELECT * FROM workout_sessions WHERE deleted_at IS NULL ORDER BY started_at DESC")
    fun getAllSessions(): Flow<List<WorkoutSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: WorkoutSession): Long

    @Update
    suspend fun update(session: WorkoutSession)

    @Delete
    suspend fun delete(session: WorkoutSession)

    @Query("UPDATE workout_sessions SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAll()

    @Query("UPDATE workout_sessions SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE (status = 'COMPLETED' OR status = 'CANCELLED') AND deleted_at IS NULL")
    suspend fun deleteCompletedSessions(deletedAt: Long = System.currentTimeMillis())

    @Query(
        """
        UPDATE workout_sessions
        SET status = 'CANCELLED',
            ended_at = :timestamp,
            elapsed_seconds = CAST((:timestamp - started_at) / 1000 AS INTEGER),
            updated_at = :timestamp
        WHERE (status = 'ACTIVE' OR status = 'PAUSED') AND deleted_at IS NULL
        """
    )
    suspend fun cancelAllActiveSessions(timestamp: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM workout_sessions WHERE (status = 'ACTIVE' OR status = 'PAUSED') AND deleted_at IS NULL")
    suspend fun countActiveSessions(): Int

    @Query("SELECT COUNT(*) FROM workout_sessions WHERE status = 'COMPLETED' AND deleted_at IS NULL")
    suspend fun countCompletedSessions(): Int

    @Query("SELECT * FROM workout_sessions WHERE (status = 'ACTIVE' OR status = 'PAUSED') AND deleted_at IS NULL ORDER BY started_at DESC LIMIT 1")
    suspend fun getActiveSessionOnce(): WorkoutSession?

    @Query("SELECT * FROM workout_sessions WHERE deleted_at IS NULL ORDER BY started_at DESC LIMIT 1")
    suspend fun getLatestSessionOnce(): WorkoutSession?

    @Query("DELETE FROM workout_sessions WHERE deleted_at IS NOT NULL AND deleted_at < :cutoffMillis")
    suspend fun purgeDeletedBefore(cutoffMillis: Long): Int
}
