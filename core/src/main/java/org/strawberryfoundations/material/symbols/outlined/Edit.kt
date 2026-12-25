package org.strawberryfoundations.material.symbols.outlined

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import org.strawberryfoundations.material.symbols.MaterialSymbols

val MaterialSymbols.Outlined.Edit: ImageVector
    get() {
        val current = _edit
        if (current != null) return current

        return ImageVector.Builder(
            name = "Outlined.Edit",
            defaultWidth = 24.0.dp,
            defaultHeight = 24.0.dp,
            viewportWidth = 960.0f,
            viewportHeight = 960.0f,
        ).apply {
            path(
                fill = SolidColor(Color(0xFFE3E3E3)),
            ) {
                moveTo(x = 200.0f, y = 760.0f)
                lineToRelative(dx = 57.0f, dy = 0.0f)
                lineToRelative(dx = 391.0f, dy = -391.0f)
                lineToRelative(dx = -57.0f, dy = -57.0f)
                lineToRelative(dx = -391.0f, dy = 391.0f)
                close()
                moveToRelative(dx = -40.0f, dy = 80.0f)
                quadToRelative(dx1 = -17.0f, dy1 = 0.0f, dx2 = -28.5f, dy2 = -11.5f)
                reflectiveQuadTo(x1 = 120.0f, y1 = 800.0f)
                lineToRelative(dx = 0.0f, dy = -97.0f)
                quadToRelative(dx1 = 0.0f, dy1 = -16.0f, dx2 = 6.0f, dy2 = -30.5f)
                reflectiveQuadToRelative(dx1 = 17.0f, dy1 = -25.5f)
                lineToRelative(dx = 505.0f, dy = -504.0f)
                quadToRelative(dx1 = 12.0f, dy1 = -11.0f, dx2 = 26.5f, dy2 = -17.0f)
                reflectiveQuadToRelative(dx1 = 30.5f, dy1 = -6.0f)
                reflectiveQuadToRelative(dx1 = 31.0f, dy1 = 6.0f)
                reflectiveQuadToRelative(dx1 = 26.0f, dy1 = 18.0f)
                lineToRelative(dx = 55.0f, dy = 56.0f)
                quadToRelative(dx1 = 12.0f, dy1 = 11.0f, dx2 = 17.5f, dy2 = 26.0f)
                reflectiveQuadToRelative(dx1 = 5.5f, dy1 = 30.0f)
                quadToRelative(dx1 = 0.0f, dy1 = 16.0f, dx2 = -5.5f, dy2 = 30.5f)
                reflectiveQuadTo(x1 = 817.0f, y1 = 313.0f)
                lineTo(x = 313.0f, y = 817.0f)
                quadToRelative(dx1 = -11.0f, dy1 = 11.0f, dx2 = -25.5f, dy2 = 17.0f)
                reflectiveQuadToRelative(dx1 = -30.5f, dy1 = 6.0f)
                close()
                moveToRelative(dx = 600.0f, dy = -584.0f)
                lineToRelative(dx = -56.0f, dy = -56.0f)
                close()
                moveToRelative(dx = -141.0f, dy = 85.0f)
                lineToRelative(dx = -28.0f, dy = -29.0f)
                lineToRelative(dx = 57.0f, dy = 57.0f)
                close()
            }
        }.build().also { _edit = it }
    }

@Suppress("ObjectPropertyName")
private var _edit: ImageVector? = null
