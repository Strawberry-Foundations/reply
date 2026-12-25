package org.strawberryfoundations.material.symbols.filled

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import org.strawberryfoundations.material.symbols.MaterialSymbols

val MaterialSymbols.Filled.Package2: ImageVector
    get() {
        val current = _package2
        if (current != null) return current

        return ImageVector.Builder(
            name = "Filled.Package2",
            defaultWidth = 24.0.dp,
            defaultHeight = 24.0.dp,
            viewportWidth = 960.0f,
            viewportHeight = 960.0f,
        ).apply {
            path(
                fill = SolidColor(Color(0xFFE3E3E3)),
            ) {
                moveTo(x = 440.0f, y = 869.0f)
                lineToRelative(dx = 0.0f, dy = -366.0f)
                lineTo(x = 120.0f, y = 318.0f)
                lineToRelative(dx = 0.0f, dy = 321.0f)
                quadToRelative(dx1 = 0.0f, dy1 = 22.0f, dx2 = 10.5f, dy2 = 40.0f)
                reflectiveQuadToRelative(dx1 = 29.5f, dy1 = 29.0f)
                close()
                moveToRelative(dx = 80.0f, dy = 0.0f)
                lineToRelative(dx = 280.0f, dy = -161.0f)
                quadToRelative(dx1 = 19.0f, dy1 = -11.0f, dx2 = 29.5f, dy2 = -29.0f)
                reflectiveQuadToRelative(dx1 = 10.5f, dy1 = -40.0f)
                lineToRelative(dx = 0.0f, dy = -321.0f)
                lineTo(x = 520.0f, y = 503.0f)
                close()
                moveToRelative(dx = 159.0f, dy = -550.0f)
                lineToRelative(dx = 118.0f, dy = -69.0f)
                lineToRelative(dx = -277.0f, dy = -159.0f)
                quadToRelative(dx1 = -19.0f, dy1 = -11.0f, dx2 = -40.0f, dy2 = -11.0f)
                reflectiveQuadToRelative(dx1 = -40.0f, dy1 = 11.0f)
                lineToRelative(dx = -79.0f, dy = 45.0f)
                close()
                moveTo(x = 480.0f, y = 434.0f)
                lineToRelative(dx = 119.0f, dy = -68.0f)
                lineToRelative(dx = -317.0f, dy = -184.0f)
                lineToRelative(dx = -120.0f, dy = 69.0f)
                close()
            }
        }.build().also { _package2 = it }
    }

@Suppress("ObjectPropertyName")
private var _package2: ImageVector? = null
