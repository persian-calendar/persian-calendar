package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.DeviceEventInterval
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.print
import com.byagowi.persiancalendar.shared.generated.resources.schedule
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.ui.LocalAppearance
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.calendar.reports.monthHtmlReport
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.DatePickerDialog
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.ThreeDotsDropdownMenu
import com.byagowi.persiancalendar.ui.touchExplorationEnabled
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.calendar
import com.byagowi.persiancalendar.utils.deviceCalendarQuerySettings
import com.byagowi.persiancalendar.utils.formatDate
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.monthName
import com.byagowi.persiancalendar.utils.queryCalendarProvider
import com.byagowi.persiancalendar.utils.readDeviceEvents
import com.byagowi.persiancalendar.utils.viewEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.days

@Composable
fun SharedTransitionScope.ScheduleScreen(
    eventsRepository: EventsRepository,
    deviceCalendarEventsCache: DeviceCalendarEventsCache,
    commandBringDay: (Jdn) -> Unit,
    initiallySelectedDay: Jdn,
    navigateUp: () -> Unit,
    navigateToHolidaysSettings: (String?) -> Unit,
    today: Jdn,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    val calendarSettings = LocalCalendars.current
    val mainCalendar = calendarSettings.mainCalendar
    val currentMainCalendar = rememberUpdatedState(mainCalendar)
    val mainCalendarNumeral = calendarSettings.mainCalendarNumeral
    val customFontName = LocalAppearance.current.customFontName
    val isTalkBackEnabled = touchExplorationEnabled()
    val coroutineScope = rememberCoroutineScope()
    var printJob by remember { mutableStateOf<Job?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) printJob?.cancel()
            }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            printJob?.cancel()
        }
    }
    val language = language
    val swipes by rememberSwipePreferences()
    val isLandscape = isLandscape()
    val swipeDownModifier =
        Modifier.detectSwipe {
            { isUp ->
                if (!isLandscape && !isUp)
                    when (swipes.up) {
                        SwipeUpAction.Schedule -> {
                            navigateUp()
                        }
                        else -> {}
                    }
            }
        }

    val viewEvent = viewEvent(deviceCalendarEventsCache::refresh)
    ScheduleScreenContent(
        initiallySelectedDay = initiallySelectedDay,
        today = today,
        calendar = mainCalendar,
        numeral = numeral,
        monthName = { it.monthName(calendarText) },
        newYearTitle = { language.my.format(it.monthName(calendarText), numeral.format(it.year)) },
        dayDescription = { if (isTalkBackEnabled) calendarText.formatDate(it on mainCalendar, forceNonNumerical = true) else null },
        select = {
            commandBringDay(it)
            navigateUp()
        },
        eventsFor = { day ->
            val deviceEvents = deviceCalendarEventsCache.getDeviceEventsOfDay(day)
            val events = eventsRepository.getEvents(day, deviceEvents.data)
            events.takeUnless { it.isEmpty() && deviceEvents.status == CalendarProviderStatus.Loading }
        },
        eventCards = { _, events, padding -> DayEvents(events, navigateToHolidaysSettings, viewEvent, padding) },
        navigationIcon = { NavigationNavigateUpIcon(navigateUp) },
        menu = { ThreeDotsDropdownMenu(content = it) },
        datePicker = { day, close, select ->
            DatePickerDialog(initialJdn = day, onDismissRequest = close, today = today) { select(it) }
        },
        surface = { padding, content -> ScreenSurface(padding, content = content) },
        modifier = modifier,
        topBarModifier = swipeDownModifier,
        circleTextStyle =
            if (!mainCalendarNumeral.isArabicIndicVariants || customFontName != null) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.titleLarge
            },
        preload = { start, count -> deviceCalendarEventsCache.preloadDeviceEvents(start, count) },
        printItem = { firstVisibleItemJdn, closeMenu ->
            val context = LocalContext.current
            val shareFacilitator =
                ShareFacilitator.create(
                    stringResource(Res.string.schedule),
                )

            fun showPrintReport(isWholeYear: Boolean = false) {
                closeMenu()
                val visibleDate = firstVisibleItemJdn on mainCalendar
                val date =
                    mainCalendar.createDate(visibleDate.year, visibleDate.month, 1)
                val settings = context.deviceCalendarQuerySettings()
                val dates =
                    if (isWholeYear)
                        (1..date.calendar.getYearMonths(date.year)).map {
                            date.calendar.createDate(date.year, it, 1)
                        }
                    else
                        listOf(date)
                printJob?.cancel()
                printJob =
                    coroutineScope.launch {
                        runCatching {
                            val deviceEvents =
                                queryCalendarProvider { signal ->
                                    dates.associate { month ->
                                        val jdn = Jdn(month)
                                        jdn to
                                            DeviceCalendarEventsStore(
                                                readDeviceEvents(
                                                    context.applicationContext,
                                                    DeviceEventInterval.startOfDay(
                                                        jdn.toCivilDate(),
                                                        settings.timeZone,
                                                    ),
                                                    32.days,
                                                    750,
                                                    settings = settings,
                                                    cancellationSignal = signal,
                                                ),
                                            )
                                    }
                                }
                            if (settings != context.deviceCalendarQuerySettings() || date.calendar != currentMainCalendar.value) {
                                return@launch
                            }
                            // HTML formatting, preference reads, and launching stay on Main.
                            shareFacilitator.openHtmlInBrowser(
                                monthHtmlReport(context, date, isWholeYear, deviceEvents),
                            )
                        }.onFailure { error ->
                            if (error !is CancellationException) logException(error)
                        }
                    }
            }
            AppDropdownMenuItem(
                text = { Text(stringResource(Res.string.print)) },
                trailingIcon = {
                    Box(
                        Modifier
                            .minimumInteractiveComponentSize()
                            .size(24.dp)
                            .combinedClickable(
                                indication = ripple(bounded = false),
                                interactionSource = null,
                                onClick = { showPrintReport() },
                                onClickLabel = stringResource(Res.string.print),
                                onLongClick = { showPrintReport(true) },
                                onLongClickLabel =
                                    language.inParentheses.format(
                                        stringResource(Res.string.print),
                                        stringResource(Res.string.year),
                                    ),
                            ),
                    ) { /*Icon(Icons.Default.Print, contentDescription = "Print")*/ }
                },
            ) { showPrintReport() }
        },
    )
}
