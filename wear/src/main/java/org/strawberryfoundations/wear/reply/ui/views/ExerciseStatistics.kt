package org.strawberryfoundations.wear.reply.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import kotlinx.serialization.json.Json
import org.strawberryfoundations.wear.reply.R
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import org.strawberryfoundations.reply.room.entities.formatWeight
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
import org.strawberryfoundations.wear.reply.ui.composable.ExerciseProgressGraph
import org.strawberryfoundations.wear.reply.ui.composable.ExerciseVolumeGraph
import org.strawberryfoundations.wear.reply.ui.composable.StatCard
import kotlin.math.roundToLong

@Composable
fun ExerciseStatistics(
    exerciseId: Long,
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
    exerciseViewModel: ExerciseViewModel = viewModel()
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    val trainings by exerciseViewModel.trainings.collectAsState()
    val archivedTrainings by exerciseViewModel.archivedTrainings.collectAsState()
    val weightUnit = remember(trainings, archivedTrainings, exerciseId) {
        (trainings.firstOrNull { it.id == exerciseId }
            ?: archivedTrainings.firstOrNull { it.id == exerciseId })
            ?.weightUnit ?: "kg"
    }

    val workoutSessions by sessionViewModel.allSessions.collectAsState(initial = emptyList())
    val exerciseSessions = workoutSessions.filter { it.exerciseId == exerciseId }
    val completedSessions = exerciseSessions.filter { it.status == SessionStatus.COMPLETED }

    val avgWeight = if (completedSessions.isNotEmpty()) {
        completedSessions.map { it.currentWeight }.average()
    } else {
        0.0
    }
    val totalSets = completedSessions.sumOf { it.setsCompleted }
    val totalSessions = completedSessions.size

    val totalVolume = completedSessions.sumOf { session ->
        val sets = try {
            Json.decodeFromString<List<WorkoutSet>>(session.setsHistory)
        } catch (_: Exception) {
            emptyList()
        }
        sets.sumOf { workoutSet ->
            workoutSet.weight * workoutSet.reps
        }
    }
    val avgVolume = if (totalSessions > 0) totalVolume / totalSessions else 0.0

    val recentSessions = completedSessions.sortedByDescending { it.startedAt }.take(5)
    val trend = if (recentSessions.size >= 2) {
        val newest = recentSessions.first().currentWeight
        val oldest = recentSessions.last().currentWeight
        when {
            newest > oldest -> "📈 ${stringResource(R.string.trend_rising)}"
            newest < oldest -> "📉 ${stringResource(R.string.trend_falling)}"
            else -> "➡️ ${stringResource(R.string.trend_stable)}"
        }
    } else {
        "➖ ${stringResource(R.string.trend_insufficient_data)}"
    }

    ScreenScaffold(
        scrollState = listState
    ) { paddingValues ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = paddingValues,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = stringResource(R.string.statistics),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.statistics),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (completedSessions.isNotEmpty()) {
                // Average Section
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.average_text),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StatCard(
                                label = stringResource(R.string.average),
                                value = formatWeight(avgWeight, weightUnit),
                                icon = "📊",
                                iconColor = Color(0xFF2196F3)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(MaterialTheme.colorScheme.background)
                            )
                            StatCard(
                                label = stringResource(R.string.trend),
                                value = trend.substringAfter(" "),
                                icon = trend.substringBefore(" "),
                                iconColor = Color(0xFF9C27B0)
                            )
                        }
                    }
                }

                // Sets Section
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.sets),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StatCard(
                                label = stringResource(R.string.total_sessions),
                                value = "$totalSessions",
                                icon = "🎯",
                                iconColor = Color(0xFFFF5722)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(MaterialTheme.colorScheme.background)
                            )
                            StatCard(
                                label = stringResource(R.string.total),
                                value = "$totalSets",
                                icon = "💪",
                                iconColor = Color(0xFF00BCD4)
                            )
                        }
                    }
                }

                // Volume Section
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.volume_progress),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StatCard(
                                label = stringResource(R.string.total),
                                value = "${totalVolume.roundToLong()} $weightUnit",
                                icon = "📦",
                                iconColor = Color(0xFFE91E63)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(MaterialTheme.colorScheme.background)
                            )
                            StatCard(
                                label = stringResource(R.string.average),
                                value = "${avgVolume.roundToLong()} $weightUnit",
                                icon = "📊",
                                iconColor = Color(0xFF3F51B5)
                            )
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = stringResource(R.string.no_data),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Weight Progress Graph
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.weight_progress),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    ExerciseProgressGraph(
                        exerciseSessions = exerciseSessions
                    )
                }
            }

            // Volume Progress Graph
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.volume_progress),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    ExerciseVolumeGraph(
                        exerciseSessions = exerciseSessions
                    )
                }
            }
        }
    }
}
