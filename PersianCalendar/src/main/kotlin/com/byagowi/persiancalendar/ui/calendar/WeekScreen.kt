package com.byagowi.persiancalendar.ui.calendar

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.get
import com.byagowi.persiancalendar.entities.shortTitle
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.global.isGradient
import com.byagowi.persiancalendar.global.isTalkBackEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.preferredSwipeUpAction
import com.byagowi.persiancalendar.global.secondaryCalendar
import com.byagowi.persiancalendar.global.weekStart
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.ui.calendar.calendarpager.daysTable
import com.byagowi.persiancalendar.ui.calendar.calendarpager.pagerArrowSizeAndPadding
import com.byagowi.persiancalendar.ui.common.ExpandArrow
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.AddEventData
import com.byagowi.persiancalendar.utils.addEvent
import com.byagowi.persiancalendar.utils.calculatePrayTimes
import com.byagowi.persiancalendar.utils.dayTitleSummary
import com.byagowi.persiancalendar.utils.getEnabledAlarms
import com.byagowi.persiancalendar.utils.monthName
import com.byagowi.persiancalendar.utils.toCivilDate
import com.byagowi.persiancalendar.utils.viewEvent
import java.util.GregorianCalendar
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun SharedTransitionScope.WeekScreen(
    deviceCalendarEventsCache: DeviceCalendarEventsCache,
    commandBringDay: (Jdn) -> Unit,
    initiallySelectedDay: Jdn,
    navigateUp: () -> Unit,
    navigateToHolidaysSettings: (String?) -> Unit,
    today: Jdn,
    now: Long,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val addEvent = addEvent(deviceCalendarEventsCache::refresh, snackbarHostState)
    val viewEvent = viewEvent(deviceCalendarEventsCache::refresh)
    val windowHeightPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        LocalActivity.current?.windowManager?.currentWindowMetrics?.bounds?.height()
    } else null

    val landscape = isLandscape()
    WeekScreenContent(
        initiallySelectedDay, today, weekStart, commandBringDay, navigateUp,
        snackbarHostState, isGradient, !landscape && preferredSwipeUpAction == SwipeUpAction.WeekView,
        windowHeightPx,
        heading = { selectedDay, hasWeeksPager ->
            val date = selectedDay on mainCalendar
            val secondaryCalendar = secondaryCalendar
            val title: String
            val subtitle: String
            if (secondaryCalendar == null) {
                title = if (hasWeeksPager) date.monthName else language.dm.format(
                    numeral.format(date.dayOfMonth), date.monthName,
                )
                subtitle = numeral.format(date.year)
            } else {
                title = if (hasWeeksPager) language.my.format(
                    date.monthName,
                    numeral.format(date.year),
                ) else language.dmy.format(
                    numeral.format(date.dayOfMonth),
                    date.monthName,
                    numeral.format(date.year),
                )
                val secondaryDate = selectedDay on secondaryCalendar
                subtitle = if (hasWeeksPager) language.my.format(
                    secondaryDate.monthName,
                    numeral.format(secondaryDate.year),
                ) else language.dmy.format(
                    numeral.format(secondaryDate.dayOfMonth),
                    secondaryDate.monthName,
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
            val table = daysTable(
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
            val week = first.getWeekOfYear(Jdn(mainCalendar, start.year, 1, 1), weekStart)
            table(start, Jdn(start), deviceCalendarEventsCache.getDeviceEventsOfDays(first, 7).data, week, highlighted, selected)
        },
        modifier = modifier,
    ) { page, pageModifier ->
        val deviceEvents = if (page.days == 1) deviceCalendarEventsCache.getDeviceEventsOfDay(page.start).data
        else deviceCalendarEventsCache.getDeviceEventsOfDays(page.start, 7).data
        DaysView(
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
    val density = LocalDensity.current
    val events = (0..<days).map { index ->
        readEventsWithEquinox(startingDay + index, deviceEvents)
    }
    val timed = events.mapIndexed { index, dayEvents ->
        dayEvents.filterIsInstance<CalendarEvent.DeviceCalendarEvent>().mapNotNull { event ->
            event.interval.clipToDay((startingDay + index).toCivilDate())?.let { event to it }
        }
    }
    // Device event equality omits time/all-day changes; don't retain a filtered old list.
    val eventsWithoutTime = events.map { dayEvents ->
        dayEvents.filter { it !is CalendarEvent.DeviceCalendarEvent || it.isAllDay }
    }
    val maxDayAllDayEvents = eventsWithoutTime.maxOf { it.size }
    var hasContent by remember { mutableStateOf(true) }
    val needsHeader =
        maxDayAllDayEvents != 0 || (days != 1 && !hasWeekPager) || (content != null && hasContent)
    val hasHeader by remember(needsHeader, scrollState, initialScroll) {
        derivedStateOf { needsHeader && scrollState.value <= initialScroll }
    }
    val context = LocalContext.current
    val clockCache = remember {
        lruCache(
            1024,
            create = { minutes: Int ->
                Clock(minutes / 60.0).toBasicFormatString()
            },
        )
    }

    val time = GregorianCalendar().also { it.timeInMillis = now }
    val markers = buildList<HourMarker> {
        val location = coordinates ?: return@buildList
        val enabledTimes = getEnabledAlarms(context)
        if (enabledTimes.isEmpty()) return@buildList
        repeat(days) { index ->
            val times = location.calculatePrayTimes((startingDay + index).toGregorianCalendar())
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
            if (!isTalkBackEnabled) null else listOf(
                day.weekDay.title, clockCache[row * 60], clockCache[(row + 1) * 60],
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
                    description = dayTitleSummary(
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
        // Header
        AnimatedVisibility(
            visible = hasHeader,
            modifier = Modifier.windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
            ),
        ) {
            if (days == 1) {
                var isExpanded by rememberSaveable { mutableStateOf(false) }
                val clickToExpandModifier = Modifier.clickable(
                    onClickLabel = stringResource(Res.string.more),
                    interactionSource = null,
                    indication = null,
                ) { isExpanded = !isExpanded }
                val headerScrollState = rememberScrollState()
                val headerHasFilled = headerScrollState.maxValue != 0
                val dayEvents = (when {
                    headerHasFilled || isExpanded || isTalkBackEnabled -> events
                    else -> eventsWithoutTime
                })[0].filter { content == null || it.source == null }
                Box(if (dayEvents.size > 3) clickToExpandModifier else Modifier) {
                    Box {
                        Column(
                            Modifier
                                .verticalScroll(headerScrollState)
                                .fillMaxWidth()
                                .then(
                                    if (isAddEventBoxEnabled) Modifier.clickable(
                                        indication = null,
                                        interactionSource = null,
                                    ) { onAddEventBoxEnabledChange(false) } else Modifier,
                                ),
                        ) {
                            val shownEvents = dayEvents.let { if (isExpanded) it else it.take(3) }
                            Spacer(Modifier.height(10.dp))
                            AnimatedVisibility(shownEvents.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                            }
                            DayEvents(
                                events = shownEvents,
                                navigateToHolidaysSettings = navigateToHolidaysSettings,
                                viewEvent = viewEvent,
                                modifier = Modifier
                                    .animateContentSize(appContentSizeAnimationSpec)
                                    .padding(horizontal = 24.dp),
                            )
                            val appointments = eventsWithoutTime[0].filter { it.source != null }
                            if (dayEvents.size > 3) {
                                Spacer(Modifier.height(4.dp))
                                ExpandArrow(
                                    isExpanded = isExpanded,
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            if (content != null) {
                                if (dayEvents.size <= 3) {
                                    AnimatedVisibility(shownEvents.isNotEmpty()) {
                                        Spacer(Modifier.height(6.dp))
                                    }
                                }
                                content(appointments, headerScrollState) { hasContent = it }
                            }
                            if (dayEvents.size > 3) {
                                Spacer(Modifier.height(if (isExpanded && headerHasFilled) bottomPadding else 0.dp))
                            }
                            if (content == null && dayEvents.size <= 3) {
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                    }
                    ScrollShadow(headerScrollState)
                }
            } else if (maxDayAllDayEvents != 0) EventsRow(
                events = eventsWithoutTime,
                horizontalPadding = pagerArrowSizeAndPadding.dp,
                defaultWidthReduction = 2.dp,
                viewEvent = viewEvent,
                itemsTextStyle = MaterialTheme.typography.bodySmall.copy(
                    textDirection = TextDirection.Content,
                ),
                itemHeight = with(density) { 24.sp.toDp() },
                defaultItems = 3,
                shape = MaterialTheme.shapes.small,
                snackbarHostState = snackbarHostState,
            ) { dayIndex, content ->
                Column {
                    if (!hasWeekPager) {
                        val weekDay = weekStart + dayIndex
                        val weekDayTitle = weekDay.title
                        Text(
                            text = if (isLandscape()) weekDayTitle else weekDay.shortTitle,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .width(cellWidth)
                                .semantics { this.contentDescription = weekDayTitle },
                        )
                    }
                    content()
                }
            }
        }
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
    val scope = rememberCoroutineScope()
    CalendarEventsRow(
        events = events,
        numeral = numeral,
        eventTitle = { it.title },
        eventColor = { eventColor(it) },
        onEventClick = { _, event ->
            if (event is CalendarEvent.DeviceCalendarEvent) viewEvent(event)
            else scope.launch { snackbarHostState.showSnackbar(event.title) }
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
