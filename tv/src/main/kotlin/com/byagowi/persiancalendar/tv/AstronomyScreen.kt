package com.byagowi.persiancalendar.tv

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import com.byagowi.persiancalendar.ui.astronomy.AstronomyMode
import com.byagowi.persiancalendar.ui.astronomy.AstronomyState
import com.byagowi.persiancalendar.ui.astronomy.LunarAge
import com.byagowi.persiancalendar.ui.astronomy.PlanetaryHourRow
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import com.byagowi.persiancalendar.ui.astronomy.drawZodiac
import com.byagowi.persiancalendar.ui.astronomy.geocentricPlanetsList
import com.byagowi.persiancalendar.ui.astronomy.planetaryHours
import com.byagowi.persiancalendar.ui.astronomy.rememberMoonRenderer
import com.byagowi.persiancalendar.ui.astronomy.zodiacRanges
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.KM_PER_AU
import io.github.cosinekitty.astronomy.Observer
import java.util.Calendar
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.byagowi.persiancalendar.shared.R as Shared

@Composable
internal fun AstronomyScreen(state: TvState, focusRequester: FocusRequester) {
    val day = state.selected
    val millis = if (day == state.today) state.now else state.millis(day)
    val location = state.coordinates
    val sky = remember(millis, location) {
        AstronomyState(millis, location?.let { Observer(it.latitude, it.longitude, it.elevation) })
    }
    val age = LunarAge.fromDegrees(sky.phase)
    var showMoon by rememberSaveable { mutableStateOf(false) }
    var tropical by rememberSaveable { mutableStateOf(true) }
    var hoursOpen by rememberSaveable { mutableStateOf(false) }
    val gap = Arrangement.spacedBy(10.dp)
    Column(verticalArrangement = gap) {
        TvHeader(stringResource(Shared.string.astronomy)) {
            val label = stringResource(Shared.string.day)
            TvAction(
                stringResource(Shared.string.previous_x, label),
                enabled = day.value > supportedDates.first,
            ) { state.selected = day - 1 }
            TvDateAction(state, day, Modifier.focusRequester(focusRequester)) { state.selected = it }
            TvAction(
                stringResource(Shared.string.next_x, label),
                enabled = day.value < supportedDates.last,
            ) { state.selected = day + 1 }
            TvAction(stringResource(Shared.string.today)) { state.selected = state.today }
        }
        TvPanel(Modifier.fillMaxSize()) {
            Row(horizontalArrangement = gap) {
                Column(
                    Modifier.weight(1.1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TvText(listOf(state.time(millis), state.city).filter { it.isNotBlank() }.joinToString("  ·  "))
                    Row(horizontalArrangement = gap) {
                        TvAction(stringResource(Shared.string.zodiac_sign), Modifier.weight(1f), tropical) {
                            tropical = true
                        }
                        TvAction(stringResource(Shared.string.constellation), Modifier.weight(1f), !tropical) {
                            tropical = false
                        }
                    }
                    TvText(stringResource(R.string.sky_ecliptic_longitude), muted = true)
                    val bodies = listOf(Body.Sun, Body.Moon) + geocentricPlanetsList
                    val longitudes = listOf(sky.sun.elon, sky.moon.lon) + sky.geocentricPlanets.map { it.elon }
                    bodies.forEachIndexed { index, body ->
                        val lon = longitudes[index]
                        val sign = if (tropical) Zodiac.fromTropical(lon) else Zodiac.fromIau(lon)
                        Row(Modifier.fillMaxWidth()) {
                            TvText(stringResource(body.titleStringRes), Modifier.weight(1f))
                            TvText(state.format((lon * 10).roundToInt() / 10.0) + "°", Modifier.weight(.85f))
                            TvText(sign.shortTitle, Modifier.weight(1.15f))
                        }
                    }
                    if (location == null) {
                        TvAction(stringResource(Shared.string.set_location)) { state.goTo(Destination.Settings) }
                    } else {
                        TvAction(stringResource(Shared.string.planetary_hours), Modifier.fillMaxWidth()) { hoursOpen = true }
                        if (hoursOpen) {
                            val hour = remember(millis, state.zone) {
                                Calendar.getInstance(state.zone).apply { timeInMillis = millis }.run {
                                    get(Calendar.HOUR_OF_DAY) + get(Calendar.MINUTE) / 60.0
                                }
                            }
                            val today = day == state.today
                            val rows = remember(day, hour, location, state.zone, today) {
                                planetaryHours(day, hour, today) { state.prayers.prayTimes(it, location) }
                                    .withOvernightSunset(hour, today)
                            }
                            PlanetaryHoursDialog(state, rows, hour) { hoursOpen = false }
                        }
                    }
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(horizontalArrangement = gap) {
                        TvAction(stringResource(AstronomyMode.EARTH.title), selected = !showMoon) { showMoon = false }
                        TvAction(stringResource(AstronomyMode.MOON.title), selected = showMoon) { showMoon = true }
                    }
                    val moon = rememberMoonRenderer()
                    val chart = Modifier.weight(1f).aspectRatio(1f)
                    if (showMoon) Canvas(chart) {
                        moon.draw(this, sky.phase, angle = sky.moonTilt, altitude = sky.moonAltitude)
                    } else ZodiacChart(sky, tropical, chart)
                    val phase = stringResource(age.toPhase().title)
                    TvTitle("$phase  " + state.format((age.absolutePhaseValue * 100).roundToInt()) + "%")
                    val distance = state.numeral.formatLongNumber((sky.moon.dist * KM_PER_AU).roundToLong())
                    TvText("$distance " + stringResource(Shared.string.kilometer), muted = true)
                    if (location != null) {
                        TvText(stringResource(
                            R.string.sky_altitudes,
                            state.format(sky.sunAltitude?.roundToInt() ?: 0),
                            state.format(sky.moonAltitude?.roundToInt() ?: 0),
                        ))
                    }
                }
            }
        }
    }
}

@Composable
private fun ZodiacChart(sky: AstronomyState, tropical: Boolean, modifier: Modifier) {
    val (ranges, fraction) = zodiacRanges(tropical)
    val path = remember { Path() }
    val colors = MaterialTheme.colorScheme
    val earth = painterResource(AstronomyMode.EARTH.icon)
    val sun = painterResource(AstronomyMode.SUN.icon)
    val moon = rememberMoonRenderer()
    val labels = Zodiac.entries.map { it.shortTitle }
    val measure = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodySmall.copy(color = colors.onSurfaceVariant)
    Canvas(modifier) {
        val radius = center.x
        val diameter = radius / 4
        drawZodiac(ranges, fraction, colors.surface, path) { index ->
            val label = measure.measure(labels[index], style)
            drawText(label, topLeft = Offset(radius - label.size.width / 2f, radius * .08f))
            val symbol = measure.measure(Zodiac.entries[index].symbol + "\uFE0E", style)
            drawText(symbol, topLeft = Offset(radius - symbol.size.width / 2f, radius * .19f))
        }
        translate(radius - diameter / 2, radius - diameter / 2) {
            with(earth) { draw(Size(diameter, diameter)) }
        }
        rotate(90f - sky.sun.elon.toFloat()) {
            translate(radius - diameter / 2, radius * .4f - diameter / 2) {
                with(sun) { draw(Size(diameter, diameter)) }
            }
            translate(radius) { drawPath(path, Color(0xFFEEBB22)) }
        }
        drawCircle(colors.onSurface.copy(alpha = .24f), diameter, style = Stroke(1.dp.toPx()))
        rotate(90f - sky.moon.lon.toFloat()) {
            moon.draw(this, sky.phase, Offset(radius, radius - diameter), diameter / 4)
            translate(radius) { drawPath(path, colors.onSurfaceVariant) }
        }
    }
}

// Near the poles a sunset after midnight wraps to a clock time earlier than sunrise.
internal fun List<PlanetaryHourRow>.withOvernightSunset(hour: Double, today: Boolean): List<PlanetaryHourRow> {
    if (isEmpty() || first().from <= this[11].to) return this
    val sunset = this[11].to + 24
    val end = last().to + 24
    if (sunset >= end) return emptyList()
    val now = if (hour < last().to) hour + 24 else hour
    return mapIndexed { index, row ->
        val start = if (row.isDay) first().from else sunset
        val step = ((if (row.isDay) sunset else end) - start) / 12
        val from = start + step * (index % 12)
        val to = start + step * (index % 12 + 1)
        row.copy(from = from.mod(24.0), to = to.mod(24.0), upcoming = today && now >= from && now < to)
    }
}

@Composable
private fun PlanetaryHoursDialog(
    state: TvState,
    rows: List<PlanetaryHourRow>,
    hour: Double,
    dismiss: () -> Unit,
) {
    TvDialog(stringResource(Shared.string.planetary_hours), dismiss) {
        if (rows.isEmpty()) {
            TvText(stringResource(R.string.sky_no_sunrise))
            return@TvDialog
        }
        val start = if (hour < rows.first().from) state.selected - 1 else state.selected
        var page by rememberSaveable { mutableIntStateOf(rows.indexOfFirst { it.upcoming }.coerceAtLeast(0) / 6) }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TvAction(stringResource(R.string.sky_previous)) { page = (page + 3) % 4 }
            val period = stringResource(if (page < 2) Shared.string.day else R.string.sky_night)
            TvText(state.date(start) + "  ·  $period  " + state.format((page % 2 + 1).toString() + "/2"), Modifier.weight(1f))
            TvAction(stringResource(R.string.sky_next)) { page = (page + 1) % 4 }
        }
        rows.subList(page * 6, page * 6 + 6).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                val range = state.formatHour(row.from) + " – " + state.formatHour(row.to)
                TvText(if (row.upcoming) "●  $range" else range, Modifier.weight(1.2f))
                TvText(stringResource(row.planet.body.titleStringRes), Modifier.weight(.85f))
                TvText(stringResource(row.planet.stringRes), Modifier.weight(1.45f), muted = true)
            }
        }
    }
}
