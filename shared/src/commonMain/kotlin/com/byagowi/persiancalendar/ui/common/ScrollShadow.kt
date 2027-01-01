package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

val LocalScrollShadowColor =
    staticCompositionLocalOf<@Composable () -> Color> {
        { Color(if (MaterialTheme.colorScheme.surface.luminance() < .5f) 0x38FFFFFF else 0x38000000) }
    }

@Composable
fun BoxScope.ScrollShadow(scrollState: ScrollState, skipTop: Boolean = false) {
    if (!skipTop) ScrollShadowImpl(scrollState, top = true)
    ScrollShadowImpl(scrollState, top = false)
}

@Composable
fun BoxScope.ScrollShadow(listState: LazyListState) {
    ScrollShadowImpl(listState, top = true)
    ScrollShadowImpl(listState, top = false)
}

@Composable
private fun BoxScope.ScrollShadowImpl(scrollState: ScrollState, top: Boolean) {
    if (scrollState.maxValue == Int.MAX_VALUE) return
    val height =
        animateDpAsState(
            targetValue =
                with(LocalDensity.current) {
                    remember(scrollState, top, this) {
                        derivedStateOf {
                            (abs((scrollState.value - (if (top) 0 else scrollState.maxValue))) / 8)
                                .toDp()
                                .coerceAtMost(8.dp)
                        }
                    }.value
                },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        )
    ScrollShadowBar(top) { height.value }
}

// It doesn't consider the amount unlike the non-lazy one
@Composable
private fun BoxScope.ScrollShadowImpl(listState: LazyListState, top: Boolean) {
    val needsShadow = if (top) listState.canScrollBackward else listState.canScrollForward
    if (!listState.canScrollBackward && !listState.canScrollForward) return
    val height =
        animateDpAsState(
            targetValue = if (needsShadow) 8.dp else 0.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        )
    ScrollShadowBar(top) { height.value }
}

@Composable
private fun BoxScope.ScrollShadowBar(top: Boolean, height: () -> Dp) {
    val color = LocalScrollShadowColor.current()
    val colors = if (top) listOf(color, Color.Transparent) else listOf(Color.Transparent, color)
    Box(
        Modifier
            .align(if (top) Alignment.TopCenter else Alignment.BottomCenter)
            .fillMaxWidth()
            .height(8.dp)
            .graphicsLayer {
                transformOrigin = TransformOrigin(.5f, if (top) 0f else 1f)
                scaleY = (height() / 8.dp).coerceAtLeast(0f)
            }.background(Brush.verticalGradient(colors)),
    )
}
