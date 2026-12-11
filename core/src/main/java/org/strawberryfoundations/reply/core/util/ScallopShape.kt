package org.strawberryfoundations.reply.core.util

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Lightweight scalloped cookie shape so Wear OS does not need the mobile Material 3 dependency
 * solely for MaterialShapes.Cookie*.
 */
class ScallopShape(
    private val lobes: Int = 9,
    private val depthFraction: Float = 0.08f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = min(cx, cy) * (1f - depthFraction)
        val amplitude = min(cx, cy) * depthFraction
        val steps = (lobes * 16).coerceAtLeast(64)

        for (i in 0..steps) {
            val angle = (2.0 * PI * i) / steps
            val r = baseRadius + amplitude * cos(lobes * angle).toFloat()
            val x = cx + r * cos(angle).toFloat()
            val y = cy + r * sin(angle).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

val Cookie9Shape: Shape = ScallopShape(lobes = 9, depthFraction = 0.07f)
val Cookie4Shape: Shape = ScallopShape(lobes = 4, depthFraction = 0.08f)
