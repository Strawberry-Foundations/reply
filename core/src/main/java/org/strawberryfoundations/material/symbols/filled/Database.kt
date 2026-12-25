package org.strawberryfoundations.material.symbols.filled

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import org.strawberryfoundations.material.symbols.MaterialSymbols

val MaterialSymbols.Filled.Database: ImageVector
    get() {
        val current = _database
        if (current != null) return current

        return ImageVector.Builder(
            name = "Filled.Database",
            defaultWidth = 24.0.dp,
            defaultHeight = 24.0.dp,
            viewportWidth = 960.0f,
            viewportHeight = 960.0f,
        ).apply {
            path(
                fill = SolidColor(Color(0xFFE3E3E3)),
            ) {
                moveTo(x = 480.0f, y = 440.0f)
                quadToRelative(dx1 = 150.0f, dy1 = 0.0f, dx2 = 255.0f, dy2 = -47.0f)
                reflectiveQuadToRelative(dx1 = 105.0f, dy1 = -113.0f)
                reflectiveQuadToRelative(dx1 = -105.0f, dy1 = -113.0f)
                reflectiveQuadToRelative(dx1 = -255.0f, dy1 = -47.0f)
                reflectiveQuadToRelative(dx1 = -255.0f, dy1 = 47.0f)
                reflectiveQuadToRelative(dx1 = -105.0f, dy1 = 113.0f)
                reflectiveQuadToRelative(dx1 = 105.0f, dy1 = 113.0f)
                reflectiveQuadToRelative(dx1 = 255.0f, dy1 = 47.0f)
                moveToRelative(dx = 0.0f, dy = 100.0f)
                quadToRelative(dx1 = 41.0f, dy1 = 0.0f, dx2 = 102.5f, dy2 = -8.5f)
                reflectiveQuadTo(x1 = 701.0f, y1 = 504.0f)
                reflectiveQuadToRelative(dx1 = 98.0f, dy1 = -49.5f)
                reflectiveQuadToRelative(dx1 = 41.0f, dy1 = -74.5f)
                lineToRelative(dx = 0.0f, dy = 100.0f)
                quadToRelative(dx1 = 0.0f, dy1 = 44.0f, dx2 = -41.0f, dy2 = 74.5f)
                reflectiveQuadTo(x1 = 701.0f, y1 = 604.0f)
                reflectiveQuadToRelative(dx1 = -118.5f, dy1 = 27.5f)
                reflectiveQuadTo(x1 = 480.0f, y1 = 640.0f)
                reflectiveQuadToRelative(dx1 = -102.5f, dy1 = -8.5f)
                reflectiveQuadTo(x1 = 259.0f, y1 = 604.0f)
                reflectiveQuadToRelative(dx1 = -98.0f, dy1 = -49.5f)
                reflectiveQuadToRelative(dx1 = -41.0f, dy1 = -74.5f)
                lineToRelative(dx = 0.0f, dy = -100.0f)
                quadToRelative(dx1 = 0.0f, dy1 = 44.0f, dx2 = 41.0f, dy2 = 74.5f)
                reflectiveQuadToRelative(dx1 = 98.0f, dy1 = 49.5f)
                reflectiveQuadToRelative(dx1 = 118.5f, dy1 = 27.5f)
                reflectiveQuadTo(x1 = 480.0f, y1 = 540.0f)
                moveToRelative(dx = 0.0f, dy = 200.0f)
                quadToRelative(dx1 = 41.0f, dy1 = 0.0f, dx2 = 102.5f, dy2 = -8.5f)
                reflectiveQuadTo(x1 = 701.0f, y1 = 704.0f)
                reflectiveQuadToRelative(dx1 = 98.0f, dy1 = -49.5f)
                reflectiveQuadToRelative(dx1 = 41.0f, dy1 = -74.5f)
                lineToRelative(dx = 0.0f, dy = 100.0f)
                quadToRelative(dx1 = 0.0f, dy1 = 44.0f, dx2 = -41.0f, dy2 = 74.5f)
                reflectiveQuadTo(x1 = 701.0f, y1 = 804.0f)
                reflectiveQuadToRelative(dx1 = -118.5f, dy1 = 27.5f)
                reflectiveQuadTo(x1 = 480.0f, y1 = 840.0f)
                reflectiveQuadToRelative(dx1 = -102.5f, dy1 = -8.5f)
                reflectiveQuadTo(x1 = 259.0f, y1 = 804.0f)
                reflectiveQuadToRelative(dx1 = -98.0f, dy1 = -49.5f)
                reflectiveQuadToRelative(dx1 = -41.0f, dy1 = -74.5f)
                lineToRelative(dx = 0.0f, dy = -100.0f)
                quadToRelative(dx1 = 0.0f, dy1 = 44.0f, dx2 = 41.0f, dy2 = 74.5f)
                reflectiveQuadToRelative(dx1 = 98.0f, dy1 = 49.5f)
                reflectiveQuadToRelative(dx1 = 118.5f, dy1 = 27.5f)
                reflectiveQuadTo(x1 = 480.0f, y1 = 740.0f)
            }
        }.build().also { _database = it }
    }

@Suppress("ObjectPropertyName")
private var _database: ImageVector? = null
