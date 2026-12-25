package org.strawberryfoundations.reply.room

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import java.util.concurrent.TimeUnit

data class SyncSnapshotData(
    val exercises: List<Exercise>,
    val sessions: List<WorkoutSession>,
    val plans: List<WorkoutPlan>
)

data class TombstonePurgeResult(
    val purgedExercises: Int,
    val purgedSessions: Int,
    val purgedPlans: Int
) {
    val totalPurged: Int get() = purgedExercises + purgedSessions + purgedPlans
}

/**
 * Shared Repository facade over [AppDatabase] DAOs for :app, :wear, sync workers,
 * and unit tests. Centralizes persistence operations and tombstone garbage collection.
 */
class ReplyRepository(private val db: AppDatabase) {

    private val exerciseDao = db.trainingDao()
    private val sessionDao = db.workoutSessionDao()
    private val planDao = db.workoutPlanDao()

    // --- Exercises ---

    fun observeActiveExercises(): Flow<List<Exercise>> = exerciseDao.getAll()

    fun observeArchivedExercises(): Flow<List<Exercise>> = exerciseDao.getAllArchived()

    suspend fun getExerciseById(id: Long): Exercise? = exerciseDao.getById(id)

    suspend fun getAllExercisesIncludingArchivedOnce(): List<Exercise> =
        exerciseDao.getAllIncludingArchivedOnce()

    suspend fun getAllExercisesIncludingDeletedOnce(): List<Exercise> =
        exerciseDao.getAllIncludingDeletedOnce()

    suspend fun insertExercise(exercise: Exercise): Long =
        exerciseDao.insert(exercise.copy(updatedAt = System.currentTimeMillis()))

    suspend fun updateExercise(exercise: Exercise) =
        exerciseDao.update(exercise.copy(updatedAt = System.currentTimeMillis()))

    suspend fun softDeleteExercise(id: Long) = exerciseDao.softDelete(id)

    suspend fun setExerciseArchived(id: Long, archived: Boolean) =
        exerciseDao.setArchived(id, archived)

    suspend fun updateExerciseWeight(id: Long, weight: Double) =
        exerciseDao.updateWeight(id, weight)

    // --- Sessions ---

    fun observeAllSessions(): Flow<List<WorkoutSession>> = sessionDao.getAllSessions()

    fun observeActiveSession(): Flow<WorkoutSession?> = sessionDao.getActiveSession()

    fun observeSessionById(sessionId: Long): Flow<WorkoutSession?> =
        sessionDao.getSessionById(sessionId)

    fun observeSessionsByExercise(exerciseId: Long): Flow<List<WorkoutSession>> =
        sessionDao.getSessionsByExercise(exerciseId)

    fun observeSessionsByStatus(status: SessionStatus): Flow<List<WorkoutSession>> =
        sessionDao.getSessionsByStatus(status)

    suspend fun getSessionByIdOnce(sessionId: Long): WorkoutSession? =
        sessionDao.getSessionByIdOnce(sessionId)

    suspend fun getActiveSessionOnce(): WorkoutSession? = sessionDao.getActiveSessionOnce()

    suspend fun getAllSessionsIncludingDeletedOnce(): List<WorkoutSession> =
        sessionDao.getAllIncludingDeletedOnce()

    suspend fun getExerciseForSession(sessionId: Long): Exercise? =
        sessionDao.getExerciseById(sessionId)

    suspend fun countActiveSessions(): Int = sessionDao.countActiveSessions()

    suspend fun insertSession(session: WorkoutSession): Long = sessionDao.insert(session)

    suspend fun updateSession(session: WorkoutSession) = sessionDao.update(session)

    suspend fun softDeleteSession(id: Long) = sessionDao.softDelete(id)

    suspend fun deleteCompletedSessions() = sessionDao.deleteCompletedSessions()

    suspend fun cancelAllActiveSessions() = sessionDao.cancelAllActiveSessions()

    // --- Workout Plans ---

    fun observePlans(): Flow<List<WorkoutPlan>> = planDao.getAll()

    suspend fun getAllPlansIncludingDeletedOnce(): List<WorkoutPlan> =
        planDao.getAllIncludingDeletedOnce()

    suspend fun insertPlan(plan: WorkoutPlan): Long =
        planDao.insert(plan.copy(updatedAt = System.currentTimeMillis()))

    suspend fun updatePlan(plan: WorkoutPlan) =
        planDao.update(plan.copy(updatedAt = System.currentTimeMillis()))

    suspend fun softDeletePlan(id: Long) = planDao.softDelete(id)

    // --- Sync & Maintenance ---

    suspend fun loadSyncSnapshotData(): SyncSnapshotData = db.withTransaction {
        SyncSnapshotData(
            exercises = exerciseDao.getAllIncludingDeletedOnce(),
            sessions = sessionDao.getAllIncludingDeletedOnce(),
            plans = planDao.getAllIncludingDeletedOnce()
        )
    }

    /**
     * Permanently removes soft-deleted rows (tombstones) older than [retentionDays].
     * Defaults to 90 days so offline devices have ample time to sync deletions before GC.
     */
    suspend fun purgeOldTombstones(
        retentionDays: Int = DEFAULT_TOMBSTONE_RETENTION_DAYS,
        nowMillis: Long = System.currentTimeMillis()
    ): TombstonePurgeResult {
        val cutoffMillis = nowMillis - TimeUnit.DAYS.toMillis(retentionDays.toLong())
        return db.withTransaction {
            val purgedSessions = sessionDao.purgeDeletedBefore(cutoffMillis)
            val purgedPlans = planDao.purgeDeletedBefore(cutoffMillis)
            val purgedExercises = exerciseDao.purgeDeletedBefore(cutoffMillis)
            TombstonePurgeResult(
                purgedExercises = purgedExercises,
                purgedSessions = purgedSessions,
                purgedPlans = purgedPlans
            )
        }
    }

    companion object {
        const val DEFAULT_TOMBSTONE_RETENTION_DAYS = 90

        @Volatile
        private var INSTANCE: ReplyRepository? = null

        fun getInstance(context: Context): ReplyRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ReplyRepository(AppDatabase.getInstance(context.applicationContext))
                    .also { INSTANCE = it }
            }
        }
    }
}
