package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos

@Composable
fun rememberDaylightAnimation(): State<Float> {
    val fraction = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fraction.animateTo(1f, spring(stiffness = Spring.StiffnessVeryLow, visibilityThreshold = .0000001f))
    }
    return fraction.asState()
}

fun daylightProgress(hour: Double, sunrise: Double, sunset: Double): Float {
    if (hour !in 0.0..24.0 || sunrise !in 0.0..24.0 || sunset !in 0.0..24.0 || sunrise >= sunset) return 0f
    return when {
        hour < sunrise -> .17 * hour / sunrise
        hour <= sunset -> .17 + .66 * (hour - sunrise) / (sunset - sunrise)
        else -> .83 + .17 * (hour - sunset) / (24 - sunset)
    }.toFloat()
}

/** Daylight curve by Mehdi Dimyadi. Cache the paths for the duration of the animation. */
class DaylightGraph(
    private val width: Float,
    private val height: Float,
    day: Color,
    midday: Color,
    private val night: Color,
    private val line: Color,
) {
    private fun y(value: Float) = height * (.55 + cos(value * 2 * PI) * .45).toFloat()

    private val path =
        Path().apply {
            moveTo(0f, height)
            val steps = width.toInt().coerceAtLeast(1)
            for (i in 1..steps) lineTo(width * i / steps, y(i.toFloat() / steps))
        }
    private val nightPath =
        Path().apply {
            addPath(path)
            lineTo(width, 0f)
            lineTo(0f, 0f)
            close()
        }
    private val gradient = Brush.horizontalGradient(.17f to day, .5f to midday, .83f to day)

    fun draw(scope: DrawScope, progress: Float): Offset =
        with(scope) {
            val rtl = layoutDirection == LayoutDirection.Rtl
            val center = Offset(width * if (rtl) 1f - progress else progress, y(progress))
            val left = if (rtl) center.x else 0f
            val right = if (rtl) width else center.x
            val horizon = height * .75f
            clipRect(left = left, right = right, bottom = horizon) { drawPath(path, gradient) }
            clipRect(left = left, right = right, top = horizon) { drawPath(nightPath, night) }
            val stroke = 1.dp.toPx()
            drawPath(path, line, style = Stroke(stroke))
            drawLine(line, Offset(0f, horizon), Offset(width, horizon), stroke)

            fun tick(at: Float, top: Float, bottom: Float) {
                drawLine(line, Offset(width * at, height * top), Offset(width * at, height * bottom), .75.dp.toPx())
            }
            tick(.17f, .3f, .7f)
            tick(.83f, .3f, .7f)
            tick(.5f, .7f, .8f)
            center
        }
}
