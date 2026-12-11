package org.strawberryfoundations.reply.room.entities

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.strawberryfoundations.reply.core.R
import java.util.UUID

enum class SessionStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    CANCELLED
}

@Serializable
enum class SetType {
    WARMUP,
    WORKING,
    DROP_SET
}

@Composable
fun getSetTypeStringResource(type: SetType): String = when (type) {
    SetType.WARMUP -> stringResource(R.string.set_type_warmup)
    SetType.WORKING -> stringResource(R.string.set_type_working)
    SetType.DROP_SET -> stringResource(R.string.set_type_drop)
}

@Serializable
data class WorkoutSet(
    val setNumber: Int,
    val weight: Double,
    val reps: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val setType: SetType = SetType.WORKING,
    val rpe: Int? = null,
    val durationSeconds: Int? = null,
    val distanceMeters: Double? = null
)

object WorkoutSetJson {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun decode(raw: String?): List<WorkoutSet> {
        if (raw.isNullOrBlank() || raw == "[]") return emptyList()
        return try {
            json.decodeFromString<List<WorkoutSet>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encode(sets: List<WorkoutSet>): String = json.encodeToString(sets)
}

@Serializable
@Entity(
    tableName = "workout_sessions",
    foreignKeys = [
        ForeignKey(
            entity = Exercise::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["exercise_id"]),
        Index(value = ["status"]),
        Index(value = ["started_at"])
    ]
)
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,

    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "started_at") val startedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "ended_at") val endedAt: Long? = null,

    val status: SessionStatus = SessionStatus.ACTIVE,

    @ColumnInfo(name = "current_weight") val currentWeight: Double,
    @ColumnInfo(name = "sets_completed") val setsCompleted: Int = 0,
    @ColumnInfo(name = "total_sets") val totalSets: Int? = null,

    @ColumnInfo(name = "elapsed_seconds") val elapsedSeconds: Long = 0L,
    @ColumnInfo(name = "rest_timer_seconds") val restTimerSeconds: Int = 0,
    @ColumnInfo(name = "is_resting") val isResting: Boolean = false,

    @ColumnInfo(name = "sets_history") val setsHistory: String = "[]",

    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "plan_id") val planId: Long? = null,
    @ColumnInfo(name = "avg_heart_rate") val avgHeartRate: Int? = null,
    @ColumnInfo(name = "sync_id", defaultValue = "") val syncId: String = UUID.randomUUID().toString()
) {
    fun decodedSets(): List<WorkoutSet> = WorkoutSetJson.decode(setsHistory)
}
