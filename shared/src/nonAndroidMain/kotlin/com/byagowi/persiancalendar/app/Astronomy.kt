package com.byagowi.persiancalendar.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontFamily
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Jdn.Companion.dayMillis
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.notosanssymbolsregularzodiacsubset
import com.byagowi.persiancalendar.shared.generated.resources.spaced_colon
import com.byagowi.persiancalendar.ui.astronomy.AstronomyDetails
import com.byagowi.persiancalendar.ui.astronomy.AstronomyPage
import com.byagowi.persiancalendar.ui.astronomy.AstronomyState
import com.byagowi.persiancalendar.ui.astronomy.OrbitChart
import com.byagowi.persiancalendar.ui.astronomy.SkyAction
import com.byagowi.persiancalendar.ui.astronomy.animateToTime
import com.byagowi.persiancalendar.ui.astronomy.seasonInstants
import com.byagowi.persiancalendar.ui.astronomy.zodiacYearName
import com.byagowi.persiancalendar.utils.toObserver
import com.byagowi.persiancalendar.utils.upcomingEclipses
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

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
        get() = onDay(state.selected)
        set(value) {
            state.selected = Jdn.fromUtcMillis(local(value))
            instant.longValue = value
        }

    fun onDay(day: Jdn): Long {
        val millis = instant.longValue
        val wallTime = local(millis)
        val days = day - Jdn.fromUtcMillis(wallTime)
        if (days == 0) return millis
        val target = millis + days * dayMillis
        return target + (wallTime + days * dayMillis - local(target))
    }

    fun tick(now: Long) {
        longValue += now - lastTick
        lastTick = now
    }

    fun resetTarget(): Long {
        lastTick = Clock.System.now().toEpochMilliseconds()
        return lastTick
    }

    override fun component1() = longValue

    override fun component2(): (Long) -> Unit = { longValue = it }
}

internal fun CalendarState.astronomyObserver() =
    savedCity?.coordinates?.toObserver() ?: savedLocation?.let { Observer(it[0], it[1], 0.0) }

@Composable
internal fun Astronomy(state: CalendarState, time: AstronomyTime, mapOpen: Boolean, navigationIcon: @Composable () -> Unit) {
    val mode = state.astronomyMode
    val scope = rememberCoroutineScope()
    var movement by remember { mutableStateOf<Job?>(null) }

    fun moveTo(target: Long) {
        movement?.cancel()
        movement = scope.launch { animateToTime(time, target) }
    }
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
    if (mapOpen) {
        WorldMap(state, millis, offset)
        return
    }
    val observer = remember(state.savedLocation) { state.astronomyObserver() }
    val sky = remember(millis, observer) { AstronomyState(millis, observer) }
    state.astronomyAction?.let { action ->
        SkyDialog(action, state, millis, offset) { state.astronomyAction = null }
    }
    DisposableEffect(Unit) {
        onDispose { state.astronomyAction = null }
    }
    val size = LocalWindowInfo.current.containerDpSize
    val details: @Composable (Modifier) -> Unit = { modifier ->
        val eclipses =
            remember(day, observer) {
                upcomingEclipses(Time.fromMillisecondsSince1970(millis), observer)
            }
        val persian = day.toPersianDate()
        val isPersian = state.language == "fa"
        val chineseYear = remember(day) { day.chineseCycleYear() }
        val instants = remember(persian.year) { seasonInstants(persian.year) }
        AstronomyDetails(
            astronomyState = sky,
            mode = mode,
            isTropical = state.tropical,
            eclipses = eclipses,
            formatEclipse = { time.local(it).labelWithTime(calendar = state.mainCalendar) },
            yearName =
                zodiacYearName(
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
            equinoxes =
                instants.map { instant ->
                    instant to time.local(instant).labelWithTime(withSeconds = true, calendar = state.mainCalendar)
                },
            southernHemisphere = state.location[0] < 0,
            spacedColon = stringResource(Res.string.spaced_colon),
            spacedComma = spacedComma,
            onSeason = ::moveTo,
            modifier = modifier,
        )
    }
    AstronomyPage(
        time, day, state.current, sky, mode, { state.astronomyMode = it }, state.tropical, { state.tropical = it },
        state.savedLocation != null, spacedComma, numeral, size.width > size.height, navigationIcon,
        action = { action ->
            when (action) {
                SkyAction.DatePicker -> state.picking = true
                SkyAction.Map -> state.openPage("map")
                else -> state.astronomyAction = action
            }
        },
        resetTime = time::resetTarget,
        shiftDays = { time.onDay(state.selected + it) },
        label = local.labelWithTime(calendar = state.mainCalendar),
        surface = { modifier, content -> Panel(modifier.fillMaxSize()) { content() } },
        details = details,
    ) { shown, modifier, isScaled ->
        OrbitChart(
            sky, time, shown, state.tropical, isScaled,
            FontFamily(Font(Res.font.notosanssymbolsregularzodiacsubset)), modifier,
        )
    }
}
