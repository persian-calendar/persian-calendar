package com.byagowi.persiancalendar.ui.calendar

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.util.lruCache
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.get
import com.byagowi.persiancalendar.entities.shortTitle
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.ui.LocalAppearance
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.LocalWeekPreferences
import com.byagowi.persiancalendar.ui.calendar.calendarpager.daysTable
import com.byagowi.persiancalendar.ui.calendar.calendarpager.pagerArrowSizeAndPadding
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.touchExplorationEnabled
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.AddEventData
import com.byagowi.persiancalendar.utils.addEvent
import com.byagowi.persiancalendar.utils.calculatePrayTimes
import com.byagowi.persiancalendar.utils.dayTitleSummary
import com.byagowi.persiancalendar.utils.getEnabledAlarms
import com.byagowi.persiancalendar.utils.monthName
import com.byagowi.persiancalendar.utils.toCivilDate
import com.byagowi.persiancalendar.utils.viewEvent
import kotlinx.coroutines.launch
import java.util.GregorianCalendar

@Composable
fun SharedTransitionScope.WeekScreen(
    eventsRepository: EventsRepository,
    deviceCalendarEventsCache: DeviceCalendarEventsCache,
    commandBringDay: (Jdn) -> Unit,
    initiallySelectedDay: Jdn,
    navigateUp: () -> Unit,
    navigateToHolidaysSettings: (String?) -> Unit,
    today: Jdn,
    now: Long,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    val [language, numeral] = calendarText
    val calendarSettings = LocalCalendars.current
    val mainCalendar = calendarSettings.mainCalendar
    val secondaryCalendar = calendarSettings.secondaryCalendar
    val weekPreferences = LocalWeekPreferences.current
    val isGradient = LocalAppearance.current.isGradient
    val snackbarHostState = remember { SnackbarHostState() }
    val addEvent = addEvent(deviceCalendarEventsCache::refresh, snackbarHostState)
    val viewEvent = viewEvent(deviceCalendarEventsCache::refresh)
    val windowHeightPx =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            LocalActivity.current
                ?.windowManager
                ?.currentWindowMetrics
                ?.bounds
                ?.height()
        } else {
            null
        }

    val swipes by rememberSwipePreferences()
    val landscape = isLandscape()
    WeekScreenContent(
        initiallySelectedDay, today, weekPreferences.start, commandBringDay, navigateUp,
        snackbarHostState, isGradient, !landscape && swipes.up == SwipeUpAction.WeekView,
        windowHeightPx,
        heading = { selectedDay, hasWeeksPager ->
            val date = selectedDay on mainCalendar
            val title: String
            val subtitle: String
            if (secondaryCalendar == null) {
                title =
                    if (hasWeeksPager)
                        date.monthName(calendarText)
                    else
                        language.dm.format(
                            numeral.format(date.dayOfMonth), date.monthName(calendarText),
                        )
                subtitle = numeral.format(date.year)
            } else {
                title =
                    if (hasWeeksPager)
                        language.my.format(
                            date.monthName(calendarText),
                            numeral.format(date.year),
                        )
                    else
                        language.dmy.format(
                            numeral.format(date.dayOfMonth),
                            date.monthName(calendarText),
                            numeral.format(date.year),
                        )
                val secondaryDate = selectedDay on secondaryCalendar
                subtitle =
                    if (hasWeeksPager)
                        language.my.format(
                            secondaryDate.monthName(calendarText),
                            numeral.format(secondaryDate.year),
                        )
                    else
                        language.dmy.format(
                            numeral.format(secondaryDate.dayOfMonth),
                            secondaryDate.monthName(calendarText),
                            numeral.format(secondaryDate.year),
                        )
            }

            CalendarHeading(title, subtitle)
        },
        navigation = { editing, back ->
            if (editing) {
                @Suppress("UseBackHandlerInsteadOfPredictiveBackHandler") BackHandler(onBack = back)
            }
            NavigationNavigateUpIcon { back() }
        },
        surface = { disableSharedContent, content ->
            ScreenSurface(mayNeedDragHandleToDivide = !landscape, disableSharedContent = disableSharedContent) {
                content()
            }
        },
        weekHeader = { size, first, selected, highlighted, select, arrows, headerModifier ->
            val table =
                daysTable(
                    eventsRepository = eventsRepository,
                    modifier = headerModifier,
                    suggestedPagerSize = size,
                    addEvent = addEvent,
                    today = today,
                    setSelectedDay = select,
                    secondaryCalendar = secondaryCalendar,
                    arrowAction = arrows,
                    isWeekMode = true,
                )
            val start = mainCalendar.getMonthStartFromMonthsDistance(selected, 0)
            val week = first.getWeekOfYear(Jdn(mainCalendar, start.year, 1, 1), weekPreferences.start)
            table(start, Jdn(start), deviceCalendarEventsCache.getDeviceEventsOfDays(first, 7).data, week, highlighted, selected)
        },
        modifier = modifier,
    ) { page, pageModifier ->
        val deviceEvents =
            if (page.days == 1)
                deviceCalendarEventsCache.getDeviceEventsOfDay(page.start).data
            else
                deviceCalendarEventsCache.getDeviceEventsOfDays(page.start, 7).data
        DaysView(
            eventsRepository,
            page.setAddAction, page.start, page.selected, page.select, page.bottomPadding, addEvent,
            viewEvent, now, page.days, page.editing, page.setEditing, snackbarHostState, page.hasWeekPager,
            deviceEvents, navigateToHolidaysSettings, page.width, page.scroll, page.scale, page.initialScroll,
            page.cellHeight, numeral, scrollableModifier = Modifier, modifier = pageModifier,
        )
    }
}

private fun hoursFractionOfDay(date: GregorianCalendar): Float =
    date[GregorianCalendar.HOUR_OF_DAY] + date[GregorianCalendar.MINUTE] / 60f

@Suppress("ComposeModifierWithoutDefault")
@Composable
fun DaysView(
    eventsRepository: EventsRepository,
    onAddActionChange: (() -> Unit) -> Unit,
    startingDay: Jdn,
    selectedDay: Jdn,
    onSelectedDayChange: (Jdn) -> Unit,
    bottomPadding: Dp,
    addEvent: (AddEventData) -> Unit,
    viewEvent: (CalendarEvent.DeviceCalendarEvent) -> Unit,
    now: Long,
    days: Int,
    isAddEventBoxEnabled: Boolean,
    onAddEventBoxEnabledChange: (Boolean) -> Unit,
    snackbarHostState: SnackbarHostState,
    hasWeekPager: Boolean,
    deviceEvents: DeviceCalendarEventsStore,
    navigateToHolidaysSettings: (String?) -> Unit,
    screenWidth: Dp,
    scrollState: ScrollState,
    scale: MutableFloatState,
    initialScroll: Int,
    cellHeight: Dp,
    numeral: Numeral,
    @Suppress("ModifierParameter") scrollableModifier: Modifier,
    modifier: Modifier = Modifier,
    content: (@Composable ColumnScope.(appointments: List<CalendarEvent<*>>, headerScrollState: ScrollState, onHasContentChange: (Boolean) -> Unit) -> Unit)? = null,
) {
    val calendarText = LocalCalendarText.current
    val mainCalendar = LocalCalendars.current.mainCalendar
    val weekPreferences = LocalWeekPreferences.current
    val isTalkBackEnabled = touchExplorationEnabled()
    val density = LocalDensity.current
    val events =
        (0..<days).map { index ->
            readEventsWithEquinox(eventsRepository, startingDay + index, deviceEvents)
        }
    val timed =
        events.mapIndexed { index, dayEvents ->
            dayEvents.filterIsInstance<CalendarEvent.DeviceCalendarEvent>().mapNotNull { event ->
                event.interval.clipToDay((startingDay + index).toCivilDate())?.let { event to it }
            }
        }
    // Device event equality omits time/all-day changes; don't retain a filtered old list.
    val eventsWithoutTime =
        events.map { dayEvents ->
            dayEvents.filter { it !is CalendarEvent.DeviceCalendarEvent || it.isAllDay }
        }
    val context = LocalContext.current
    val settings = context.appSettings
    val clockCache =
        remember {
            lruCache(
                1024,
                create = { minutes: Int ->
                    Clock(minutes / 60.0).toBasicFormatString(numeral)
                },
            )
        }

    val time = GregorianCalendar().also { it.timeInMillis = now }
    val markers =
        buildList<HourMarker> {
            val location = settings.location.coordinates ?: return@buildList
            val enabledTimes = getEnabledAlarms(context)
            if (enabledTimes.isEmpty()) return@buildList
            repeat(days) { index ->
                val times = location.calculatePrayTimes(
                    settings.prayerSettings, (startingDay + index).toGregorianCalendar(),
                )
                enabledTimes.forEach { alarm ->
                    val hour = times[alarm].value.takeUnless { it.isNaN() } ?: 0.0
                    add(HourMarker(index, hour.toFloat(), alarm.tint, alarm.imageVector))
                }
            }
        }
    HourGrid(
        startingDay, selectedDay, onSelectedDayChange, bottomPadding, days, screenWidth,
        scrollState, scale, cellHeight, numeral, Jdn(time.toCivilDate()), hoursFractionOfDay(time),
        formatMinutes = { clockCache[it].orEmpty() },
        describeCell = { day, row ->
            if (!isTalkBackEnabled)
                null
            else
                listOf(
                    day.weekDay.title(calendarText), clockCache[row * 60], clockCache[(row + 1) * 60],
                ).joinToString(" ")
        },
        timedEvents = timed,
        eventTitle = { it.title },
        eventColor = { eventColor(it) },
        viewEvent = viewEvent,
        addEvent = { day, start, end ->
            val time = day.toGregorianCalendar()
            time[GregorianCalendar.HOUR_OF_DAY] = start / 60
            time[GregorianCalendar.MINUTE] = start % 60
            time[GregorianCalendar.SECOND] = 0
            time[GregorianCalendar.MILLISECOND] = 0
            val beginTime = time.time
            time[GregorianCalendar.HOUR_OF_DAY] = end / 60
            time[GregorianCalendar.MINUTE] = end % 60
            val endTime = time.time
            addEvent(
                AddEventData(
                    beginTime = beginTime,
                    endTime = endTime,
                    allDay = false,
                    description =
                        calendarText.dayTitleSummary(
                            day,
                            day on mainCalendar,
                        ),
                ),
            )
        },
        modifier = modifier,
        scrollableModifier = scrollableModifier,
        markers = markers,
        isTalkBackEnabled = isTalkBackEnabled,
        isAddEventBoxEnabled = isAddEventBoxEnabled,
        onAddEventBoxEnabledChange = onAddEventBoxEnabledChange,
        onAddActionChange = onAddActionChange,
    ) { cellWidth ->
        CalendarHourHeader(
            events, eventsWithoutTime, scrollState, initialScroll, cellWidth, bottomPadding, hasWeekPager,
            isTalkBackEnabled, personal = { it.source == null },
            dismissSelection = if (isAddEventBoxEnabled) ({ onAddEventBoxEnabledChange(false) }) else null,
            dayEventsList = { shown, padding -> DayEvents(shown, navigateToHolidaysSettings, viewEvent, padding) },
            weekEvents = { cellWidth, allDay ->
                EventsRow(
                    events = allDay,
                    horizontalPadding = pagerArrowSizeAndPadding.dp,
                    defaultWidthReduction = 2.dp,
                    viewEvent = viewEvent,
                    itemsTextStyle =
                        MaterialTheme.typography.bodySmall.copy(
                            textDirection = TextDirection.Content,
                        ),
                    itemHeight = with(density) { 24.sp.toDp() },
                    defaultItems = 3,
                    shape = MaterialTheme.shapes.small,
                    snackbarHostState = snackbarHostState,
                ) { dayIndex, content ->
                    Column {
                        if (!hasWeekPager) {
                            val weekDay = weekPreferences.start + dayIndex
                            val weekDayTitle = weekDay.title(calendarText)
                            Text(
                                text = if (isLandscape()) weekDayTitle else weekDay.shortTitle(calendarText),
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodySmall,
                                modifier =
                                    Modifier
                                        .width(cellWidth)
                                        .semantics { this.contentDescription = weekDayTitle },
                            )
                        }
                        content()
                    }
                }
            },
            content = content,
        )
    }
}

@Composable
fun EventsRow(
    events: List<List<CalendarEvent<*>>>,
    defaultWidthReduction: Dp,
    viewEvent: (CalendarEvent.DeviceCalendarEvent) -> Unit,
    snackbarHostState: SnackbarHostState,
    horizontalPadding: Dp,
    itemsTextStyle: TextStyle,
    defaultItems: Int,
    itemHeight: Dp,
    shape: Shape,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
    content: @Composable ColumnScope.(i: Int, content: @Composable () -> Unit) -> Unit = { _, content -> content() },
) {
    val numeral = LocalCalendarText.current.numeral
    val scope = rememberCoroutineScope()
    CalendarEventsRow(
        events = events,
        numeral = numeral,
        eventTitle = { it.title },
        eventColor = { eventColor(it) },
        onEventClick = { _, event ->
            if (event is CalendarEvent.DeviceCalendarEvent)
                viewEvent(event)
            else
                scope.launch { snackbarHostState.showSnackbar(event.title) }
        },
        defaultWidthReduction = defaultWidthReduction,
        horizontalPadding = horizontalPadding,
        itemsTextStyle = itemsTextStyle,
        defaultItems = defaultItems,
        itemHeight = itemHeight,
        shape = shape,
        modifier = modifier,
        header = { header() },
        content = content,
    )
}
