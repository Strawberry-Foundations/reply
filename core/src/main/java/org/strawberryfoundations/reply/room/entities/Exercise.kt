package org.strawberryfoundations.reply.room.entities

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import org.strawberryfoundations.reply.core.R
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong


@Serializable
enum class ExerciseGroup {
    UPPER_BODY,
    LEGS,
    CARDIO,
    OTHER
}

@Serializable
enum class ExerciseType {
    WEIGHT_REPS,
    BODYWEIGHT_REPS,
    TIME_BASED,
    CARDIO
}

fun getExerciseGroupEmoji(group: ExerciseGroup): String = when (group) {
    ExerciseGroup.UPPER_BODY -> "💪"
    ExerciseGroup.LEGS -> "🦵"
    ExerciseGroup.CARDIO -> "🏃"
    ExerciseGroup.OTHER -> "🧩"
}

@Composable
fun getExerciseGroupStringResource(group: ExerciseGroup): String = when (group) {
    ExerciseGroup.UPPER_BODY -> stringResource(R.string.upper_body)
    ExerciseGroup.LEGS -> stringResource(R.string.legs)
    ExerciseGroup.CARDIO -> stringResource(R.string.cardio)
    ExerciseGroup.OTHER -> stringResource(R.string.other)
}

@Composable
fun getExerciseTypeStringResource(type: ExerciseType): String = when (type) {
    ExerciseType.WEIGHT_REPS -> stringResource(R.string.exercise_type_weight_reps)
    ExerciseType.BODYWEIGHT_REPS -> stringResource(R.string.exercise_type_bodyweight_reps)
    ExerciseType.TIME_BASED -> stringResource(R.string.exercise_type_time_based)
    ExerciseType.CARDIO -> stringResource(R.string.exercise_type_cardio)
}

@Serializable
@Entity(
    tableName = "trainings",
    indices = [
        Index(value = ["name"]),
        Index(value = ["group"])
    ]
)
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,

    val name: String,
    @ColumnInfo(name = "alt_name") val altName: String? = null,
    val weight: Double? = null,
    @ColumnInfo(name = "weight_unit") val weightUnit: String = "kg",
    val note: String = "",
    @ColumnInfo(name = "group") val group: ExerciseGroup = ExerciseGroup.OTHER,
    @ColumnInfo(name = "exercise_type", defaultValue = "WEIGHT_REPS")
    val exerciseType: ExerciseType = ExerciseType.WEIGHT_REPS,
    val color: String = "",

    // metadata
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long? = null,
    val archived: Boolean = false,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "sync_id", defaultValue = "") val syncId: String = UUID.randomUUID().toString()
)

fun formatWeightValue(weight: Double, locale: Locale = Locale.getDefault()): String {
    val formatter = DecimalFormat("0.###", DecimalFormatSymbols.getInstance(locale))
    val rounded = (weight * 1000.0).roundToLong() / 1000.0
    return formatter.format(rounded)
}

fun formatWeight(
    weight: Double?,
    unit: String = "kg",
    fallback: String = "–",
    locale: Locale = Locale.getDefault()
): String {
    if (weight == null) return fallback
    val safeUnit = unit.ifBlank { "kg" }
    return "${formatWeightValue(weight, locale)} $safeUnit"
}
