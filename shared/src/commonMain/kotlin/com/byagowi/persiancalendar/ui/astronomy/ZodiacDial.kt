package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.util.lerp

@Composable
fun zodiacRanges(isTropical: Boolean): Pair<FloatArray, Float> {
    val tropicalFraction by animateFloatAsState(
        targetValue = if (isTropical) 1f else 0f,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            ),
    )
    val zodiacRanges =
        remember { FloatArray(24) }.also { ranges ->
            val tropicalRanges =
                remember {
                    FloatArray(24) { Zodiac.entries[it / 2].tropicalRange[it % 2].toFloat() }
                }
            val iauRanges =
                remember {
                    FloatArray(24) { Zodiac.entries[it / 2].iauRange[it % 2].toFloat() }
                }
            repeat(24) { ranges[it] = lerp(iauRanges[it], tropicalRanges[it], tropicalFraction) }
        }
    return zodiacRanges to tropicalFraction
}

inline fun DrawScope.drawZodiac(
    zodiacRanges: FloatArray,
    tropicalFraction: Float,
    surfaceColor: Color,
    trianglePath: Path,
    label: DrawScope.(Int) -> Unit,
) {
    val radius = center.x
    val unit = radius / 140
    val zodiacForegroundColor = Color(0x18808080)
    run {
        trianglePath.rewind()
        trianglePath.moveTo(0f, 6 * unit)
        trianglePath.lineTo(-5 * unit, .5f * unit)
        trianglePath.lineTo(5 * unit, .5f * unit)
        trianglePath.close()
    }

    repeat(12) {
        rotate(degrees = it * 30f) {
            drawLine(
                color = Color.Gray,
                start = Offset(size.width - unit / 2, radius),
                end = Offset(size.width - 6 * unit, radius),
                strokeWidth = (if (it == 0) 2 else 1) * unit,
                alpha = if (it == 0) .5f else (tropicalFraction / 2),
            )
        }
    }
    val circleInsetStart = radius * .05f
    val circleInsetEnd = radius * 1.95f
    drawCircle(Color(0x08808080), radius = radius - circleInsetStart)
    run {
        val arcTopLeft = Offset(circleInsetStart, circleInsetStart)
        val arcSize = Size(circleInsetEnd - circleInsetStart, circleInsetEnd - circleInsetStart)
        val lineStart = Offset(radius, circleInsetStart)
        val lineEnd = Offset(radius, radius)
        repeat(12) { index ->
            val start = zodiacRanges[index * 2]
            val end = zodiacRanges[index * 2 + 1]
            rotate(degrees = -end + 90) {
                if (index % 2 == 0)
                    drawArc(
                        topLeft = arcTopLeft,
                        size = arcSize,
                        startAngle = -90f,
                        sweepAngle = end - start,
                        useCenter = true,
                        color = zodiacForegroundColor,
                    )
                drawLine(surfaceColor, lineStart, lineEnd, strokeWidth = unit)
            }
            rotate(degrees = -(start + end) / 2 + 90) {
                label(index)
            }
        }
    }
}

inline fun DrawScope.drawZodiacBodies(
    sky: AstronomyState,
    triangle: Path,
    moon: MoonRenderer,
    // Scale by the mean lunar distance in AU. TV uses a fixed orbit.
    moonY: Float = center.x * (sky.moon.dist / .002569).toFloat() * .75f,
    moonRadius: Float = center.x / 15.2f,
    orbitColor: Color = Color(0x40808080),
    orbitWidth: Float = center.x / 140,
    moonMarker: Color = Color(0x78808080),
    drawSun: DrawScope.(y: Float, radius: Float) -> Unit,
) {
    val r = center.x
    rotate(90f - sky.sun.elon.toFloat()) {
        drawSun(r / 2.5f, r / 8)
        translate(r) { drawPath(triangle, Color(0xFFEEBB22)) }
    }
    drawCircle(orbitColor, r / 4, style = Stroke(orbitWidth))
    rotate(90f - sky.moon.lon.toFloat()) {
        moon.draw(this, sky.phase, Offset(r, moonY), moonRadius)
        translate(r) { drawPath(triangle, moonMarker) }
    }
}

inline fun DrawScope.drawGeocentricLabels(sky: AstronomyState, label: DrawScope.(Int) -> Unit) {
    sky.geocentricPlanets.forEachIndexed { i, body ->
        rotate(270f - body.elon.toFloat()) { label(i) }
    }
}

inline fun DrawScope.drawHeliocentricOrbits(
    sky: AstronomyState,
    label: DrawScope.(index: Int, orbitRadius: Float) -> Unit,
) {
    val r = center.x
    repeat(8) { drawCircle(Color.Gray.copy(alpha = (9 - it) / 50f), r / 10 * (it + 2)) }
    drawCircle(Color(0xFFEEBB22), r / 35)
    sky.heliocentricPlanets.forEachIndexed { i, body ->
        rotate(90f - body.elon.toFloat()) { label(i, r / 9 * (1 + i) * .95f) }
    }
}
