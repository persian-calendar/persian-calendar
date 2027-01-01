package com.byagowi.persiancalendar.app

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.columns
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.rows
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.shared.generated.resources.day_view
import com.byagowi.persiancalendar.shared.generated.resources.month
import com.byagowi.persiancalendar.shared.generated.resources.month_pray_times
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.print
import com.byagowi.persiancalendar.shared.generated.resources.view_source
import com.byagowi.persiancalendar.shared.generated.resources.week
import com.byagowi.persiancalendar.shared.generated.resources.week_view
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.ui.calendar.AddEventButton
import com.byagowi.persiancalendar.ui.calendar.CalendarEventCard
import com.byagowi.persiancalendar.ui.calendar.CalendarEventSource
import com.byagowi.persiancalendar.ui.calendar.CalendarEventsRow
import com.byagowi.persiancalendar.ui.calendar.CalendarHeading
import com.byagowi.persiancalendar.ui.calendar.EventTransition
import com.byagowi.persiancalendar.ui.calendar.ScheduleScreenContent
import com.byagowi.persiancalendar.ui.calendar.WeekModeTransition
import com.byagowi.persiancalendar.ui.calendar.calendarpager.pagerArrowSizeAndPadding
import com.byagowi.persiancalendar.ui.calendar.description
import com.byagowi.persiancalendar.ui.calendar.monthview.MonthScreenContent
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.AppModesDropDown
import com.byagowi.persiancalendar.ui.common.NavigationArrow
import com.byagowi.persiancalendar.ui.common.OverflowMenu
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.arrowBackIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.calendarViewDayIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.calendarViewWeekIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowDownIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowLeftIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowRightIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowUpIcon
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val middle = 5000

@Composable
internal fun CalendarViews(state: CalendarState, view: CalendarView) {
    val close = state::closePage
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), onBackCompleted = close)
    if (view == CalendarView.Schedule) return Schedule(state)
    if (view == CalendarView.MonthView) return Month(state)
    if (view == CalendarView.WeekView) return Week(state)
    Year(state)
}

@Composable
private fun Week(state: CalendarState) {
    var week by remember { mutableStateOf(true) }
    val tall = LocalWindowInfo.current.containerDpSize.height > 600.dp
    SharedTransitionLayout(Modifier.fillMaxSize()) {
        WeekModeTransition(week) { showWeek, toggle, days ->
            val date = state.selected on state.mainCalendar
            Column(Modifier.fillMaxSize()) {
                AppTopBar(
                    navigationIcon = {
                        NavigationArrow(1f, action = state::closePage)
                    },
                    title = {
                        val title = stringResource(CalendarView.WeekView.title)
                        Column(Modifier.fillMaxWidth().semantics { contentDescription = title }.clickable {
                            if (showWeek) state.closePage() else week = true
                        }) { CalendarHeading(date.monthName(), date.year.num()) }
                    },
                    actions = {
                        TodayActionButton(state.selected != state.current) { state.selected = state.current }
                        if (!tall) {
                            val unit = stringResource(if (showWeek) Res.string.week else Res.string.day)
                            val step = if (showWeek) 7 else 1
                            AppIconButton(keyboardArrowLeftIcon, stringResource(Res.string.previous_x, unit)) { state.selected -= step }
                            AppIconButton(keyboardArrowRightIcon, stringResource(Res.string.next_x, unit)) { state.selected += step }
                        }
                        AppIconButton(
                            if (showWeek) calendarViewDayIcon else calendarViewWeekIcon,
                            stringResource(if (showWeek) Res.string.day_view else Res.string.week_view),
                            modifier = toggle,
                        ) { week = !week }
                    },
                )
                if (tall) CalendarGrid(state, Modifier.fillMaxWidth(), wide = false, weekMode = true)
                WeekHours(state, !showWeek, tall, days)
            }
        }
    }
}

@Composable
private fun Year(state: CalendarState) {
    val close = state::closePage
    var calendar by remember { mutableStateOf(state.mainCalendar) }
    var origin by remember { mutableStateOf(state.selected) }
    val list = rememberLazyListState(middle)
    val scope = rememberCoroutineScope()
    val index = list.firstVisibleItemIndex
    val visibleYear = (origin on calendar).year + index - middle
    fun select(day: Jdn) {
        state.selected = day
        close()
    }
    fun jump(to: Int) {
        scope.launch { list.animateScrollToItem(to.coerceIn(0, middle * 2 - 1)) }
    }
    AppTopBar(
        navigationIcon = { NavigationArrow(1f, action = close) },
        title = {
            Box {
                AppModesDropDown(
                    value = calendar,
                    onValueChange = { calendar = it },
                    items = state.calendarOrder.associateWith { stringResource(it.title) },
                )
            }
        },
        actions = {
            TodayActionButton(visibleYear != (state.current on calendar).year) {
                origin = state.current
                scope.launch { list.scrollToItem(middle) }
            }
            val unit = stringResource(Res.string.year)
            AppIconButton(keyboardArrowDownIcon, stringResource(Res.string.next_x, unit)) { jump(index + 1) }
            AppIconButton(keyboardArrowUpIcon, stringResource(Res.string.previous_x, unit)) { jump(index - 1) }
        },
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val rows = if (landscape) 3 else 4
        val columns = 12 / rows
        val height = maxOf(136.dp, (maxHeight - 24.dp) / rows)
        val cell = minOf((maxWidth / columns - 8.dp) / if (state.weekNumbers) 8 else 7, (height - 24.dp) / 7, 25.dp)
            .coerceAtLeast(1.dp)
        LazyColumn(state = list) {
            items(middle * 2) { year ->
                repeat(rows) { row ->
                    Row(Modifier.fillMaxWidth().height(height)) {
                        repeat(columns) { column ->
                            val start = Jdn(calendar, (origin on calendar).year + year - middle, row * columns + column + 1, 1)
                            MiniMonth(state, calendar, start, cell, Modifier.weight(1f), ::select)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun WeekHours(state: CalendarState, singleDay: Boolean, tall: Boolean, modifier: Modifier) {
    val first = if (singleDay) state.selected else state.selected - (state.selected.weekDay - state.weekStart)
    val days = if (singleDay) 1 else 7
    Box(Modifier.fillMaxSize()) {
        val snackbar = remember { SnackbarHostState() }
        Panel(modifier.fillMaxSize()) {
            WeekEvents(state, first, days, snackbar, showDayNames = !tall)
            HoursGrid(state, first, days, Modifier.fillMaxWidth().weight(1f), fullScreen = true)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        AddEventButton({ state.addEvent() }, Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 16.dp))
    }
}

internal class DeviceEvent(val title: String, val minutes: Int?, val open: () -> Unit)

internal fun MutableMap<Jdn, MutableList<DeviceEvent>>.addOccurrence(
    first: Jdn, last: Jdn, start: Long, end: Long, allDay: Boolean,
    title: String, localMillis: (Long) -> Long, open: () -> Unit,
) {
    val localStart = localMillis(start)
    val day = Jdn.fromUtcMillis(localStart)
    // Convert the final occupied instant separately so both midnight and DST transitions work.
    val finalDay = if (end <= start) day else Jdn.fromUtcMillis(localMillis(end - 1))
    for (value in maxOf(day.value, first.value)..minOf(finalDay.value, last.value)) {
        val minutes = if (allDay || value != day.value) null else (localStart.mod(Jdn.dayMillis) / 60_000).toInt()
        getOrPut(Jdn(value)) { mutableListOf() }.add(DeviceEvent(title, minutes, open))
    }
}

internal data class Entry(
    val title: String,
    val holiday: Boolean = false,
    val source: EventSource? = null,
    val hour: Int? = null,
    val device: DeviceEvent? = null,
) {
    val color @Composable get() =
        if (holiday || hour != null || device != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
}

@Composable
internal fun CalendarState.entries(day: Jdn, includeNotes: Boolean): List<Entry> {
    val notes = if (includeNotes) notes[day].orEmpty() else emptyList()
    val personal = deviceEvents[day].orEmpty()
    return remember(day, eventGroups, hijriOffset, numeral, calendarOptions.shifts, notes, personal) {
        buildList {
            calendarOptions.shifts?.title(day)?.let { add(Entry(it)) }
            day.events(eventGroups).forEach { add(Entry(it.title, it.isHoliday, it.source)) }
            personal.forEach { event ->
                val prefix = event.minutes?.let { hourLabel(it / 60.0) + " " }.orEmpty()
                add(Entry(prefix + event.title, device = event))
            }
            notes.forEachIndexed { hour, text ->
                if (text.isNotBlank()) add(Entry(hourLabel(hour.toDouble()) + " " + text, hour = hour))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarState.EventCards(day: Jdn, events: List<Entry>, modifier: Modifier, compact: Boolean) {
    val scope = rememberCoroutineScope()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
        events.forEach { event ->
            EventTransition(event.title, event.color) { label, background ->
                val tooltip = key(day, event.title) { rememberTooltipState(isPersistent = true) }
                CalendarEventCard(label, background, compact, onClick = {
                    when {
                        event.device != null -> event.device.open()
                        event.hour != null -> {
                            selected = day
                            noteHour = event.hour
                        }
                        event.source != null -> scope.launch {
                            if (tooltip.isVisible) tooltip.dismiss() else tooltip.show()
                        }
                        compact -> {
                            selected = day
                            closePage()
                        }
                        else -> calendarOptions.dialog = CalendarView.Shifts
                    }
                }) { _, shape ->
                    val source = event.source
                    if (source != null) TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        state = tooltip,
                        enableUserInput = false,
                        tooltip = {
                            val uri = LocalUriHandler.current
                            RichTooltip(
                                modifier = Modifier.clickable { tooltip.dismiss() },
                                action = {
                                    if (source.link.startsWith("https://")) TextButton({ uri.openUri(source.link) }) {
                                        Text(stringResource(Res.string.view_source))
                                    }
                                },
                            ) {
                                val title = event.title.removeSurrounding(
                                    holidayTitle.substringBefore("%1\$s"), holidayTitle.substringAfter("%1\$s"),
                                )
                                Text(source.description(title) ?: title, textAlign = TextAlign.Center)
                            }
                        },
                    ) { CalendarEventSource(source, event.holiday, false, shape) }
                    else if (event.hour != null || event.device != null) CalendarEventSource(null, false, true, shape)
                }
            }
        }
    }
}

@Composable
private fun VisibleEvents(state: CalendarState, view: CalendarView, day: Jdn) {
    // The outgoing screen stays composed while its exit animation runs.
    if (!state.showDeviceEvents || state.calendarPage != view) return
    DisposableEffect(state, day) {
        state.visibleEventsDay = day
        onDispose { state.visibleEventsDay = null }
    }
}

@Composable
private fun Schedule(state: CalendarState) {
    val print = calendarPrinter()
    val scope = rememberCoroutineScope()
    ScheduleScreenContent(
        initiallySelectedDay = state.selected,
        today = state.current,
        calendar = state.mainCalendar,
        numeral = numeral,
        monthName = { it.monthName() },
        newYearTitle = { it.monthName() + " " + it.year.num() },
        dayDescription = { it.label(state.mainCalendar) },
        select = {
            state.selected = it
            state.closePage()
        },
        preload = { start, count -> VisibleEvents(state, CalendarView.Schedule, start + count / 2) },
        eventsFor = { state.entries(it, includeNotes = true) },
        eventCards = { day, events, padding -> state.EventCards(day, events, padding, compact = true) },
        navigationIcon = { NavigationArrow(1f, action = state::closePage) },
        menu = { OverflowMenu(content = it) },
        datePicker = { day, close, select -> DateDialog(state, day, close, select) },
        surface = { padding, content -> Panel(padding.fillMaxSize()) { Box(Modifier.fillMaxSize(), content = content) } },
        printItem = { _, dismiss ->
            if (print != null) AppDropdownMenuItem({ Text(stringResource(Res.string.print)) }) {
                dismiss()
                scope.launch {
                    // Let the menu close before capturing the calendar.
                    delay(250)
                    print()
                }
            }
        },
    )
}

@Composable
private fun WeekEvents(
    state: CalendarState,
    start: Jdn,
    days: Int,
    snackbar: SnackbarHostState,
    showDayNames: Boolean = false,
) {
    val events = List(days) { state.entries(start + it, includeNotes = false) }
    val click = eventClick(state)
    val height = with(LocalDensity.current) { 24.sp.toDp() }
    CalendarEventsRow(
        events = events,
        numeral = numeral,
        eventTitle = { it.title },
        eventColor = { it.color },
        onEventClick = { column, entry -> click(start + column, entry, snackbar) },
        defaultWidthReduction = 2.dp,
        horizontalPadding = pagerArrowSizeAndPadding.dp,
        itemsTextStyle = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
        itemHeight = height,
        defaultItems = 3,
        shape = MaterialTheme.shapes.small,
    ) { column, content ->
        val day = start + column
        if (showDayNames) Text(weekdays[day.weekDay.ordinal], Modifier.fillMaxWidth(),
            maxLines = 1, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
        content()
    }
}

@Composable
private fun eventClick(state: CalendarState): (Jdn, Entry, SnackbarHostState) -> Unit {
    val scope = rememberCoroutineScope()
    return { day, entry, snackbar ->
        if (entry.device != null) entry.device.open()
        else if (entry.hour != null) {
            state.selected = day
            state.noteHour = entry.hour
        } else scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(entry.title)
        }
    }
}

@Composable
private fun Month(state: CalendarState) {
    val size = LocalWindowInfo.current.containerDpSize
    MonthScreenContent(
        initiallySelectedDay = state.selected,
        today = state.current,
        mainCalendar = state.mainCalendar,
        numeral = numeral,
        mainCalendarNumeral = numeral,
        monthName = { it.monthName() },
        weekStart = state.weekStart,
        weekEnds = state.weekends,
        weekTitle = { weekdays[it.ordinal] },
        shortTitle = { shortWeekdays[it.ordinal] },
        isShowWeekOfYearEnabled = state.weekNumbers,
        monthColors = calendarMonthColors(state),
        todayCircleWidth = 2.dp,
        isLandscape = size.width > size.height,
        navigationIcon = { NavigationArrow(1f, action = state::closePage) },
        select = {
            state.selected = it
            state.closePage()
        },
        dayDescription = { it.label(state.mainCalendar) },
        preload = { VisibleEvents(state, CalendarView.MonthView, it) },
        weekEvents = { start -> List(7) { state.entries(start + it, includeNotes = true) } },
        eventTitle = { it.title },
        eventColor = { it.color },
        holiday = { it.holiday },
        onEventClick = eventClick(state),
        datePicker = { day, close, select -> DateDialog(state, day, close, select) },
    )
}

@Composable
private fun MiniMonth(state: CalendarState, calendar: Calendar, start: Jdn, cell: Dp, modifier: Modifier, select: (Jdn) -> Unit) {
    val date = start on calendar
    val offset = start.weekDay - state.weekStart
    val length = calendar.getMonthLength(date.year, date.month)
    val color = LocalContentColor.current
    val selected = state.selected - start in 0 until length
    val font = with(LocalDensity.current) { (cell * .74f).coerceAtMost(15.dp).toSp() }
    Surface(
        modifier = modifier.padding(4.dp).fillMaxHeight(),
        onClick = { select(if (selected) state.selected else start) },
        shape = MaterialTheme.shapes.large,
        color = color.copy(alpha = .1f), contentColor = color,
        border = if (selected) BorderStroke(2.dp, color.copy(alpha = .15f)) else null,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(date.monthName() + " " + date.year.num(), style = MaterialTheme.typography.bodySmall)
            repeat(7) { row ->
                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    if (state.weekNumbers) {
                        val week = start.getWeekOfYear(Jdn(calendar, date.year, 1, 1), state.weekStart)
                        Text(if (row == 0) "" else (week + row - 1).num(), Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 10.sp)
                    }
                    repeat(7) { column ->
                        val index = (row - 1) * 7 + column - offset
                        val day = start + index
                        val text = when {
                            row == 0 -> shortWeekdays[(state.weekStart + column).ordinal]
                            index in 0 until length -> (index + 1).num()
                            else -> ""
                        }
                        val holiday = index in 0 until length && (day.weekDay in state.weekends ||
                            remember(day, state.eventGroups, state.hijriOffset) {
                                day.events(state.eventGroups).any { it.isHoliday }
                            })
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            val indicator = when {
                                text.isEmpty() || row == 0 -> Modifier
                                day == state.current -> Modifier.border(1.dp, darkColors.primary, CircleShape)
                                holiday -> Modifier.background(darkColors.primary.copy(alpha = .1f), CircleShape)
                                else -> Modifier
                            }
                            val focused = index in 0 until length && day == state.selected
                            val highlight = if (focused) indicator.background(color.copy(alpha = .75f), CircleShape) else indicator
                            Box(highlight.size(cell), contentAlignment = Alignment.Center) {
                                Text(text, fontSize = if (row == 0) font * .8f else font, lineHeight = font, maxLines = 1,
                                    color = when {
                                        focused -> MaterialTheme.colorScheme.surface
                                        holiday -> darkColors.primary
                                        row == 0 -> color.copy(alpha = .7f)
                                        else -> color
                                    })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PrayerDialog(state: CalendarState, close: () -> Unit) {
    val date = state.selected on state.mainCalendar
    val first = Jdn(state.mainCalendar, date.year, date.month, 1)
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconButton(arrowBackIcon, stringResource(Res.string.close), onClick = close)
                    Text(stringResource(Res.string.month_pray_times) + " " + date.monthName() + " " + date.year.num())
                }
                PrayerTable(state, first) {
                    state.selected = it
                    close()
                }
            }
        }
    }
}

@Composable
private fun PrayerTable(state: CalendarState, first: Jdn, select: (Jdn) -> Unit) {
    val date = first on state.mainCalendar
    val labels = listOf(stringResource(Res.string.day)) + prayerLabels()

    @Composable
    fun TimesRow(values: List<String>, modifier: Modifier = Modifier) {
        Row(modifier.padding(vertical = 6.dp)) {
            values.forEach { Text(it, Modifier.width(84.dp), textAlign = TextAlign.Center) }
        }
    }
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        TimesRow(labels)
        LazyColumn {
            items(state.mainCalendar.getMonthLength(date.year, date.month)) { i ->
                val day = first + i
                val values = remember(day) {
                    with(state.timesAt(day)) {
                        listOf((i + 1).num()) + listOf(fajr, sunrise, dhuhr, asr, sunset, maghrib, isha, midnight).map(::hourLabel)
                    }
                }
                TimesRow(values, Modifier.clickable { select(day) })
            }
        }
    }
}
