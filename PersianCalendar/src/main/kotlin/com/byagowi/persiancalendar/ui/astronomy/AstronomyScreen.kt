package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.util.lruCache
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.today
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.common.DatePickerDialog
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.NavigationOpenNavigationRailIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.theme.isDynamicGrayscale
import com.byagowi.persiancalendar.ui.utils.ChangesHapticFeedback
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import com.byagowi.persiancalendar.utils.formatDateAndTime
import com.byagowi.persiancalendar.utils.generateYearName
import com.byagowi.persiancalendar.utils.isSouthernHemisphere
import com.byagowi.persiancalendar.utils.millisOn
import com.byagowi.persiancalendar.utils.shiftCalendarDays
import com.byagowi.persiancalendar.utils.toCivilDate
import com.byagowi.persiancalendar.utils.toGregorianCalendar
import com.byagowi.persiancalendar.utils.toObserver
import com.byagowi.persiancalendar.utils.upcomingEclipses
import io.github.cosinekitty.astronomy.Time
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Composable
fun SharedTransitionScope.AstronomyScreen(
    openNavigationRail: () -> Unit,
    navigateToMap: (time: Long) -> Unit,
    initialTime: Long,
    today: Jdn,
    noBackStackAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    val zone = LocalContext.current.calendarTimeZone
    val mainCalendar = LocalCalendars.current.mainCalendar
    val coordinates = LocalContext.current.appSettings.location.coordinates
    val timeInMillis = rememberSaveable { mutableLongStateOf(initialTime) }
    LaunchedEffect(Unit) {
        val interval = 10.seconds.inWholeMilliseconds
        while (true) {
            delay(interval.milliseconds)
            timeInMillis.longValue += interval
        }
    }

    var mode by rememberSaveable { mutableStateOf(AstronomyMode.entries[0]) }
    var isTropical by rememberSaveable { mutableStateOf(false) }
    var isDatePickerDialogShown by rememberSaveable { mutableStateOf(false) }
    val jdn by remember(zone) {
        derivedStateOf {
            val date = Date(timeInMillis.longValue)
            Jdn(date.toGregorianCalendar(zone).toCivilDate())
        }
    }
    val astronomyState =
        AstronomyState(
            timeInMillis.longValue,
            remember(coordinates) { coordinates?.toObserver() },
        )
    val coroutineScope = rememberCoroutineScope()

    ChangesHapticFeedback(sampleMillis = 250) { timeInMillis.longValue / Jdn.dayMillis }
    var dialog by rememberSaveable { mutableStateOf<SkyAction?>(null) }
    val dismiss = { dialog = null }
    when (dialog) {
        SkyAction.Horoscope -> {
            HoroscopeDialog(timeInMillis = timeInMillis.longValue) { dismiss() }
        }
        SkyAction.YearHoroscope -> {
            YearHoroscopeDialog(initialPersianYear = jdn.toPersianDate().year) { dismiss() }
        }
        SkyAction.PlanetaryHours -> {
            coordinates?.let {
                PlanetaryHoursDialog(coordinates = it, now = timeInMillis.longValue) { dismiss() }
            }
        }
        SkyAction.MoonInScorpio -> {
            MoonInScorpioDialog(Date(timeInMillis.longValue).toGregorianCalendar(zone)) { dismiss() }
        }
        else -> {}
    }

    AstronomyPage(
        timeInMillis, jdn, today, astronomyState, mode, { mode = it }, isTropical, { isTropical = it },
        coordinates != null, spacedComma, numeral, isLandscape(),
        navigationIcon = {
            if (noBackStackAction != null)
                NavigationNavigateUpIcon(noBackStackAction)
            else
                NavigationOpenNavigationRailIcon(openNavigationRail)
        },
        action = {
            when (it) {
                SkyAction.Map -> navigateToMap(timeInMillis.longValue)
                SkyAction.DatePicker -> isDatePickerDialogShown = true
                else -> dialog = it
            }
        },
        resetTime = System::currentTimeMillis,
        shiftDays = { timeInMillis.longValue.shiftCalendarDays(it, zone) },
        label = Date(timeInMillis.longValue).toGregorianCalendar(zone).formatDateAndTime(calendarText, mainCalendar),
        surface = { surfaceModifier, content -> ScreenSurface(surfaceModifier) { content() } },
        details = { Header(astronomyState, jdn, mode, isTropical, timeInMillis, it) },
        modifier = modifier,
    ) { shown, canvasModifier, isScaled ->
        AndroidOrbit(astronomyState, timeInMillis, shown, isTropical, isScaled, canvasModifier)
    }

    if (isDatePickerDialogShown)
        DatePickerDialog(
            today = today,
            initialJdn = jdn,
            onDismissRequest = { isDatePickerDialogShown = false },
        ) { jdn ->
            coroutineScope.launch {
                animateToTime(
                    timeInMillis,
                    targetValue = Date(timeInMillis.longValue).toGregorianCalendar(zone).millisOn(jdn),
                )
            }
        }
}

@Composable
private fun Header(
    astronomyState: AstronomyState,
    jdn: Jdn,
    mode: AstronomyMode,
    isTropical: Boolean,
    timeInMillis: MutableLongState,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    val zone = LocalContext.current.calendarTimeZone
    val mainCalendar = LocalCalendars.current.mainCalendar
    val coordinates = LocalContext.current.appSettings.location.coordinates
    val resources = LocalResources.current
    val headerCache =
        remember(resources, language, coordinates) {
            val observer = coordinates?.toObserver()
            lruCache(
                1024,
                create = { jdn: Jdn ->
                    val time = Time.fromMillisecondsSince1970(jdn.toGregorianCalendar().timeInMillis)
                    upcomingEclipses(time, observer)
                },
            )
        }

    val coroutineScope = rememberCoroutineScope()
    val persianYear = jdn.toPersianDate().year
    val equinoxes =
        remember(persianYear, calendarText, mainCalendar, zone) {
            seasonInstants(persianYear).map { time ->
                time to Date(time).toGregorianCalendar(zone).formatDateAndTime(calendarText, mainCalendar, withSeconds = true)
            }
        }
    AstronomyDetails(
        astronomyState = astronomyState,
        mode = mode,
        isTropical = isTropical,
        eclipses = headerCache[jdn] ?: null.debugAssertNotNull ?: emptyList(),
        formatEclipse = { Date(it).toGregorianCalendar(zone).formatDateAndTime(calendarText, mainCalendar) },
        yearName =
            generateYearName(
                jdn = jdn,
                withOldEraName = language.isPersianOrDari,
                withEmoji = true,
                timeInMillis = timeInMillis.longValue,
            ),
        equinoxes = equinoxes,
        southernHemisphere = coordinates?.isSouthernHemisphere == true,
        spacedColon = spacedColon,
        spacedComma = spacedComma,
        onSeason = { coroutineScope.launch { animateToTime(timeInMillis, it) } },
        modifier = modifier,
        grayscale = isDynamicGrayscale(),
    )
}
