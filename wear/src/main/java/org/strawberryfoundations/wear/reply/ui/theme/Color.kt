package org.strawberryfoundations.wear.reply.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme


val colorPalette = ColorScheme(
    primary = Color(0xFFE57373),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFFB75D5D),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFFF8A65),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFFB26A5E),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFF06292),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFFB2557A),
    onTertiaryContainer = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFE0CECC),
    background = Color.Black,
    onBackground = Color.White,
    error = Color(0xFFCF6679),
    onError = Color.Black,
    errorContainer = Color(0xFFB00020),
    onErrorContainer = Color.White,
    outline = Color(0xFFBCAAA4),
    outlineVariant = Color(0xFF8D6E63),
    surfaceContainerLow = Color(0xFF1F1818),
    surfaceContainer = Color(0xFF2D2323),
    surfaceContainerHigh = Color(0xFF3A2E2E),
)

object AppColors {
    val Positive = Color(0xFF66BB6A)
    val Negative = Color(0xFFFF5252)
    val Warning = Color(0xFFFFB74D)
    val DefaultExercisePresets = listOf(
        "#E57373",
        "#FF8A65",
        "#F06292",
        "#BA68C8",
        "#64B5F6",
        "#4DB6AC",
        "#81C784",
        "#FFD54F",
    )
}