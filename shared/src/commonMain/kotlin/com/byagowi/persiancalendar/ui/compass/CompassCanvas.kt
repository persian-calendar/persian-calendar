// Based on https://code.google.com/p/android-salat-times/source/browse/src/com/cepmuvakkit/times/view/QiblaCompassView.java
// licensed under GPLv3
package com.byagowi.persiancalendar.ui.compass

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.kilometer
import com.byagowi.persiancalendar.ui.astronomy.AstronomyMode
import com.byagowi.persiancalendar.ui.astronomy.rememberMoonRenderer
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Observer
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CompassCanvas(
    angle: () -> Float,
    declination: Float,
    trueNorth: Boolean,
    qibla: EarthPosition.EarthHeading?,
    observer: Observer?,
    timeInMillis: Long,
    sunProgress: Float,
    numeral: Numeral,
    kaaba: Painter,
    zoom: Float,
    modifier: Modifier = Modifier,
) {
    val needle = rememberCompassNeedle()
    val directions = compassDirections(numeral)
    val entrance = remember { Animatable(listOf(15f, -15f).random()) }
    LaunchedEffect(Unit) {
        entrance.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }
    val sky =
        if (observer != null) {
            val planets =
                listOf(Body.Mercury, Body.Venus, Body.Mars, Body.Jupiter, Body.Saturn)
                    .associateWith { stringResource(it.titleStringRes) }
            remember(observer, timeInMillis, planets) { AstronomyState(observer, timeInMillis, planets) }
        } else {
            null
        }
    val sun = painterResource(AstronomyMode.SUN.icon)
    val moon = rememberMoonRenderer()
    val surface = MaterialTheme.colorScheme.surface
    val measure = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodySmall.copy(fontSize = (12 * zoom).sp, fontWeight = FontWeight.Bold)
    val kilometer = stringResource(Res.string.kilometer)
    Crossfade(qibla?.let { it.heading to it.km }, modifier) { bearing ->
        val distance = bearing?.let { numeral.formatLongNumber(it.second) + " " + kilometer }
        Canvas(Modifier.fillMaxSize()) {
            fun DrawScope.label(text: String, position: Offset, alpha: Float = 1f, outlined: Boolean = false) {
                val layout = measure.measure(text, style)
                val topLeft = position - Offset(layout.size.width / 2f, layout.firstBaseline)
                if (outlined) drawText(layout, surface, topLeft, drawStyle = Stroke(5.dp.toPx()))
                drawText(layout, Color.Gray, topLeft, alpha, drawStyle = Fill)
            }
            val heading = angle() + entrance.value + if (trueNorth) declination else 0f
            drawCompassDial(needle, heading, zoom) { index, point -> label(directions[index], point) }
            if (sky == null) return@Canvas

            // Sky positions and Qibla are geographic bearings even when the dial uses magnetic north.
            val correction = heading + if (trueNorth) 0f else declination
            val radius = compassRadius(center.x, center.y)
            val top = center - Offset(0f, radius)
            val bottom = center + Offset(0f, radius)
            val stroke = zoom.dp.toPx()

            fun position(altitude: Double) = center + Offset(0f, (altitude.toFloat() / 90 - 1) * radius)
            if (!sky.isMoonGone) {
                val rotation = sky.moonHorizon.azimuth.toFloat() - correction
                rotate(rotation) {
                    drawLine(Color.LightGray, top, bottom, stroke)
                    val point = position(sky.moonHorizon.altitude)
                    rotate(-rotation, point) {
                        moon.draw(this, sky.moon.lon - sky.sun.elon, point, radius * .08f, sky.moonTiltAngle)
                    }
                }
            }
            if (!sky.isNight)
                rotate(sky.sunHorizon.azimuth.toFloat() - correction) {
                    val color = lerp(Color(0xFFFFF9C4), Color(0xFFFF9100), sunProgress)
                    drawLine(color, top, bottom, stroke)
                    val point = position(sky.sunHorizon.altitude)
                    val r = radius / 10
                    translate(point.x - r, point.y - r) {
                        with(sun) { draw(Size(r * 2, r * 2), colorFilter = ColorFilter.tint(color)) }
                    }
                }
            if (bearing != null && distance != null)
                rotate(bearing.first - correction) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 2.dp.toPx()))
                    drawLine(Color(0xff009000), top, bottom, stroke, pathEffect = dash)
                    val r = 16.dp.toPx()
                    translate(top.x - r, top.y - r) { with(kaaba) { draw(Size(r * 2, r * 2)) } }
                    val point = center - Offset(0f, radius / 2)
                    rotate(90f, point) { label(distance, point + Offset(0f, 4.dp.toPx()), outlined = true) }
                }
            val alpha = (127 - sky.sunHorizon.altitude.toInt() * 3).coerceIn(0, 255) / 255f
            sky.planets.forEach { [title, planet] ->
                val rotation = planet.azimuth.toFloat() - correction
                rotate(rotation) {
                    val point = position(planet.altitude)
                    drawCircle(Color.Gray, radius / 120, point, alpha)
                    rotate(-rotation, point) { label(title, point - Offset(0f, radius / 40), alpha) }
                }
            }
        }
    }
}
