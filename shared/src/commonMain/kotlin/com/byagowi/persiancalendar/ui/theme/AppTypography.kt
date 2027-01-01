package com.byagowi.persiancalendar.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

fun styledTypography(
    typography: Typography,
    font: FontFamily?,
    bold: Boolean,
    adjustMetrics: (TextStyle.() -> TextStyle)? = null,
): Typography =
    with(typography) {
        if (font == null && !bold && adjustMetrics == null) return typography

        fun TextStyle.styled() =
            copy(
                fontFamily = font ?: fontFamily,
                fontWeight = if (bold) FontWeight.Bold else fontWeight,
            ).let { adjustMetrics?.invoke(it) ?: it }
        copy(
            displayLarge = displayLarge.styled(),
            displayMedium = displayMedium.styled(),
            displaySmall = displaySmall.styled(),
            headlineLarge = headlineLarge.styled(),
            headlineMedium = headlineMedium.styled(),
            headlineSmall = headlineSmall.styled(),
            titleLarge = titleLarge.styled(),
            titleMedium = titleMedium.styled(),
            titleSmall = titleSmall.styled(),
            bodyLarge = bodyLarge.styled(),
            bodyMedium = bodyMedium.styled(),
            bodySmall = bodySmall.styled(),
            labelLarge = labelLarge.styled(),
            labelMedium = labelMedium.styled(),
            labelSmall = labelSmall.styled(),
        )
    }
