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
import org.strawberryfoundations.reply.room.entities.Exercise
import java.util.UUID

data class SyncApplyResult(
    val exercisesApplied: Int,
    val sessionsApplied: Int
)

object SyncMergeHelper {
    private val syncJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    suspend fun applySnapshotJson(context: Context, json: String): SyncApplyResult =
        withContext(Dispatchers.IO) {
            val snapshot: DbSnapshot = try {
                syncJson.decodeFromString(json)
            } catch (_: Exception) {
                val list: List<Exercise> = syncJson.decodeFromString(json)
                DbSnapshot(exercises = list, workoutSessions = emptyList())
            }

            val appContext = context.applicationContext
            val db = AppDatabase.getInstance(appContext)
            var exercisesApplied = 0
            var sessionsApplied = 0

            db.withTransaction {
                val exerciseDao = db.trainingDao()
                val sessionDao = db.workoutSessionDao()

                val localExercises = exerciseDao.getAllIncludingArchivedOnce().toMutableList()
                val localSessions = sessionDao.getAllOnce().toMutableList()
                val exerciseIdMap = mutableMapOf<Long, Long>()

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
                        val remoteTimestamp = remote.updatedAt ?: remote.createdAt
                        val localTimestamp = matched.updatedAt ?: matched.createdAt

                        if (remoteTimestamp >= localTimestamp || matched.syncId.isBlank()) {
                            val updated = remote.copy(
                                id = matched.id,
                                syncId = resolvedSyncId,
                                updatedAt = maxOf(remoteTimestamp, localTimestamp)
                            )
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
                        val resolvedSyncId = matchedSession.syncId.ifBlank {
                            remoteSession.syncId.ifBlank { UUID.randomUUID().toString() }
                        }
                        if (remoteSession.updatedAt >= matchedSession.updatedAt || matchedSession.syncId.isBlank()) {
                            val updated = remoteSession.copy(
                                id = matchedSession.id,
                                exerciseId = targetExerciseId,
                                syncId = resolvedSyncId,
                                updatedAt = maxOf(remoteSession.updatedAt, matchedSession.updatedAt)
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
                sessionsApplied = sessionsApplied
            )
        }
}
