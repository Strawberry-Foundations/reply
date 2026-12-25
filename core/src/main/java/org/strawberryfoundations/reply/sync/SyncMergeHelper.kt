package org.strawberryfoundations.reply.sync

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.strawberryfoundations.reply.core.SettingsDataStore
import org.strawberryfoundations.reply.core.model.DbSnapshot
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.ReplyRepository
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.WorkoutPlanJson
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import java.util.UUID

data class SyncApplyResult(
    val exercisesApplied: Int,
    val sessionsApplied: Int,
    val plansApplied: Int = 0
)

/**
 * Pure merge decisions extracted so they can be unit tested without Android/Room runtime.
 */
object SyncConflictResolver {
    fun shouldApplyRemoteExercise(local: Exercise, remote: Exercise): Boolean {
        val remoteTimestamp = maxOf(remote.updatedAt ?: remote.createdAt, remote.deletedAt ?: 0L)
        val localTimestamp = maxOf(local.updatedAt ?: local.createdAt, local.deletedAt ?: 0L)
        return remoteTimestamp >= localTimestamp || local.syncId.isBlank()
    }

    fun mergeExercise(local: Exercise, remote: Exercise): Exercise {
        val resolvedSyncId = local.syncId.ifBlank {
            remote.syncId.ifBlank { UUID.randomUUID().toString() }
        }
        val remoteTimestamp = maxOf(remote.updatedAt ?: remote.createdAt, remote.deletedAt ?: 0L)
        val localTimestamp = maxOf(local.updatedAt ?: local.createdAt, local.deletedAt ?: 0L)
        val mergedDeletedAt = when {
            remote.deletedAt != null && local.deletedAt != null -> maxOf(remote.deletedAt, local.deletedAt)
            remote.deletedAt != null && remoteTimestamp >= localTimestamp -> remote.deletedAt
            local.deletedAt != null && localTimestamp > remoteTimestamp -> local.deletedAt
            else -> remote.deletedAt
        }
        return remote.copy(
            id = local.id,
            syncId = resolvedSyncId,
            deletedAt = mergedDeletedAt,
            updatedAt = maxOf(remoteTimestamp, localTimestamp)
        )
    }

    fun shouldApplyRemoteSession(local: WorkoutSession, remote: WorkoutSession): Boolean {
        val remoteTimestamp = maxOf(remote.updatedAt, remote.deletedAt ?: 0L)
        val localTimestamp = maxOf(local.updatedAt, local.deletedAt ?: 0L)
        return remoteTimestamp >= localTimestamp || local.syncId.isBlank()
    }

    fun mergeSession(local: WorkoutSession, remote: WorkoutSession, targetExerciseId: Long): WorkoutSession {
        val resolvedSyncId = local.syncId.ifBlank {
            remote.syncId.ifBlank { UUID.randomUUID().toString() }
        }
        val remoteTimestamp = maxOf(remote.updatedAt, remote.deletedAt ?: 0L)
        val localTimestamp = maxOf(local.updatedAt, local.deletedAt ?: 0L)
        val mergedDeletedAt = when {
            remote.deletedAt != null && local.deletedAt != null -> maxOf(remote.deletedAt, local.deletedAt)
            remote.deletedAt != null && remoteTimestamp >= localTimestamp -> remote.deletedAt
            local.deletedAt != null && localTimestamp > remoteTimestamp -> local.deletedAt
            else -> remote.deletedAt
        }
        return remote.copy(
            id = local.id,
            exerciseId = targetExerciseId,
            syncId = resolvedSyncId,
            deletedAt = mergedDeletedAt,
            updatedAt = maxOf(remoteTimestamp, localTimestamp)
        )
    }

    fun shouldApplyRemotePlan(local: WorkoutPlan, remote: WorkoutPlan): Boolean {
        val remoteTimestamp = maxOf(remote.updatedAt, remote.deletedAt ?: 0L)
        val localTimestamp = maxOf(local.updatedAt, local.deletedAt ?: 0L)
        return remoteTimestamp >= localTimestamp || local.syncId.isBlank()
    }
}

object SyncMergeHelper {
    private val syncJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun decodeSnapshot(json: String): DbSnapshot = try {
        syncJson.decodeFromString(json)
    } catch (_: Exception) {
        val list: List<Exercise> = syncJson.decodeFromString(json)
        DbSnapshot(exercises = list, workoutSessions = emptyList(), workoutPlans = emptyList())
    }

    suspend fun applySnapshotJson(context: Context, json: String): SyncApplyResult =
        withContext(Dispatchers.IO) {
            val snapshot = decodeSnapshot(json)
            val appContext = context.applicationContext
            val db = AppDatabase.getInstance(appContext)
            var exercisesApplied = 0
            var sessionsApplied = 0
            var plansApplied = 0

            db.withTransaction {
                val exerciseDao = db.trainingDao()
                val sessionDao = db.workoutSessionDao()
                val planDao = db.workoutPlanDao()

                val localExercises = exerciseDao.getAllIncludingDeletedOnce().toMutableList()
                val localSessions = sessionDao.getAllIncludingDeletedOnce().toMutableList()
                val localPlans = planDao.getAllIncludingDeletedOnce().toMutableList()
                val exerciseIdMap = mutableMapOf<Long, Long>()
                val exerciseSyncIdToLocalId = mutableMapOf<String, Long>()

                localExercises.forEach { e ->
                    if (e.syncId.isNotBlank()) exerciseSyncIdToLocalId[e.syncId] = e.id
                }

                for (remote in snapshot.exercises) {
                    val matched = localExercises.firstOrNull { local ->
                        (remote.syncId.isNotBlank() && local.syncId == remote.syncId) ||
                            (local.createdAt == remote.createdAt && local.name == remote.name)
                    }

                    if (matched != null) {
                        exerciseIdMap[remote.id] = matched.id
                        val resolvedSyncId = matched.syncId.ifBlank {
                            remote.syncId.ifBlank { UUID.randomUUID().toString() }
                        }
                        exerciseSyncIdToLocalId[resolvedSyncId] = matched.id

                        if (SyncConflictResolver.shouldApplyRemoteExercise(matched, remote)) {
                            val updated = SyncConflictResolver.mergeExercise(matched, remote)
                            exerciseDao.update(updated)
                            val idx = localExercises.indexOfFirst { it.id == matched.id }
                            if (idx >= 0) localExercises[idx] = updated
                            exercisesApplied++
                        }
                    } else {
                        val resolvedSyncId = remote.syncId.ifBlank { UUID.randomUUID().toString() }
                        val toInsert = remote.copy(id = 0L, syncId = resolvedSyncId)
                        val newId = exerciseDao.insert(toInsert)
                        exerciseIdMap[remote.id] = newId
                        exerciseSyncIdToLocalId[resolvedSyncId] = newId
                        localExercises += toInsert.copy(id = newId)
                        exercisesApplied++
                    }
                }

                for (remoteSession in snapshot.workoutSessions) {
                    val targetExerciseId = exerciseIdMap[remoteSession.exerciseId]
                    if (targetExerciseId == null) {
                        Log.w(
                            "SyncMergeHelper",
                            "Skipping orphan session ${remoteSession.id}: missing exercise ${remoteSession.exerciseId}"
                        )
                        continue
                    }

                    val matchedSession = localSessions.firstOrNull { local ->
                        (remoteSession.syncId.isNotBlank() && local.syncId == remoteSession.syncId) ||
                            (local.exerciseId == targetExerciseId && local.startedAt == remoteSession.startedAt)
                    }

                    if (matchedSession != null) {
                        if (SyncConflictResolver.shouldApplyRemoteSession(matchedSession, remoteSession)) {
                            val updated = SyncConflictResolver.mergeSession(
                                matchedSession,
                                remoteSession,
                                targetExerciseId
                            )
                            sessionDao.update(updated)
                            val idx = localSessions.indexOfFirst { it.id == matchedSession.id }
                            if (idx >= 0) localSessions[idx] = updated
                            sessionsApplied++
                        }
                    } else {
                        val resolvedSyncId = remoteSession.syncId.ifBlank { UUID.randomUUID().toString() }
                        val toInsert = remoteSession.copy(
                            id = 0L,
                            exerciseId = targetExerciseId,
                            syncId = resolvedSyncId
                        )
                        val newId = sessionDao.insert(toInsert)
                        localSessions += toInsert.copy(id = newId)
                        sessionsApplied++
                    }
                }

                for (remotePlan in snapshot.workoutPlans) {
                    val remappedItems = remotePlan.decodedItems().mapNotNull { item ->
                        val localExId = item.exerciseSyncId
                            .takeIf { it.isNotBlank() }
                            ?.let { exerciseSyncIdToLocalId[it] }
                            ?: exerciseIdMap[item.exerciseId]
                            ?: return@mapNotNull null
                        val syncId = localExercises.firstOrNull { it.id == localExId }?.syncId
                            ?: item.exerciseSyncId
                        item.copy(exerciseId = localExId, exerciseSyncId = syncId)
                    }
                    val remappedJson = WorkoutPlanJson.encode(remappedItems)

                    val matchedPlan = localPlans.firstOrNull { local ->
                        (remotePlan.syncId.isNotBlank() && local.syncId == remotePlan.syncId) ||
                            (local.createdAt == remotePlan.createdAt && local.name == remotePlan.name)
                    }

                    if (matchedPlan != null) {
                        if (SyncConflictResolver.shouldApplyRemotePlan(matchedPlan, remotePlan)) {
                            val resolvedSyncId = matchedPlan.syncId.ifBlank {
                                remotePlan.syncId.ifBlank { UUID.randomUUID().toString() }
                            }
                            val updated = remotePlan.copy(
                                id = matchedPlan.id,
                                itemsJson = remappedJson,
                                syncId = resolvedSyncId,
                                updatedAt = maxOf(remotePlan.updatedAt, matchedPlan.updatedAt)
                            )
                            planDao.update(updated)
                            val idx = localPlans.indexOfFirst { it.id == matchedPlan.id }
                            if (idx >= 0) localPlans[idx] = updated
                            plansApplied++
                        }
                    } else {
                        val resolvedSyncId = remotePlan.syncId.ifBlank { UUID.randomUUID().toString() }
                        val toInsert = remotePlan.copy(
                            id = 0L,
                            itemsJson = remappedJson,
                            syncId = resolvedSyncId
                        )
                        val newId = planDao.insert(toInsert)
                        localPlans += toInsert.copy(id = newId)
                        plansApplied++
                    }
                }
            }

            try {
                val purged = ReplyRepository(db).purgeOldTombstones()
                if (purged.totalPurged > 0) {
                    Log.d(
                        "SyncMergeHelper",
                        "Purged old tombstones: ${purged.purgedExercises} exercises, ${purged.purgedSessions} sessions, ${purged.purgedPlans} plans"
                    )
                }
            } catch (e: Exception) {
                Log.w("SyncMergeHelper", "Failed to purge old tombstones", e)
            }

            try {
                SettingsDataStore(appContext).updateSettings {
                    it.copy(lastSync = System.currentTimeMillis())
                }
            } catch (e: Exception) {
                Log.w("SyncMergeHelper", "Failed to update lastSync", e)
            }

            SyncApplyResult(
                exercisesApplied = exercisesApplied,
                sessionsApplied = sessionsApplied,
                plansApplied = plansApplied
            )
        }
}
