package org.strawberryfoundations.wear.reply.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.CurvedTextStyle
import androidx.wear.compose.material3.Typography
import org.strawberryfoundations.wear.reply.ui.theme.font.GoogleSansFlex

val googleSansFlex = GoogleSansFlex()

val Typography = Typography(
    defaultFontFamily = googleSansFlex.labelLargeFontFamily,

    displayLarge = TextStyle(
        fontFamily = googleSansFlex.displayFontFamily,
        fontSize = 17.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
    ),

    displayMedium = TextStyle(
        fontFamily = googleSansFlex.titleMediumFontFamily,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
    ),

    displaySmall = TextStyle(
        fontFamily = googleSansFlex.titleMediumFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),

    titleLarge = TextStyle(
        fontFamily = googleSansFlex.titleMediumFontFamily,
        fontSize = 17.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
    ),

    titleMedium = TextStyle(
        fontFamily = googleSansFlex.titleMediumFontFamily,
        fontSize = 15.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp,
    ),

    titleSmall = TextStyle(
        fontFamily = googleSansFlex.titleMediumFontFamily,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp,
    ),

    bodyLarge = TextStyle(
        fontFamily = googleSansFlex.labelLargeFontFamily,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),

    bodyMedium = TextStyle(
        fontFamily = googleSansFlex.labelLargeFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),

    bodySmall = TextStyle(
        fontFamily = googleSansFlex.labelLargeFontFamily,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.sp,
    ),

    bodyExtraSmall = TextStyle(
        fontFamily = googleSansFlex.labelLargeFontFamily,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.sp,
    ),

    labelLarge = TextStyle(
        fontFamily = googleSansFlex.displayLargeFontFamily,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
    ),

    labelMedium = TextStyle(
        fontFamily = googleSansFlex.labelFontFamily,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp,
    ),

    labelSmall = TextStyle(
        fontFamily = googleSansFlex.labelFontFamily,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.sp,
    ),

    numeralExtraLarge = TextStyle(
        fontFamily = googleSansFlex.numeralDisplayFontFamily,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),

    numeralLarge = TextStyle(
        fontFamily = googleSansFlex.numeralDisplayFontFamily,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),

    numeralMedium = TextStyle(
        fontFamily = googleSansFlex.numeralFontFamily,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),

    numeralSmall = TextStyle(
        fontFamily = googleSansFlex.numeralFontFamily,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),

    numeralExtraSmall = TextStyle(
        fontFamily = googleSansFlex.numeralFontFamily,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),

    arcLarge = CurvedTextStyle(
        fontFamily = googleSansFlex.arcFontFamily,
        fontSize = 15.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
    ),

    arcMedium = CurvedTextStyle(
        fontFamily = googleSansFlex.arcFontFamily,
        fontSize = 14.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),

    arcSmall = CurvedTextStyle(
        fontFamily = googleSansFlex.arcFontFamily,
        fontSize = 12.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.sp,
    ),
)
