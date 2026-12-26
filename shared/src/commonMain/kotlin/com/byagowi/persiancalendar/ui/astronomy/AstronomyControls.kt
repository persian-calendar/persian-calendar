package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.SplineBasedFloatDecayAnimationSpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

@Composable
fun BoxScope.AstronomyModes(
    mode: AstronomyMode,
    onModeChange: (AstronomyMode) -> Unit,
    phase: Double,
    modifier: Modifier = Modifier,
) {
    Column(Modifier.align(Alignment.CenterStart)) {
        AstronomyMode.entries.forEach {
            NavigationRailItem(
                modifier = Modifier.size(56.dp),
                selected = mode == it,
                onClick = { onModeChange(it) },
                icon = {
                    if (it == AstronomyMode.MOON) {
                        val renderer = rememberMoonRenderer()
                        val title = stringResource(it.title)
                        Canvas(modifier.size(24.dp).semantics { contentDescription = title }) {
                            renderer.draw(this, phase)
                        }
                    } else Icon(
                        imageVector = vectorResource(it.icon),
                        modifier = Modifier.size(24.dp),
                        contentDescription = stringResource(it.title),
                        tint = Color.Unspecified,
                    )
                },
            )
        }
    }
}

private const val oneMinute = 60_000L

@Composable
fun RowScope.AstronomyTimeSlider(timeInMillis: MutableLongState) {
    val primary = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val onDelta: (Float) -> Unit = { velocity ->
        timeInMillis.longValue += (oneMinute * velocity).toInt()
    }
    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .height(46.dp)
            .weight(weight = 1f)
            .draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState(onDelta),
                onDragStopped = { velocity ->
                    animateDecay(
                        initialValue = 0f,
                        initialVelocity = velocity,
                        animationSpec = SplineBasedFloatDecayAnimationSpec(density),
                    ) { _, velocity -> if (velocity.isFinite()) onDelta(velocity / 20) }
                },
            )
            .drawWithContent {
                val space = 10.dp.toPx()
                val linesCount = this.size.width.toInt() / space.roundToInt()
                repeat(linesCount) {
                    val x = it * space + timeInMillis.longValue / oneMinute % space
                    val deviation = 2 * (it - linesCount / 2f) / linesCount
                    drawLine(
                        color = primary,
                        start = Offset(x = x, y = 0f),
                        end = Offset(x = x, y = this.size.height),
                        strokeWidth = 2.dp.toPx(),
                        alpha = cos(deviation * PI.toFloat() / 2),
                    )
                }
            },
    )
}
