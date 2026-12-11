package org.strawberryfoundations.reply.room.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class WorkoutPlanItem(
    val exerciseSyncId: String = "",
    val exerciseId: Long = 0L,
    val targetSets: Int = 3,
    val targetReps: Int = 10
)

object WorkoutPlanJson {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun decode(raw: String?): List<WorkoutPlanItem> {
        if (raw.isNullOrBlank() || raw == "[]") return emptyList()
        return try {
            json.decodeFromString<List<WorkoutPlanItem>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encode(items: List<WorkoutPlanItem>): String = json.encodeToString(items)
}

@Serializable
@Entity(tableName = "workout_plans")
data class WorkoutPlan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val color: String = "",
    @ColumnInfo(name = "items_json", defaultValue = "[]") val itemsJson: String = "[]",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "sync_id", defaultValue = "") val syncId: String = UUID.randomUUID().toString()
) {
    fun decodedItems(): List<WorkoutPlanItem> = WorkoutPlanJson.decode(itemsJson)
}
