package org.strawberryfoundations.reply.health

import android.content.Context
import android.util.Log
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Metadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.entities.ExerciseGroup
import org.strawberryfoundations.reply.room.entities.SessionStatus
import java.time.Instant
import java.time.ZoneId

/**
 * Integrates Reply+ workout sessions with Android Health Connect.
 * Uses idempotent `clientRecordId = session.syncId` so re-exporting never creates duplicate records.
 */
object HealthConnectManager {
    private const val TAG = "HealthConnectManager"

    val PERMISSIONS: Set<String> = setOf(
        HealthPermission.getWritePermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    )

    fun isAvailable(context: Context): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    fun createPermissionRequestContract(): ActivityResultContract<Set<String>, Set<String>> {
        return PermissionController.createRequestPermissionResultContract()
    }

    suspend fun hasAllPermissions(context: Context): Boolean {
        if (!isAvailable(context)) return false
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(PERMISSIONS)
        } catch (e: Exception) {
            Log.w(TAG, "Failed checking Health Connect permissions", e)
            false
        }
    }

    /**
     * Exports all completed workout sessions to Health Connect.
     * @return Number of sessions successfully inserted/updated.
     */
    suspend fun exportCompletedSessions(context: Context): Int = withContext(Dispatchers.IO) {
        if (!isAvailable(context)) return@withContext 0
        val client = HealthConnectClient.getOrCreate(context)
        val db = AppDatabase.getInstance(context)
        val exercisesById = db.trainingDao().getAllIncludingDeletedOnce().associateBy { it.id }
        val completedSessions = db.workoutSessionDao().getAllOnce().filter { session ->
            val endedAt = session.endedAt
            session.status == SessionStatus.COMPLETED &&
                endedAt != null &&
                endedAt > session.startedAt
        }

        if (completedSessions.isEmpty()) return@withContext 0

        val zone = ZoneId.systemDefault()
        val records = completedSessions.mapNotNull { session ->
            val startInstant = Instant.ofEpochMilli(session.startedAt)
            val endInstant = Instant.ofEpochMilli(session.endedAt ?: return@mapNotNull null)
            if (!endInstant.isAfter(startInstant)) return@mapNotNull null

            val exercise = exercisesById[session.exerciseId]
            val hcExerciseType = when (exercise?.group) {
                ExerciseGroup.CARDIO -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
                else -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
            }

            ExerciseSessionRecord(
                startTime = startInstant,
                startZoneOffset = zone.rules.getOffset(startInstant),
                endTime = endInstant,
                endZoneOffset = zone.rules.getOffset(endInstant),
                exerciseType = hcExerciseType,
                title = exercise?.name ?: "Reply+ Workout",
                notes = session.notes.takeIf { it.isNotBlank() },
                metadata = Metadata.manualEntry(
                    clientRecordId = session.syncId,
                    clientRecordVersion = session.updatedAt
                )
            )
        }

        if (records.isEmpty()) return@withContext 0

        // Insert in chunks to stay well within Binder transaction limits
        var exported = 0
        records.chunked(50).forEach { chunk ->
            client.insertRecords(chunk)
            exported += chunk.size
        }
        exported
    }
}
