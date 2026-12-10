package org.strawberryfoundations.wear.reply.ui.composable

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import kotlinx.serialization.json.Json
import org.strawberryfoundations.wear.reply.R
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import kotlin.math.roundToLong

@Composable
fun ExerciseVolumeGraph(
    exerciseSessions: List<WorkoutSession>
) {
    val completedSessions = exerciseSessions
        .filter { it.status == SessionStatus.COMPLETED }
        .sortedBy { it.startedAt }
        .map { session ->
            val sets = try {
                Json.decodeFromString<List<WorkoutSet>>(session.setsHistory)
            } catch (_: Exception) {
                emptyList()
            }
            val volume = sets.sumOf { it.weight * it.reps }
            session to volume
        }

    val primaryColor = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(156.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
    ) {
        if (completedSessions.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "📦",
                        fontSize = 32.sp
                    )
                    Text(
                        text = stringResource(R.string.complete_two_trainings),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onSurface,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.to_see_progress),
                        style = MaterialTheme.typography.bodySmall,
                        color = onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 42.dp, end = 16.dp, top = 26.dp, bottom = 26.dp)
            ) {
                val minVolume = completedSessions.minOf { it.second }.toFloat()
                val maxVolume = completedSessions.maxOf { it.second }.toFloat()
                val volumeRange = (maxVolume - minVolume).coerceAtLeast(1f)
                val paddedMin = (minVolume - volumeRange * 0.12f).coerceAtLeast(0f)
                val paddedMax = maxVolume + volumeRange * 0.12f
                val paddedRange = (paddedMax - paddedMin).coerceAtLeast(1f)

                val gridLines = 4
                for (i in 0..gridLines) {
                    val y = size.height * (i.toFloat() / gridLines)
                    val volume = paddedMax - (paddedRange * (i.toFloat() / gridLines))

                    drawLine(
                        color = onSurfaceVariant.copy(alpha = 0.18f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )

                    if (i % 2 == 0) {
                        val volumeText = volume.roundToLong().toString()
                        val textLayoutResult = textMeasurer.measure(
                            text = volumeText,
                            style = TextStyle(
                                fontSize = 10.sp,
                                color = onSurfaceVariant
                            )
                        )
                        drawText(
                            textLayoutResult = textLayoutResult,
                            topLeft = Offset(
                                x = -textLayoutResult.size.width - 6.dp.toPx(),
                                y = y - textLayoutResult.size.height / 2f
                            )
                        )
                    }
                }

                val points = completedSessions.mapIndexed { index, (_, volume) ->
                    val x = size.width * (index.toFloat() / (completedSessions.size - 1))
                    val normalizedVolume = (volume.toFloat() - paddedMin) / paddedRange
                    val y = size.height * (1f - normalizedVolume)
                    Offset(x, y)
                }

                val fillPath = Path().apply {
                    moveTo(points.first().x, size.height)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, size.height)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.32f),
                            primaryColor.copy(alpha = 0.04f)
                        )
                    )
                )

                val path = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }

                drawPath(
                    path = path,
                    color = primaryColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )

                val labelStep = maxOf(1, completedSessions.size / 4)
                points.forEachIndexed { index, point ->
                    val volume = completedSessions[index].second

                    drawCircle(
                        color = primaryColor,
                        radius = 4.5.dp.toPx(),
                        center = point
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.dp.toPx(),
                        center = point
                    )

                    val showValueLabel = completedSessions.size <= 5 ||
                        index == 0 ||
                        index == completedSessions.lastIndex ||
                        index % labelStep == 0

                    if (showValueLabel) {
                        val volumeText = volume.roundToLong().toString()
                        val valueLayoutResult = textMeasurer.measure(
                            text = volumeText,
                            style = TextStyle(
                                fontSize = 10.sp,
                                color = onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        val labelX = (point.x - valueLayoutResult.size.width / 2f)
                            .coerceIn(0f, (size.width - valueLayoutResult.size.width).coerceAtLeast(0f))
                        val labelY = (point.y - valueLayoutResult.size.height - 8.dp.toPx())
                            .coerceAtLeast(-20.dp.toPx())
                        drawText(
                            textLayoutResult = valueLayoutResult,
                            topLeft = Offset(x = labelX, y = labelY)
                        )
                    }
                }

                completedSessions.forEachIndexed { index, _ ->
                    if (index % maxOf(1, completedSessions.size / 5) == 0 || index == completedSessions.lastIndex) {
                        val x = size.width * (index.toFloat() / (completedSessions.size - 1))
                        val labelText = "#${index + 1}"
                        val labelLayoutResult = textMeasurer.measure(
                            text = labelText,
                            style = TextStyle(
                                fontSize = 10.sp,
                                color = onSurfaceVariant
                            )
                        )
                        val labelX = (x - labelLayoutResult.size.width / 2f)
                            .coerceIn(0f, (size.width - labelLayoutResult.size.width).coerceAtLeast(0f))
                        drawText(
                            textLayoutResult = labelLayoutResult,
                            topLeft = Offset(
                                x = labelX,
                                y = size.height + 6.dp.toPx()
                            )
                        )
                    }
                }

                val yAxisLabel = "kg"
                val yLabelResult = textMeasurer.measure(
                    text = yAxisLabel,
                    style = TextStyle(
                        fontSize = 10.sp,
                        color = onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                )
                drawText(
                    textLayoutResult = yLabelResult,
                    topLeft = Offset(
                        x = -yLabelResult.size.width - 6.dp.toPx(),
                        y = -18.dp.toPx()
                    )
                )
            }
        }
    }
}
