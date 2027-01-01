package com.byagowi.persiancalendar.tv

import android.hardware.GeomagneticField
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import com.byagowi.persiancalendar.entities.kaabaLocation
import com.byagowi.persiancalendar.ui.compass.compassDirections
import com.byagowi.persiancalendar.ui.compass.compassRadius
import com.byagowi.persiancalendar.ui.compass.drawCompassDial
import com.byagowi.persiancalendar.ui.compass.rememberCompassNeedle
import com.byagowi.persiancalendar.utils.toEarthPosition
import kotlin.math.roundToInt
import com.byagowi.persiancalendar.shared.R as Shared

@Composable
internal fun CompassScreen(state: TvState, focusRequester: FocusRequester) {
    val context = LocalContext.current
    val hasCompass = remember(context) { hasCompass(context) }
    val hasLevel = remember(context) { hasLevel(context) }
    var level by rememberSaveable { mutableStateOf(!hasCompass) }
    var paused by remember { mutableStateOf(false) }
    val reading = sensorReading(level, paused)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TvHeader(stringResource(if (level) Shared.string.level else Shared.string.compass)) {
            TvAction(stringResource(Shared.string.map), Modifier.focusRequester(focusRequester)) {
                state.goTo(Destination.Map)
            }
            if (hasCompass && hasLevel) {
                TvAction(stringResource(if (level) Shared.string.compass else Shared.string.level)) {
                    paused = false
                    level = !level
                }
            }
            if (!reading.unavailable) {
                TvAction(stringResource(if (paused) Shared.string.resume else Shared.string.stop)) { paused = !paused }
            }
        }
        TvPanel(Modifier.fillMaxSize()) {
            val canvas = Modifier.weight(1f).fillMaxWidth()
            when {
                reading.unavailable -> {
                    TvText(stringResource(R.string.sky_no_sensor))
                }
                reading.tilt != null -> {
                    BubbleLevel(reading.tilt, canvas)
                    val x = state.format((reading.tilt.x * 10).roundToInt() / 10.0)
                    val y = state.format((reading.tilt.y * 10).roundToInt() / 10.0)
                    TvTitle(stringResource(R.string.sky_tilt, x, y), Modifier.align(Alignment.CenterHorizontally))
                }
                reading.heading != null -> {
                    val location = state.coordinates
                    val qibla =
                        remember(location) {
                            location?.toEarthPosition()?.toEarthHeading(kaabaLocation)
                        }
                    val correction =
                        remember(location, state.today) {
                            if (location == null)
                                0f
                            else
                                GeomagneticField(
                                    location.latitude.toFloat(), location.longitude.toFloat(), location.elevation.toFloat(), state.now,
                                ).declination
                        }
                    val heading = (reading.heading + correction).mod(360f)
                    CompassFace(state, heading, qibla?.heading, canvas)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val reference = stringResource(if (location == null) R.string.sky_magnetic_north else Shared.string.true_north)
                        TvTitle("$reference  " + state.format(heading.roundToInt() % 360) + "°")
                        if (qibla == null) {
                            TvAction(stringResource(Shared.string.set_location)) { state.goTo(Destination.Settings) }
                        } else {
                            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
                                val bearing = state.format(qibla.heading.roundToInt() % 360)
                                TvTitle("●  " + stringResource(Shared.string.qibla) + "  $bearing°")
                            }
                        }
                    }
                }
                else -> {
                    TvText(stringResource(R.string.sky_loading))
                }
            }
        }
    }
}

@Composable
private fun CompassFace(state: TvState, angle: Float, qibla: Float?, modifier: Modifier) {
    val needle = rememberCompassNeedle()
    val directions = compassDirections(state.numeral)
    val measure = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        drawCompassDial(needle, angle, 1f) { index, point ->
            val text = measure.measure(directions[index], style)
            rotate(angle - index * 15f, point) {
                drawText(text, topLeft = point - Offset(text.size.width / 2f, text.size.height / 2f))
            }
        }
        if (qibla != null) {
            val point = center - Offset(0f, compassRadius(center.x, center.y) * .65f)
            rotate(qibla - angle) {
                drawLine(accent, center, point, 4.dp.toPx())
                drawCircle(accent, 7.dp.toPx(), point)
            }
        }
    }
}

@Composable
private fun BubbleLevel(tilt: Offset, modifier: Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val lines = MaterialTheme.colorScheme.onSurface
    Canvas(modifier) {
        val radius = size.minDimension * .45f
        val stroke = Stroke(2.dp.toPx())
        val displacement = tilt / tilt.getDistance().coerceAtLeast(10f)
        drawCircle(lines, radius, style = stroke)
        drawLine(lines, center - Offset(radius, 0f), center + Offset(radius, 0f))
        drawLine(lines, center - Offset(0f, radius), center + Offset(0f, radius))
        drawCircle(accent, radius * .09f, center + displacement * (radius * .9f))
        drawCircle(lines, radius * .11f, style = stroke)
    }
}
