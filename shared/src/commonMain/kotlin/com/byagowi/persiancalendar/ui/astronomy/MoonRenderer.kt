package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.kilometer
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import io.github.cosinekitty.astronomy.KM_PER_AU
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.sunPosition
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToLong

// The terminator is the projection of a semicircle. Its signed width switches
// sides at the quarters, where an exactly flat arc must become a straight line.
fun DrawScope.drawMoon(
    path: Path,
    phase: Double,
    position: Offset,
    radius: Float,
    angle: Float? = null,
    altitude: Double? = null,
    flipHorizontally: Boolean = false,
    disk: (alpha: Float) -> Unit,
) {
    if (radius <= 0f) return
    val alpha = if (altitude == null) 1f else (200 + altitude.toInt() * 3).coerceIn(127, 255) / 255f
    disk(alpha)
    val degrees = phase.mod(360.0)
    val rotation = angle ?: if ((degrees < 180) xor flipHorizontally) 180f else 0f
    val r = radius * .97f
    val width = (cos(degrees * PI / 180) * r).toFloat()
    path.rewind()
    path.moveTo(0f, r)
    if (abs(width) < .001f)
        path.lineTo(0f, -r)
    else
        path.arcTo(Rect(-abs(width), -r, abs(width), r), 90f, if (width > 0) 180f else -180f, false)
    path.arcTo(Rect(-r, -r, r, r), 270f, 180f, false)
    path.close()
    translate(position.x, position.y) {
        rotate(rotation, Offset.Zero) { drawPath(path, Color.Black, alpha = alpha) }
    }
}

class MoonRenderer internal constructor(private val painter: Painter) {
    private val path = Path()

    fun draw(
        scope: DrawScope,
        phase: Double,
        position: Offset = scope.center,
        radius: Float = scope.size.minDimension / 2,
        angle: Float? = null,
        altitude: Double? = null,
        flipHorizontally: Boolean = false,
    ) = with(scope) {
        drawMoon(path, phase, position, radius, angle, altitude, flipHorizontally) { alpha ->
            translate(position.x - radius, position.y - radius) {
                with(painter) { draw(Size(radius * 2, radius * 2), alpha) }
            }
        }
    }
}

@Composable
fun rememberMoonRenderer(): MoonRenderer {
    val painter = painterResource(AstronomyMode.MOON.icon)
    return remember(painter) { MoonRenderer(painter) }
}

@Composable
fun CalendarMoon(time: Time, southernHemisphere: Boolean, modifier: Modifier = Modifier) {
    val target = remember(time) { (eclipticGeoMoon(time).lon - sunPosition(time).elon).toFloat() }
    var value by remember { mutableFloatStateOf(target - 180f) }
    LaunchedEffect(target) {
        value += 180f - (value - target + 180f).mod(360f)
    }
    val phase by animateFloatAsState(value, MaterialTheme.motionScheme.slowSpatialSpec())
    val renderer = rememberMoonRenderer()
    Canvas(modifier) { renderer.draw(this, phase.toDouble(), flipHorizontally = southernHemisphere) }
}

@Composable
fun MoonDisplay(state: AstronomyState, numeral: Numeral, modifier: Modifier = Modifier) {
    val renderer = rememberMoonRenderer()
    val sun = painterResource(AstronomyMode.SUN.icon)
    Box(Modifier.aspectRatio(1f)) {
        Canvas(modifier.matchParentSize()) {
            val r = size.minDimension / 2
            renderer.draw(this, state.phase, center, r / 3, state.moonTilt, state.moonAltitude)
            state.sunAltitude?.let { altitude ->
                val alpha = (127 + altitude.toInt() * 3).coerceIn(0, 255) / 382.5f
                val radius = r / 9
                translate(center.x - radius, center.y - r / 2 - radius) {
                    with(sun) { draw(Size(radius * 2, radius * 2), alpha) }
                }
            }
        }
        SelectionContainer(Modifier.align(Alignment.BottomCenter)) {
            Text(
                numeral.formatLongNumber((state.moon.dist * KM_PER_AU).roundToLong()) +
                    " " + stringResource(Res.string.kilometer),
                color = LocalContentColor.current.copy(alpha = AppBlendAlpha),
                modifier = Modifier.padding(bottom = 24.dp),
            )
        }
    }
}
