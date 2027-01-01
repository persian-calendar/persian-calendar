package com.byagowi.persiancalendar.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val appColorAnimationSpec @Composable get() = MaterialTheme.motionScheme.slowSpatialSpec<Color>()

@Composable
fun animateColor(color: Color) = animateColorAsState(color, appColorAnimationSpec, "color")

@Composable
fun appSwitchColors(useUncheckedBorderColorForChecked: Boolean = false): SwitchColors {
    val defaultColors = SwitchDefaults.colors()
    return defaultColors.copy(
        checkedThumbColor = animateColor(defaultColors.checkedThumbColor).value,
        checkedTrackColor = animateColor(defaultColors.checkedTrackColor).value,
        checkedBorderColor =
            animateColor(
                if (useUncheckedBorderColorForChecked)
                    defaultColors.uncheckedBorderColor
                else
                    defaultColors.checkedBorderColor,
            ).value,
        checkedIconColor = animateColor(defaultColors.checkedIconColor).value,
        uncheckedThumbColor = animateColor(defaultColors.uncheckedThumbColor).value,
        uncheckedTrackColor = animateColor(defaultColors.uncheckedTrackColor).value,
        uncheckedBorderColor = animateColor(defaultColors.uncheckedBorderColor).value,
        uncheckedIconColor = animateColor(defaultColors.uncheckedIconColor).value,
    )
}
