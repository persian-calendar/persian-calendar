package com.byagowi.persiancalendar.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MOON
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.DeviceEventDaySegment
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Jdn.Companion.dayMillis
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.astronomy
import com.byagowi.persiancalendar.shared.generated.resources.browser_only
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.date_details
import com.byagowi.persiancalendar.shared.generated.resources.hour_note
import com.byagowi.persiancalendar.shared.generated.resources.save
import com.byagowi.persiancalendar.ui.RailDestination
import com.byagowi.persiancalendar.ui.astronomy.CalendarMoon
import com.byagowi.persiancalendar.ui.calendar.AddEventButton
import com.byagowi.persiancalendar.ui.calendar.CalendarDetailPager
import com.byagowi.persiancalendar.ui.calendar.CalendarDetails
import com.byagowi.persiancalendar.ui.calendar.CalendarPanes
import com.byagowi.persiancalendar.ui.calendar.DetailsTab
import com.byagowi.persiancalendar.ui.calendar.HourGrid
import com.byagowi.persiancalendar.ui.calendar.SelectedDayEvents
import com.byagowi.persiancalendar.ui.calendar.ShiftSummary
import com.byagowi.persiancalendar.ui.calendar.WeekPage
import com.byagowi.persiancalendar.ui.calendar.calendarpager.CalendarMonthPager
import com.byagowi.persiancalendar.ui.calendar.calendarpager.DayDecoration
import com.byagowi.persiancalendar.ui.calendar.calendarpager.MonthColors
import com.byagowi.persiancalendar.ui.calendar.calendarpager.PageArrowAction
import com.byagowi.persiancalendar.ui.calendar.calendarpager.applyOffset
import com.byagowi.persiancalendar.ui.calendar.calendarpager.calendarDaysTable
import com.byagowi.persiancalendar.ui.calendar.calendarpager.calendarPagerState
import com.byagowi.persiancalendar.ui.calendar.calendarpager.homeCalendarPagerSize
import com.byagowi.persiancalendar.ui.calendar.calendarpager.monthArrows
import com.byagowi.persiancalendar.ui.calendar.calendarpager.pageForMonthsDistance
import com.byagowi.persiancalendar.ui.calendar.defaultCellHeight
import com.byagowi.persiancalendar.ui.calendar.initialHour
import com.byagowi.persiancalendar.ui.common.CalendarProgress
import com.byagowi.persiancalendar.ui.common.CalendarWeekday
import com.byagowi.persiancalendar.ui.common.CalendarsFlow
import com.byagowi.persiancalendar.ui.common.ExpandArrow
import com.byagowi.persiancalendar.ui.common.NumberPicker
import com.byagowi.persiancalendar.ui.common.screenBounds
import com.byagowi.persiancalendar.ui.utils.useCalendarPanes
import io.github.cosinekitty.astronomy.Time
import io.github.persiancalendar.calendar.AbstractDate
import kotlin.math.abs
import kotlin.time.Clock
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalendarScreen(state: CalendarState) {
    val wide = LocalWindowInfo.current.containerDpSize.useCalendarPanes
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Let the grid scroll out of the way when a short window cannot fit the tabs and their content.
        val paneHeight = if (wide) maxHeight else maxHeight.coerceAtLeast(480.dp)
        CalendarPanes(
            wide = wide,
            pagerSize = homeCalendarPagerSize(wide, maxWidth, paneHeight, 0.dp),
            availableHeight = paneHeight,
            modifier = if (paneHeight > maxHeight) Modifier.verticalScroll(rememberScrollState()).height(paneHeight)
            else Modifier,
            grid = {
                val grid = if (wide) it else it.fillMaxWidth().heightIn(max = maxHeight)
                CalendarGrid(state, grid, wide, verticalSwipe = paneHeight == maxHeight)
            },
            details = { Agenda(state, it.fillMaxWidth(), wide) },
        )
        AddEventButton(
            onClick = { state.addEvent() },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 16.dp),
            visible = state.detailTab == DetailsTab.Events && !state.searching,
        )
    }
}

@Composable
internal fun calendarMonthColors(state: CalendarState): MonthColors {
    val primary = darkColors.primary
    return MonthColors(
        contentColor = LocalContentColor.current,
        appointments = primary,
        holidays = primary,
        todayOutline = if (state.dark) primary else androidx.compose.ui.graphics.Color(0xff7a90c8),
        indicatorFill = LocalContentColor.current.copy(alpha = if (state.dark) .75f else 1f),
        holidaysFill = primary.copy(alpha = if (state.dark) .1f else .125f),
    )
}

@Composable
internal fun CalendarGrid(
    state: CalendarState,
    modifier: Modifier,
    wide: Boolean,
    verticalSwipe: Boolean = true,
    weekStartDay: Jdn? = null,
    weekSize: DpSize? = null,
    select: (Jdn) -> Unit = { state.selected = it },
    weekArrows: PageArrowAction? = null,
) {
    val weekMode = weekStartDay != null
    val threshold = with(androidx.compose.ui.platform.LocalDensity.current) { 60.dp.toPx() }
    var vertical by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(
        modifier.draggable(
            state = rememberDraggableState { vertical += it },
            orientation = Orientation.Vertical,
            enabled = verticalSwipe,
            onDragStarted = { vertical = 0f },
            onDragStopped = {
                if (abs(vertical) > threshold) {
                    if (weekMode) state.closePage()
                    else state.calendarOptions.swipe(state, vertical < 0)
                }
            },
        ),
    ) {
        if (maxWidth <= 96.dp) return@BoxWithConstraints
        val primary = darkColors.primary
        val cell = if (weekSize != null) weekSize.height / 2
        else if (wide) minOf(80.dp, (maxHeight - 12.dp).coerceAtLeast(0.dp) / 7)
        else minOf(60.dp, maxWidth * .12f, maxHeight * .65f / 7)
        val options = state.calendarOptions
        val measurer = rememberTextMeasurer(cacheSize = 48)
        val content = LocalContentColor.current
        val style = MaterialTheme.typography.bodySmall.copy(color = content.copy(alpha = .7f))
        val secondary = state.calendarOrder[1].takeIf { options.secondary }
        val digits = if (numeral.isArabic) numeral else secondary?.preferredNumeral ?: Numeral.ARABIC
        val calendar = state.mainCalendar
        var anchor by remember(calendar) { mutableStateOf(state.selected) }
        val distance = calendar.getMonthsDistance(anchor, state.selected)
        val pager = if (weekMode) null else calendarPagerState(-distance)
        val grid = calendarDaysTable<Unit>(
            mainCalendar = state.mainCalendar,
            mainCalendarNumeral = numeral,
            numeral = numeral,
            weekStart = state.weekStart,
            weekEnds = state.weekends,
            weekDayTitle = { weekdays[it.ordinal] },
            shortTitle = { shortWeekdays[it.ordinal] },
            monthColors = calendarMonthColors(state),
            todayCircleWidth = 2.dp,
            useLargeDigits = true,
            isArabicScript = state.rtl,
            isShowWeekOfYearEnabled = state.weekNumbers,
            eventsKey = state.eventGroups,
            dayDecoration = { day, _ ->
                val events = remember(day, state.eventGroups, state.hijriOffset) { day.events(state.eventGroups) }
                val hasNote = day in state.notes || day in state.deviceEvents
                val header = listOfNotNull(
                    secondary?.let { digits.format((day on it).dayOfMonth) },
                    options.shifts?.title(day, abbreviated = true),
                ).joinToString(" ")
                DayDecoration(events.any { it.isHoliday }, Modifier.drawBehind {
                    if (header.isNotEmpty()) {
                        val diameter = this.size.minDimension
                        val sizeRatio = if (digits.isArabicIndicVariants) 15 else 11
                        val baseline = this.size.height / 2 - diameter * (if (digits.isArabicIndicVariants) 7 else 10) / 40
                        val text = measurer.measure(header, style.copy(fontSize = (diameter * sizeRatio / 40).toSp()))
                        drawText(text, topLeft = Offset((this.size.width - text.size.width) / 2, baseline - text.firstBaseline))
                    }
                    val radius = this.size.minDimension / 20
                    val offset = if (hasNote && events.isNotEmpty()) radius * 1.5f else 0f
                    val y = center.y + radius * 6
                    if (hasNote) drawCircle(primary, radius, Offset(center.x + offset, y))
                    if (events.isNotEmpty()) drawCircle(content, radius, Offset(center.x - offset, y))
                })
            },
            dayDescription = { day, _ -> day.label(state.mainCalendar) },
            suggestedPagerSize = DpSize(maxWidth, cell.coerceAtLeast(32.dp) * if (weekMode) 2 else 7),
            isWeekMode = weekMode,
            addEvent = { state.addEvent(it) },
            onWeekClick = {
                state.selected = it
                state.openCalendarView(CalendarView.WeekView)
            },
            today = state.current,
            setSelectedDay = select,
            arrowAction = weekArrows ?: requireNotNull(pager).monthArrows(),
            modifier = Modifier.fillMaxWidth(),
        )
        if (pager == null) {
            val start = calendar.getMonthStartFromMonthsDistance(state.selected, 0)
            val week = requireNotNull(weekStartDay).getWeekOfYear(Jdn(calendar, start.year, 1, 1), state.weekStart)
            grid(start, Jdn(start), Unit, week, state.selected != state.current, state.selected)
        } else {
            LaunchedEffect(pager, anchor, distance) {
                val target = pageForMonthsDistance(-distance)
                if (-applyOffset(target) != distance) {
                    anchor = state.selected
                    return@LaunchedEffect
                }
                if (target != pager.currentPage) pager.scrollToPage(target)
                snapshotFlow { pager.settledPage }.collect { page ->
                    val delta = -applyOffset(page) - calendar.getMonthsDistance(anchor, state.selected)
                    if (delta != 0) state.shiftMonth(delta)
                }
            }
            CalendarMonthPager(pager, calendar, anchor) { start, day ->
                grid(start, day, Unit, null, state.selected != state.current, state.selected)
            }
        }
    }
}

@Composable
fun ColumnScope.DateDetails(state: CalendarState, skip: Calendar? = null, expanded: Boolean = state.expanded) {
    val day = state.selected
    val share = ShareFacilitator.create(stringResource(Res.string.calendar))
    CalendarWeekday(
        weekday = weekdays[day.weekDay.ordinal],
        showMoon = expanded,
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, top = if (skip == null) 24.dp else 12.dp),
    ) {
        val time = remember(day, state.current) {
            Time.fromMillisecondsSince1970(Clock.System.now().toEpochMilliseconds() + (day - state.current) * dayMillis)
        }
        val astronomy = stringResource(Res.string.astronomy)
        CalendarMoon(
            time, state.location[0] < 0,
            Modifier.padding(end = 8.dp).size(20.dp).screenBounds(SHARED_CONTENT_KEY_MOON)
                .semantics { contentDescription = astronomy }
                .clickable { state.navigate(RailDestination.Astronomy) },
        )
    }
    CalendarsFlow(
        state.calendarOrder.filter { it != skip }, day, false, numeral,
        AbstractDate::monthName, AbstractDate::numeric, AbstractDate::numeric, share::shareText,
    )
    Spacer(Modifier.height(4.dp))
    CalendarProgress(day, skip ?: state.mainCalendar, state.weekStart, numeral, ": ", expanded)
    if (skip != null) Spacer(Modifier.height(8.dp))
    if (skip != null) ExpandArrow(expanded, Modifier.size(20.dp), MaterialTheme.colorScheme.primary)
    if (skip == null) {
        if (state.zodiac) CalendarZodiac(state)
        IconButton(onClick = { state.expanded = !state.expanded }) {
            ExpandArrow(expanded, Modifier.size(20.dp), MaterialTheme.colorScheme.primary, stringResource(Res.string.date_details))
        }
    }
}

@Composable
private fun Agenda(state: CalendarState, modifier: Modifier, wide: Boolean) {
    val height = LocalWindowInfo.current.containerDpSize.height
    Panel(modifier) {
        val day = state.selected
        val hasTimes = state.savedLocation != null
        val tabs = if (hasTimes) DetailsTab.entries else listOf(DetailsTab.Calendar, DetailsTab.Events)
        val eventsTab = state.detailTab == DetailsTab.Events
        val content: @Composable (DetailsTab?) -> Unit = { tab ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                when (tab) {
                    DetailsTab.Calendar -> DateDetails(state)
                    DetailsTab.Times -> if (hasTimes) CalendarTimes(state)
                    DetailsTab.Events -> {
                        if (!wide) Spacer(Modifier.height(16.dp))
                        ShiftSummary(state.current, day, numeral) { state.calendarOptions.shifts?.title(it) }
                        val events = state.entries(day, includeNotes = true, includeShift = false)
                        SelectedDayEvents(day, events.isEmpty(), state.eventsLoading) {
                            state.EventCards(day, events, it, compact = false)
                        }
                        Spacer(Modifier.height(80.dp))
                    }
                    null -> Unit
                }
            }
        }
        if (wide) {
            Column(
                Modifier.heightIn(max = (height - 150.dp).coerceAtLeast(96.dp)).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CalendarDetails(tabs, state.detailTab, { state.detailTab = it }, tabsModifier = Modifier.padding(top = 8.dp)) {
                    content(it)
                }
            }
            if (!eventsTab) HoursGrid(state, day, 1, Modifier.fillMaxWidth().weight(1f))
        } else {
            CalendarDetailPager(tabs, state.detailTab, { state.detailTab = it }) { content(it) }
        }
    }
}

internal fun noteKey(day: Jdn, hour: Int) = "note:${day.value}:$hour"

internal fun readNotes(): Map<Jdn, List<String>> = buildMap<Jdn, MutableList<String>> {
    storageKeys().forEach { key ->
        if (!key.startsWith("note:")) return@forEach
        val day = key.substringAfter(':').substringBefore(':').toLongOrNull() ?: return@forEach
        val hour = key.substringAfterLast(':').toIntOrNull() ?: return@forEach
        if (hour !in 0..23 || key != "note:$day:$hour") return@forEach
        val text = getItem(key)?.takeIf { it.isNotBlank() } ?: return@forEach
        getOrPut(Jdn(day)) { MutableList(24) { "" } }[hour] = text
    }
}

@Composable
internal fun HoursGrid(state: CalendarState, first: Jdn, count: Int, modifier: Modifier, page: WeekPage? = null) {
    val scale = page?.scale ?: remember { mutableFloatStateOf(.75f) }
    val cellHeight = (defaultCellHeight * scale.floatValue).dp
    val scroll = page?.scroll ?: rememberScrollState(with(LocalDensity.current) { (cellHeight * initialHour - 16.dp).roundToPx() })
    page?.setAddAction?.invoke { state.addEvent() }
    val timed = List(count) { column ->
        val day = first + column
        buildList {
            state.deviceEvents[day].orEmpty().forEach { event ->
                event.segment?.let { add(event to it) }
            }
            state.notes[day].orEmpty().forEachIndexed { hour, note ->
                if (note.isNotBlank()) {
                    val event = DeviceEvent(note, hour * 60) {
                        state.selected = day
                        state.noteHour = hour
                    }
                    val start = hour * 3_600_000L
                    add(event to DeviceEventDaySegment(start, start + 3_600_000L, hour.toFloat(), hour + 1f))
                }
            }
        }
    }
    val now = state.now
    val local = now + offsetMinutes(localZone(), now.toDouble()) * 60_000L
    BoxWithConstraints(modifier) {
        HourGrid(
            first, state.selected, { state.selected = it }, page?.bottomPadding ?: 0.dp, count,
            maxWidth, scroll, scale, cellHeight, numeral, Jdn.fromUtcMillis(local),
            local.mod(Jdn.dayMillis) / 3_600_000f,
            formatMinutes = { hourLabel(it / 60.0) },
            describeCell = { day, hour -> day.label(state.mainCalendar) + spacedComma + "$hour:00".num() },
            timedEvents = timed,
            eventTitle = { it.title },
            eventColor = { MaterialTheme.colorScheme.primary },
            viewEvent = { it.open() },
            addEvent = { day, start, _ ->
                page?.select?.invoke(day)
                state.addEvent(day, start / 60)
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun NoteDialog(state: CalendarState, initialHour: Int) {
    val day = remember { state.selected }
    var hour by remember { mutableIntStateOf(initialHour) }
    val noteKey = noteKey(day, hour)
    val field = key(noteKey) { rememberTextFieldState(getItem(noteKey).orEmpty()) }
    val focus = remember { FocusRequester() }
    val close = { state.noteHour = null }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(day.label()) },
        text = {
            Column {
                NumberPicker(numeral, hour, 0..23, remember { mutableStateListOf() },
                    label = { "$it:00".num() }, disableEdit = true) { hour = it }
                OutlinedTextField(
                    state = field,
                    modifier = Modifier.focusRequester(focus),
                    label = { Text(stringResource(Res.string.hour_note)) },
                    inputTransformation = InputTransformation.maxLengthTrim(160),
                )
                LaunchedEffect(Unit) { focus.requestFocus() }
                if (isBrowser) Text(stringResource(Res.string.browser_only))
            }
        },
        confirmButton = {
            TextButton({
                state.saveNote(day, hour, field.text.trim().toString())
                close()
            }) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(close) { Text(stringResource(Res.string.cancel)) } },
    )
}
