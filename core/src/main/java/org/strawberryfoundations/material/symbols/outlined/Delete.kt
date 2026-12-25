package org.strawberryfoundations.material.symbols.outlined

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import org.strawberryfoundations.material.symbols.MaterialSymbols

val MaterialSymbols.Outlined.Delete: ImageVector
    get() {
        val current = _delete
        if (current != null) return current

        return ImageVector.Builder(
            name = "Outlined.Delete",
            defaultWidth = 24.0.dp,
            defaultHeight = 24.0.dp,
            viewportWidth = 960.0f,
            viewportHeight = 960.0f,
        ).apply {
            path(
                fill = SolidColor(Color(0xFFE3E3E3)),
            ) {
                moveTo(x = 280.0f, y = 840.0f)
                quadToRelative(dx1 = -33.0f, dy1 = 0.0f, dx2 = -56.5f, dy2 = -23.5f)
                reflectiveQuadTo(x1 = 200.0f, y1 = 760.0f)
                lineToRelative(dx = 0.0f, dy = -520.0f)
                quadToRelative(dx1 = -17.0f, dy1 = 0.0f, dx2 = -28.5f, dy2 = -11.5f)
                reflectiveQuadTo(x1 = 160.0f, y1 = 200.0f)
                reflectiveQuadToRelative(dx1 = 11.5f, dy1 = -28.5f)
                reflectiveQuadTo(x1 = 200.0f, y1 = 160.0f)
                lineToRelative(dx = 160.0f, dy = 0.0f)
                quadToRelative(dx1 = 0.0f, dy1 = -17.0f, dx2 = 11.5f, dy2 = -28.5f)
                reflectiveQuadTo(x1 = 400.0f, y1 = 120.0f)
                lineToRelative(dx = 160.0f, dy = 0.0f)
                quadToRelative(dx1 = 17.0f, dy1 = 0.0f, dx2 = 28.5f, dy2 = 11.5f)
                reflectiveQuadTo(x1 = 600.0f, y1 = 160.0f)
                lineToRelative(dx = 160.0f, dy = 0.0f)
                quadToRelative(dx1 = 17.0f, dy1 = 0.0f, dx2 = 28.5f, dy2 = 11.5f)
                reflectiveQuadTo(x1 = 800.0f, y1 = 200.0f)
                reflectiveQuadToRelative(dx1 = -11.5f, dy1 = 28.5f)
                reflectiveQuadTo(x1 = 760.0f, y1 = 240.0f)
                lineToRelative(dx = 0.0f, dy = 520.0f)
                quadToRelative(dx1 = 0.0f, dy1 = 33.0f, dx2 = -23.5f, dy2 = 56.5f)
                reflectiveQuadTo(x1 = 680.0f, y1 = 840.0f)
                close()
                moveToRelative(dx = 400.0f, dy = -600.0f)
                lineTo(x = 280.0f, y = 240.0f)
                lineToRelative(dx = 0.0f, dy = 520.0f)
                lineToRelative(dx = 400.0f, dy = 0.0f)
                close()
                moveTo(x = 400.0f, y = 680.0f)
                quadToRelative(dx1 = 17.0f, dy1 = 0.0f, dx2 = 28.5f, dy2 = -11.5f)
                reflectiveQuadTo(x1 = 440.0f, y1 = 640.0f)
                lineToRelative(dx = 0.0f, dy = -280.0f)
                quadToRelative(dx1 = 0.0f, dy1 = -17.0f, dx2 = -11.5f, dy2 = -28.5f)
                reflectiveQuadTo(x1 = 400.0f, y1 = 320.0f)
                reflectiveQuadToRelative(dx1 = -28.5f, dy1 = 11.5f)
                reflectiveQuadTo(x1 = 360.0f, y1 = 360.0f)
                lineToRelative(dx = 0.0f, dy = 280.0f)
                quadToRelative(dx1 = 0.0f, dy1 = 17.0f, dx2 = 11.5f, dy2 = 28.5f)
                reflectiveQuadTo(x1 = 400.0f, y1 = 680.0f)
                moveToRelative(dx = 160.0f, dy = 0.0f)
                quadToRelative(dx1 = 17.0f, dy1 = 0.0f, dx2 = 28.5f, dy2 = -11.5f)
                reflectiveQuadTo(x1 = 600.0f, y1 = 640.0f)
                lineToRelative(dx = 0.0f, dy = -280.0f)
                quadToRelative(dx1 = 0.0f, dy1 = -17.0f, dx2 = -11.5f, dy2 = -28.5f)
                reflectiveQuadTo(x1 = 560.0f, y1 = 320.0f)
                reflectiveQuadToRelative(dx1 = -28.5f, dy1 = 11.5f)
                reflectiveQuadTo(x1 = 520.0f, y1 = 360.0f)
                lineToRelative(dx = 0.0f, dy = 280.0f)
                quadToRelative(dx1 = 0.0f, dy1 = 17.0f, dx2 = 11.5f, dy2 = 28.5f)
                reflectiveQuadTo(x1 = 560.0f, y1 = 680.0f)
                moveTo(x = 280.0f, y = 240.0f)
                lineToRelative(dx = 0.0f, dy = 520.0f)
                close()
            }
        }.build().also { _delete = it }
    }

@Suppress("ObjectPropertyName")
private var _delete: ImageVector? = null
