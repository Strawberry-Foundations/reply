package org.strawberryfoundations.material.symbols.default

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import org.strawberryfoundations.material.symbols.MaterialSymbols

val MaterialSymbols.Default.Check: ImageVector
    get() {
        val current = _check
        if (current != null) return current

        return ImageVector.Builder(
            name = "Default.Check",
            defaultWidth = 24.0.dp,
            defaultHeight = 24.0.dp,
            viewportWidth = 960.0f,
            viewportHeight = 960.0f,
        ).apply {
            path(
                fill = SolidColor(Color(0xFFE3E3E3)),
            ) {
                moveTo(x = 382.0f, y = 597.87f)
                lineToRelative(dx = 334.7f, dy = -334.7f)
                quadToRelative(dx1 = 13.67f, dy1 = -13.67f, dx2 = 32.06f, dy2 = -13.67f)
                reflectiveQuadToRelative(dx1 = 32.07f, dy1 = 13.67f)
                quadToRelative(dx1 = 13.67f, dy1 = 13.68f, dx2 = 13.67f, dy2 = 32.45f)
                reflectiveQuadToRelative(dx1 = -13.67f, dy1 = 32.45f)
                lineTo(x = 414.07f, y = 695.58997f)
                quadToRelative(dx1 = -13.68f, dy1 = 13.67f, dx2 = -32.07f, dy2 = 13.67f)
                reflectiveQuadToRelative(dx1 = -32.07f, dy1 = -13.67f)
                lineTo(x = 178.41f, y = 524.07f)
                quadToRelative(dx1 = -13.67f, dy1 = -13.68f, dx2 = -13.29f, dy2 = -32.45f)
                reflectiveQuadToRelative(dx1 = 14.05f, dy1 = -32.45f)
                reflectiveQuadToRelative(dx1 = 32.45f, dy1 = -13.67f)
                reflectiveQuadToRelative(dx1 = 32.45f, dy1 = 13.67f)
                close()
            }
        }.build().also { _check = it }
    }

@Suppress("ObjectPropertyName")
private var _check: ImageVector? = null
