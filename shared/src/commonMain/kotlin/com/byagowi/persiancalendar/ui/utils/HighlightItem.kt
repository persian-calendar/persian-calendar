package com.byagowi.persiancalendar.ui.utils

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier

@Composable
fun Modifier.highlightItem(enabled: Boolean, isOnBackground: Boolean = false): Modifier {
    if (!enabled) return this
    val alpha = rememberSaveable { mutableFloatStateOf(.1f) }
    if (isOnBackground) return this
    LaunchedEffect(Unit) {
        animate(
            initialValue = alpha.floatValue,
            targetValue = 0f,
            animationSpec = tween(4000),
        ) { value, _ -> alpha.floatValue = value }
    }
    return this.background(LocalContentColor.current.copy(alpha = alpha.floatValue))
}
