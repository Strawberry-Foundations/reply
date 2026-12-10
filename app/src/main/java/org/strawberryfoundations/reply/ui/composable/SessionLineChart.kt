package org.strawberryfoundations.reply.ui.composable

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.strawberryfoundations.reply.R
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.roundToInt

data class ChartDataPoint(
    val timestamp: Long,
    val value: Double
)

@Composable
fun SessionLineChart(
    pointsData: List<ChartDataPoint>,
    unitLabel: String,
    lineColor: Color,
    valueFormatter: (Double) -> String,
    modifier: Modifier = Modifier,
    emptyIcon: ImageVector = Icons.AutoMirrored.Rounded.ShowChart
) {
    val locale = LocalLocale.current.platformLocale
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val textMeasurer = rememberTextMeasurer()
    val dateFormat = remember(locale) { SimpleDateFormat("dd.MM", locale) }
    val fullDateFormat = remember(locale) { SimpleDateFormat("dd.MM.yy HH:mm", locale) }
    val axisLabelStyle = MaterialTheme.typography.labelSmall.copy(
        color = onSurfaceVariant
    )

    var selectedIndex by remember(pointsData) {
        mutableStateOf<Int?>(if (pointsData.isNotEmpty()) pointsData.lastIndex else null)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp),
        color = surfaceColor,
        shape = RoundedCornerShape(24.dp)
    ) {
        if (pointsData.size < 2) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = emptyIcon,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = lineColor.copy(alpha = 0.7f)
                    )
                    Text(
                        text = stringResource(R.string.complete_two_trainings),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.to_see_progress),
                        style = MaterialTheme.typography.bodySmall,
                        color = onSurfaceVariant
                    )
                }
            }
        } else {
            val activeIdx = (selectedIndex ?: pointsData.lastIndex).coerceIn(0, pointsData.lastIndex)
            val activePoint = pointsData[activeIdx]

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 14.dp, bottom = 12.dp, start = 14.dp, end = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${valueFormatter(activePoint.value)} $unitLabel",
                        style = MaterialTheme.typography.titleMedium,
                        color = lineColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = fullDateFormat.format(Date(activePoint.timestamp)),
                        style = MaterialTheme.typography.bodySmall,
                        color = onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 42.dp, end = 14.dp, top = 12.dp, bottom = 24.dp)
                        .pointerInput(pointsData) {
                            detectTapGestures { offset ->
                                val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                selectedIndex = (ratio * (pointsData.size - 1)).roundToInt()
                                    .coerceIn(0, pointsData.lastIndex)
                            }
                        }
                        .pointerInput(pointsData) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                selectedIndex = (ratio * (pointsData.size - 1)).roundToInt()
                                    .coerceIn(0, pointsData.lastIndex)
                            }
                        }
                ) {
                    val minVal = pointsData.minOf { it.value }.toFloat()
                    val maxVal = pointsData.maxOf { it.value }.toFloat()
                    val range = (maxVal - minVal).coerceAtLeast(1f)
                    val paddedMin = (minVal - range * 0.12f).coerceAtLeast(0f)
                    val paddedMax = maxVal + range * 0.12f
                    val paddedRange = (paddedMax - paddedMin).coerceAtLeast(1f)

                    val gridLines = 4
                    for (i in 0..gridLines) {
                        val y = size.height * (i.toFloat() / gridLines)
                        val gridValue = paddedMax - (paddedRange * (i.toFloat() / gridLines))

                        drawLine(
                            color = onSurfaceVariant.copy(alpha = 0.14f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )

                        val label = valueFormatter(gridValue.toDouble())
                        val textLayout = textMeasurer.measure(
                            text = label,
                            style = axisLabelStyle.copy(fontSize = 11.sp)
                        )
                        drawText(
                            textLayoutResult = textLayout,
                            topLeft = Offset(
                                x = -textLayout.size.width - 8.dp.toPx(),
                                y = y - textLayout.size.height / 2f
                            )
                        )
                    }

                    val canvasPoints = pointsData.mapIndexed { index, item ->
                        val x = size.width * (index.toFloat() / (pointsData.size - 1))
                        val normalized = (item.value.toFloat() - paddedMin) / paddedRange
                        val y = size.height * (1f - normalized)
                        Offset(x, y)
                    }

                    val fillPath = Path().apply {
                        moveTo(canvasPoints.first().x, size.height)
                        canvasPoints.forEach { lineTo(it.x, it.y) }
                        lineTo(canvasPoints.last().x, size.height)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.28f),
                                lineColor.copy(alpha = 0.02f)
                            )
                        )
                    )

                    val linePath = Path().apply {
                        moveTo(canvasPoints.first().x, canvasPoints.first().y)
                        for (i in 1 until canvasPoints.size) {
                            lineTo(canvasPoints[i].x, canvasPoints[i].y)
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Vertical indicator line for selected point
                    val activeOffset = canvasPoints[activeIdx]
                    drawLine(
                        color = lineColor.copy(alpha = 0.35f),
                        start = Offset(activeOffset.x, 0f),
                        end = Offset(activeOffset.x, size.height),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    canvasPoints.forEachIndexed { index, point ->
                        val isSelected = index == activeIdx
                        drawCircle(
                            color = lineColor,
                            radius = if (isSelected) 7.dp.toPx() else 4.dp.toPx(),
                            center = point
                        )
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isSelected) 3.5.dp.toPx() else 2.dp.toPx(),
                            center = point
                        )
                    }

                    val maxLabels = 4
                    val step = maxOf(1, (pointsData.size - 1) / (maxLabels - 1))
                    val labelIndices = buildSet {
                        add(0)
                        for (i in step until pointsData.lastIndex step step) {
                            if (pointsData.lastIndex - i >= step / 2) add(i)
                        }
                        add(pointsData.lastIndex)
                    }

                    labelIndices.forEach { idx ->
                        val x = canvasPoints[idx].x
                        val dateText = dateFormat.format(Date(pointsData[idx].timestamp))
                        val labelLayout = textMeasurer.measure(
                            text = dateText,
                            style = axisLabelStyle.copy(fontSize = 10.sp)
                        )
                        val clampedX = (x - labelLayout.size.width / 2f)
                            .coerceIn(0f, (size.width - labelLayout.size.width).coerceAtLeast(0f))
                        drawText(
                            textLayoutResult = labelLayout,
                            topLeft = Offset(
                                x = clampedX,
                                y = size.height + 8.dp.toPx()
                            )
                        )
                    }
                }
            }
        }
    }
}
