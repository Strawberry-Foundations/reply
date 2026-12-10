package org.strawberryfoundations.reply.ui.composable

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import kotlinx.serialization.json.Json
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import kotlin.math.roundToLong

@Composable
fun ExerciseVolumeGraph(
    exerciseSessions: List<WorkoutSession>,
    unitLabel: String = "kg"
) {
    val locale = LocalLocale.current.platformLocale
    val pointsData = remember(exerciseSessions) {
        exerciseSessions
            .filter { it.status == SessionStatus.COMPLETED }
            .sortedBy { it.startedAt }
            .map { session ->
                val sets = try {
                    Json.decodeFromString<List<WorkoutSet>>(session.setsHistory)
                } catch (_: Exception) {
                    emptyList()
                }
                val volume = sets.sumOf { it.weight * it.reps }
                ChartDataPoint(timestamp = session.startedAt, value = volume)
            }
    }

    SessionLineChart(
        pointsData = pointsData,
        unitLabel = unitLabel,
        lineColor = MaterialTheme.colorScheme.tertiary,
        valueFormatter = { value -> String.format(locale, "%d", value.roundToLong()) },
        emptyIcon = Icons.Rounded.FitnessCenter
    )
}
