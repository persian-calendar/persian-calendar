package com.byagowi.persiancalendar.web

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Season
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.moon
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.spaced_colon
import com.byagowi.persiancalendar.shared.generated.resources.sun
import com.byagowi.persiancalendar.shared.generated.resources.year_name
import com.byagowi.persiancalendar.ui.astronomy.AstronomyCell
import com.byagowi.persiancalendar.ui.astronomy.AstronomyLayout
import com.byagowi.persiancalendar.ui.astronomy.AstronomyLine
import com.byagowi.persiancalendar.ui.astronomy.AstronomyMode
import com.byagowi.persiancalendar.ui.astronomy.AstronomyModes
import com.byagowi.persiancalendar.ui.astronomy.AstronomyState
import com.byagowi.persiancalendar.ui.astronomy.AstronomyTimeSlider
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac
import com.byagowi.persiancalendar.ui.astronomy.MoonDisplay
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import com.byagowi.persiancalendar.ui.astronomy.drawZodiac
import com.byagowi.persiancalendar.ui.astronomy.geocentricPlanetsList
import com.byagowi.persiancalendar.ui.astronomy.rememberMoonRenderer
import com.byagowi.persiancalendar.ui.astronomy.zodiacRanges
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowLeftIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowRightIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.mapIcon
import com.byagowi.persiancalendar.utils.eclipseTypeTitleRes
import com.byagowi.persiancalendar.utils.symbol
import com.byagowi.persiancalendar.utils.titleStringRes
import com.byagowi.persiancalendar.utils.upcomingEclipses
import com.byagowi.persiancalendar.web.resources.notosanssymbolsregularzodiacsubset
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.seasons
import io.github.persiancalendar.calendar.PersianDate
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import com.byagowi.persiancalendar.web.resources.Res as WebRes

internal const val dayMillis = 86_400_000L
internal const val epoch = 2440588L

internal fun Long.date() = Jdn(floorDiv(dayMillis) + epoch)
internal fun Long.timeLabel(withSeconds: Boolean = false): String {
    val seconds = mod(dayMillis) / 1000
    fun twoDigits(value: Long) = (value % 60).toString().padStart(2, '0')
    val time = "${seconds / 3600}:${twoDigits(seconds / 60)}" + if (withSeconds) ":${twoDigits(seconds)}" else ""
    return time.num()
}

internal fun Long.labelWithTime(withSeconds: Boolean = false, calendar: Calendar = Calendar.SHAMSI) =
    "${timeLabel(withSeconds)}${spacedComma}${date().label(calendar)}"

@Composable
fun Astronomy(state: CalendarState) {
    val mode = state.astronomyMode
    val offset = (state.location[2] * 3600000).toLong()
    val time = remember {
        val now = Clock.System.now().toEpochMilliseconds() + offset
        mutableLongStateOf((state.selected.value - epoch) * dayMillis + now.mod(dayMillis) - offset)
    }
    LaunchedEffect(state.selected) {
        time.longValue += (state.selected - (time.longValue + offset).date()) * dayMillis
    }
    val local = time.longValue + offset
    val day = local.date()
    LaunchedEffect(day) { state.selected = day }
    if (state.mapOpen) {
        WorldMap(state, time.longValue, offset)
        return
    }
    val observer = remember(state.savedLocation) {
        if (state.savedLocation != null) Observer(state.location[0], state.location[1], 0.0) else null
    }
    val sky = remember(time.longValue, observer) { AstronomyState(time.longValue, observer) }
    state.astronomyAction?.let { action ->
        SkyDialog(action, state, time.longValue, offset) { state.astronomyAction = null }
    }
    DisposableEffect(Unit) {
        onDispose { state.astronomyAction = null }
    }
    val size = LocalWindowInfo.current.containerDpSize
    val details: @Composable () -> Unit = {
        val eclipses = remember(day, observer) {
            upcomingEclipses(Time.fromMillisecondsSince1970((day.value - epoch) * dayMillis - offset), observer)
        }
        eclipses.forEach { [solar, kind, peak] ->
            val title = stringResource(eclipseTypeTitleRes(solar, kind))
            AstronomyLine(stringResource(Res.string.next_x, title) + ": " + (peak.toMillisecondsSince1970() + offset).labelWithTime())
        }
        val persian = day.toPersianDate()
        val isPersian = state.language == "fa"
        val animal = ChineseZodiac.fromPersianCalendar(persian).format(false, isPersian, isPersian)
        AstronomyLine(stringResource(Res.string.year_name) + stringResource(Res.string.spaced_colon) + animal)
        val instants = remember(persian.year) {
            val year = Jdn(PersianDate(persian.year, 1, 1)).toCivilDate().year
            val current = seasons(year)
            listOf(current.juneSolstice, current.septemberEquinox, current.decemberSolstice, seasons(year + 1).marchEquinox)
        }
        repeat(2) { row ->
            Row(Modifier.padding(top = 8.dp)) {
                repeat(2) { col ->
                    val index = row * 2 + col
                    val season = Season.entries[(index + if (state.location[0] < 0) 3 else 1) % 4]
                    val instant = instants[index].toMillisecondsSince1970()
                    AstronomyCell(season.color, stringResource(season.nameStringRes), (instant + offset).labelWithTime(withSeconds = true),
                        Modifier.weight(1f).clickable { time.longValue = instant })
                }
            }
        }
        if (mode == AstronomyMode.EARTH) Row(Modifier.padding(top = 8.dp)) {
            listOf(sky.sun.elon, sky.moon.lon).forEachIndexed { index, longitude ->
                val zodiac = if (state.tropical) Zodiac.fromTropical(longitude) else Zodiac.fromIau(longitude)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    AstronomyCell(
                        if (index == 0) Color(0xcceaaa00) else Color(0xcc606060),
                        stringResource(if (index == 0) Res.string.sun else Res.string.moon),
                        zodiac.symbol + " " + stringResource(zodiac.titleRes),
                    )
                }
            }
        }
    }
    val slider: @Composable () -> Unit = {
        Text(local.labelWithTime(), Modifier.fillMaxWidth().clickable { state.picking = true }, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIconButton(keyboardArrowLeftIcon, stringResource(Res.string.previous_x, stringResource(Res.string.day))) { time.longValue -= dayMillis }
            AstronomyTimeSlider(time)
            AppIconButton(keyboardArrowRightIcon, stringResource(Res.string.next_x, stringResource(Res.string.day))) { time.longValue += dayMillis }
        }
    }
    Panel(Modifier.fillMaxSize()) {
        AstronomyLayout(
            landscape = size.width > size.height,
            bottomPadding = 0.dp,
            details = { Column(it) { details() } },
            chart = { modifier ->
                Orbit(sky, mode, state.tropical, modifier, openMap = { state.openPage("map") }) { state.astronomyMode = it }
            },
            slider = slider,
        )
    }
}

private fun DrawScope.body(painter: Painter, y: Float, radius: Float) {
    translate(center.x - radius, y - radius) {
        with(painter) { draw(Size(radius * 2, radius * 2)) }
    }
}

@Composable
private fun Orbit(
    sky: AstronomyState, mode: AstronomyMode, tropical: Boolean, modifier: Modifier,
    openMap: () -> Unit, select: (AstronomyMode) -> Unit,
) {
    val [ranges, fraction] = zodiacRanges(tropical)
    val triangle = remember { Path() }
    val labels = Zodiac.entries.map { it.shortTitle }
    val measure = rememberTextMeasurer(cacheSize = 32)
    val style = MaterialTheme.typography.bodyMedium.copy(color = LocalContentColor.current)
    val symbolFont = FontFamily(Font(WebRes.font.notosanssymbolsregularzodiacsubset))
    val surface = MaterialTheme.colorScheme.surface
    val earth = painterResource(AstronomyMode.EARTH.icon)
    val sun = painterResource(AstronomyMode.SUN.icon)
    val moon = rememberMoonRenderer()
    val bodies = if (mode == AstronomyMode.SUN) AstronomyState.heliocentricPlanetsList else geocentricPlanetsList
    val names = bodies.map { stringResource(it.titleStringRes) + " " + it.symbol }
    Box(modifier, contentAlignment = Alignment.Center) {
        AstronomyModes(mode, select, sky.phase)
        NavigationRailItem(
            modifier = Modifier.size(56.dp).align(Alignment.CenterEnd),
            selected = false,
            onClick = openMap,
            icon = { Icon(mapIcon, stringResource(Res.string.map)) },
        )
        Box(Modifier.padding(horizontal = 56.dp)) {
            if (mode == AstronomyMode.MOON) MoonDisplay(sky, numeral)
            else Canvas(Modifier.aspectRatio(1f)) {
                val r = center.x
                fun DrawScope.label(text: String, y: Float, scale: Float, color: Color, font: FontFamily? = style.fontFamily) {
                    val line = measure.measure(text, style.copy(fontFamily = font, fontSize = (r * scale).toSp(), color = color))
                    drawText(line, topLeft = Offset(r - line.size.width / 2f, y - line.firstBaseline))
                }
                if (mode == AstronomyMode.EARTH) {
                    drawZodiac(ranges, fraction, surface, triangle) { index ->
                        label(labels[index], r * .12f, 1f / 14, Color.Gray)
                        label(Zodiac.entries[index].symbol, r * .25f, 1f / 7, Color(0x38808080), symbolFont)
                    }
                    body(earth, r, r / 12)
                    rotate(90f - sky.sun.elon.toFloat()) {
                        body(sun, r / 2.5f, r / 8)
                        translate(left = r) { drawPath(triangle, Color(0xffeebb22)) }
                    }
                    drawCircle(Color(0x40808080), r * .25f, style = Stroke(r / 140))
                    rotate(90f - sky.moon.lon.toFloat()) {
                        moon.draw(this, sky.phase, Offset(r, r * (sky.moon.dist / .002569).toFloat() * .75f), r / 15.2f)
                        translate(left = r) { drawPath(triangle, Color(0x78808080)) }
                    }
                    sky.geocentricPlanets.forEachIndexed { i, body ->
                        rotate(270f - body.elon.toFloat()) {
                            label(names[i], r + r * listOf(.37f, .45f, .66f, .74f, .82f)[i], 1f / 15, Color.Gray)
                        }
                    }
                } else {
                    repeat(8) { drawCircle(Color.Gray.copy(alpha = (9 - it) / 50f), r / 10 * (it + 2)) }
                    drawCircle(Color(0xffeebb22), r / 35)
                    sky.heliocentricPlanets.forEachIndexed { i, body ->
                        rotate(90f - body.elon.toFloat()) {
                            label(names[i], r - r / 9 * (1 + i) * .95f, 1f / 11, style.color)
                        }
                    }
                }
            }
        }
    }
}
