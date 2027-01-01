package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.foundation.Canvas
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.utils.symbol
import com.byagowi.persiancalendar.utils.titleStringRes
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val geocentricDistances = listOf(2.5f, 3.25f, 5.25f, 6f, 6.75f)

private fun DrawScope.body(painter: Painter, y: Float, radius: Float) {
    translate(center.x - radius, y - radius) {
        with(painter) { draw(Size(radius * 2, radius * 2)) }
    }
}

@Composable
fun OrbitChart(
    sky: AstronomyState,
    time: MutableLongState,
    mode: AstronomyMode,
    tropical: Boolean,
    isScaled: Boolean,
    symbolFont: FontFamily,
    modifier: Modifier = Modifier,
    drawArcText: (DrawScope.(String, Float, Float, Color, Boolean) -> Unit)? = null,
    drawSolarBody: (DrawScope.(Boolean, Float, Float) -> Unit)? = null,
) {
    val [ranges, fraction] = zodiacRanges(tropical)
    val triangle = remember { Path() }
    val labels = Zodiac.entries.map { it.shortTitle }
    val measure = rememberTextMeasurer(cacheSize = 32)
    val style = MaterialTheme.typography.bodyMedium.copy(color = LocalContentColor.current)
    val surface by animateColor(MaterialTheme.colorScheme.surface)
    val earth = if (drawSolarBody == null) painterResource(AstronomyMode.EARTH.icon) else null
    val sun = if (drawSolarBody == null) painterResource(AstronomyMode.SUN.icon) else null
    val moon = rememberMoonRenderer()
    val bodies = if (mode == AstronomyMode.SUN) AstronomyState.heliocentricPlanetsList else geocentricPlanetsList
    val names = bodies.map { stringResource(it.titleStringRes) + " " + it.symbol }
    Canvas(
        modifier.then(if (mode == AstronomyMode.EARTH) Modifier.zodiacDrag(time, isScaled) else Modifier),
    ) {
        val r = center.x

        fun DrawScope.label(text: String, y: Float, scale: Float, color: Color, font: FontFamily? = style.fontFamily) {
            val line = measure.measure(text, style.copy(fontFamily = font, fontSize = (r * scale).toSp(), color = color))
            drawText(line, topLeft = Offset(r - line.size.width / 2f, y - line.firstBaseline))
        }

        fun DrawScope.arc(text: String, radius: Float, scale: Float, color: Color, below: Boolean = false) {
            if (drawArcText != null)
                drawArcText(text, radius, r * scale, color, below)
            else
                label(text, if (below) r + radius else r - radius, scale, color)
        }
        if (mode == AstronomyMode.EARTH) {
            drawZodiac(ranges, fraction, surface, triangle) { index ->
                arc(labels[index], r * .88f, 1f / 14, Color.Gray)
                label(Zodiac.entries[index].symbol, r * .25f, 1f / 7, Color(0x38808080), symbolFont)
            }
            if (drawSolarBody != null)
                drawSolarBody(false, r, r / 12)
            else
                earth?.let { body(it, r, r / 12) }
            drawZodiacBodies(sky, triangle, moon) { y, radius ->
                if (drawSolarBody != null)
                    drawSolarBody(true, y, radius)
                else
                    sun?.let { body(it, y, radius) }
            }
            drawGeocentricLabels(sky) { i ->
                val radius = r / 9 * (1 + geocentricDistances[i]) * .95f
                arc(names[i], radius, 1f / 15, style.color.copy(alpha = 120f / 255), below = true)
            }
        } else {
            drawHeliocentricOrbits(sky) { i, orbitRadius ->
                arc(names[i], orbitRadius, 1f / 11, style.color)
            }
        }
    }
}
