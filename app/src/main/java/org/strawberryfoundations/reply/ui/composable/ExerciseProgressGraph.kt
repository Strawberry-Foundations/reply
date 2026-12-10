package org.strawberryfoundations.reply.ui.composable

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.entities.formatWeightValue

@Composable
fun ExerciseProgressGraph(
    exerciseSessions: List<WorkoutSession>,
    unitLabel: String = "kg"
) {
    val locale = LocalLocale.current.platformLocale
    val pointsData = remember(exerciseSessions) {
        exerciseSessions
            .filter { it.status == SessionStatus.COMPLETED }
            .sortedBy { it.startedAt }
            .map { ChartDataPoint(timestamp = it.startedAt, value = it.currentWeight) }
    }

    SessionLineChart(
        pointsData = pointsData,
        unitLabel = unitLabel,
        lineColor = MaterialTheme.colorScheme.primary,
        valueFormatter = { value -> formatWeightValue(value, locale) },
        emptyIcon = Icons.AutoMirrored.Rounded.ShowChart
    )
}
