package com.byagowi.persiancalendar.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Jdn.Companion.dayMillis
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.moon
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.notosanssymbolsregularzodiacsubset
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.spaced_colon
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.sun
import com.byagowi.persiancalendar.shared.generated.resources.today
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.ui.astronomy.AstronomyDetails
import com.byagowi.persiancalendar.ui.astronomy.AstronomyLayout
import com.byagowi.persiancalendar.ui.astronomy.AstronomyMode
import com.byagowi.persiancalendar.ui.astronomy.AstronomyModes
import com.byagowi.persiancalendar.ui.astronomy.AstronomyState
import com.byagowi.persiancalendar.ui.astronomy.AstronomyTimeBar
import com.byagowi.persiancalendar.ui.astronomy.MoonDisplay
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import com.byagowi.persiancalendar.ui.astronomy.drawGeocentricLabels
import com.byagowi.persiancalendar.ui.astronomy.drawHeliocentricOrbits
import com.byagowi.persiancalendar.ui.astronomy.drawZodiac
import com.byagowi.persiancalendar.ui.astronomy.drawZodiacBodies
import com.byagowi.persiancalendar.ui.astronomy.geocentricPlanetsList
import com.byagowi.persiancalendar.ui.astronomy.rememberMoonRenderer
import com.byagowi.persiancalendar.ui.astronomy.zodiacDrag
import com.byagowi.persiancalendar.ui.astronomy.zodiacRanges
import com.byagowi.persiancalendar.ui.astronomy.zodiacYearName
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowLeftIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowRightIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.mapIcon
import com.byagowi.persiancalendar.utils.symbol
import com.byagowi.persiancalendar.utils.titleStringRes
import com.byagowi.persiancalendar.utils.upcomingEclipses
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.seasons
import io.github.persiancalendar.calendar.PersianDate
import kotlin.time.Clock
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal fun Long.timeLabel(withSeconds: Boolean = false): String {
    val seconds = mod(dayMillis) / 1000
    fun twoDigits(value: Long) = (value % 60).toString().padStart(2, '0')
    val time = "${seconds / 3600}:${twoDigits(seconds / 60)}" + if (withSeconds) ":${twoDigits(seconds)}" else ""
    return time.num()
}

internal fun Long.labelWithTime(withSeconds: Boolean = false, calendar: Calendar = Calendar.SHAMSI) =
    "${timeLabel(withSeconds)}${spacedComma}${Jdn.fromUtcMillis(this).label(calendar)}"

// Keep the selected day in sync with the date picker, including during a fling.
internal class AstronomyTime(
    private val state: CalendarState,
    private val zone: String = localZone(),
    now: Long = Clock.System.now().toEpochMilliseconds(),
) : MutableLongState {
    private val instant = mutableLongStateOf(now)
    private var lastTick = now

    fun local(millis: Long) = millis + offsetMinutes(zone, millis.toDouble()) * 60_000L

    override var longValue: Long
        get() {
            val millis = instant.longValue
            val wallTime = local(millis)
            val days = state.selected - Jdn.fromUtcMillis(wallTime)
            if (days == 0) return millis
            val target = millis + days * dayMillis
            return target + (wallTime + days * dayMillis - local(target))
        }
        set(value) {
            state.selected = Jdn.fromUtcMillis(local(value))
            instant.longValue = value
        }

    fun tick(now: Long) {
        longValue += now - lastTick
        lastTick = now
    }

    fun reset() {
        lastTick = Clock.System.now().toEpochMilliseconds()
        longValue = lastTick
    }

    override fun component1() = longValue
    override fun component2(): (Long) -> Unit = { longValue = it }
}

@Composable
fun Astronomy(state: CalendarState) {
    val mode = state.astronomyMode
    val time = remember(state) { AstronomyTime(state) }
    LaunchedEffect(time) {
        while (true) {
            delay(10_000L - time.longValue.mod(10_000L))
            time.tick(Clock.System.now().toEpochMilliseconds())
        }
    }
    val millis = time.longValue
    val local = time.local(millis)
    val offset = local - millis
    val day = state.selected
    if (state.mapOpen) {
        WorldMap(state, millis, offset)
        return
    }
    val observer = remember(state.savedLocation) {
        if (state.savedLocation != null) Observer(state.location[0], state.location[1], 0.0) else null
    }
    val sky = remember(millis, observer) { AstronomyState(millis, observer) }
    state.astronomyAction?.let { action ->
        SkyDialog(action, state, millis, offset) { state.astronomyAction = null }
    }
    DisposableEffect(Unit) {
        onDispose { state.astronomyAction = null }
    }
    val size = LocalWindowInfo.current.containerDpSize
    val details: @Composable (Modifier) -> Unit = { modifier ->
        val eclipses = remember(day, observer) {
            upcomingEclipses(Time.fromMillisecondsSince1970(day.utcStart() - offset), observer)
        }
        val persian = day.toPersianDate()
        val isPersian = state.language == "fa"
        val instants = remember(persian.year) {
            val year = Jdn(PersianDate(persian.year, 1, 1)).toCivilDate().year
            val current = seasons(year)
            listOf(current.juneSolstice, current.septemberEquinox, current.decemberSolstice, seasons(year + 1).marchEquinox)
        }
        val chineseYear = remember(day) { day.chineseCycleYear() }
        AstronomyDetails(
            astronomyState = sky,
            mode = mode,
            isTropical = state.tropical,
            eclipses = eclipses,
            equinoxes = instants.map {
                val instant = it.toMillisecondsSince1970()
                instant to (instant + offset).labelWithTime(withSeconds = true)
            formatEclipse = { time.local(it).labelWithTime(calendar = state.mainCalendar) },
            yearName = zodiacYearName(
                persian, chineseYear, numeral, stringResource(Res.string.spaced_colon), spacedComma,
                isPersian = isPersian,
                persianFirst = isPersian || state.language == "azb" || state.language == "glk",
                withEmoji = true,
                withOldEraName = isPersian,
            ) { name, label ->
                when (state.language) {
                    "ja", "zh-CN", "zh-TW" -> "$name（$label）"
                    else -> "$name ($label)"
                }
            },
            },
            southernHemisphere = state.location[0] < 0,
            spacedColon = stringResource(Res.string.spaced_colon),
            spacedComma = spacedComma,
            onSeason = { time.longValue = it },
            modifier = modifier,
        )
    }
    val slider: @Composable () -> Unit = {
        AstronomyTimeBar(
            time = time,
            label = local.labelWithTime(calendar = state.mainCalendar),
            labelModifier = Modifier.fillMaxWidth().combinedClickable(
                onClick = { state.picking = true },
                onClickLabel = stringResource(Res.string.select_date),
                onLongClick = time::reset,
                onLongClickLabel = stringResource(Res.string.today),
            ),
        ) { previous ->
            AstronomyTimeArrow(previous) { state.selected += it }
        }
    }
    Panel(Modifier.fillMaxSize()) {
        AstronomyLayout(
            landscape = size.width > size.height,
            bottomPadding = 0.dp,
            details = details,
            chart = { modifier ->
                Orbit(sky, time, mode, state.tropical, modifier, openMap = { state.openPage("map") }) { state.astronomyMode = it }
            },
            slider = slider,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AstronomyTimeArrow(previous: Boolean, shiftDays: (Int) -> Unit) {
    val direction = if (previous) Res.string.previous_x else Res.string.next_x
    val title = stringResource(direction, stringResource(Res.string.day))
    val step = if (previous) -1 else 1
    val interactions = remember { MutableInteractionSource() }
    val tooltip = rememberTooltipState()
    // Let the button own long presses, including on touchscreens.
    val hovered by interactions.collectIsHoveredAsState()
    LaunchedEffect(hovered) {
        if (hovered) tooltip.show() else tooltip.dismiss()
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(title) } },
        state = tooltip,
        enableUserInput = false,
    ) {
        Icon(
            if (previous) keyboardArrowLeftIcon else keyboardArrowRightIcon,
            contentDescription = title,
            modifier = Modifier.combinedClickable(
                interactionSource = interactions,
                indication = ripple(bounded = false, radius = 20.dp),
                role = Role.Button,
                onClick = { shiftDays(step) },
                onLongClick = { shiftDays(step * 365) },
                onLongClickLabel = stringResource(direction, stringResource(Res.string.year)),
            ).padding(12.dp),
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
    sky: AstronomyState, time: MutableLongState, mode: AstronomyMode, tropical: Boolean, modifier: Modifier,
    openMap: () -> Unit, select: (AstronomyMode) -> Unit,
) {
    val [ranges, fraction] = zodiacRanges(tropical)
    val triangle = remember { Path() }
    val labels = Zodiac.entries.map { it.shortTitle }
    val measure = rememberTextMeasurer(cacheSize = 32)
    val style = MaterialTheme.typography.bodyMedium.copy(color = LocalContentColor.current)
    val symbolFont = FontFamily(Font(Res.font.notosanssymbolsregularzodiacsubset))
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
            else Canvas(
                Modifier.aspectRatio(1f).then(if (mode == AstronomyMode.EARTH) Modifier.zodiacDrag(time) else Modifier),
            ) {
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
                    drawZodiacBodies(sky, triangle, moon) { y, radius -> body(sun, y, radius) }
                    drawGeocentricLabels(sky) { i ->
                        label(names[i], r + r * listOf(.37f, .45f, .66f, .74f, .82f)[i], 1f / 15, Color.Gray)
                    }
                } else {
                    drawHeliocentricOrbits(sky) { i, orbitRadius ->
                        label(names[i], r - orbitRadius, 1f / 11, style.color)
                    }
                }
            }
        }
    }
}
