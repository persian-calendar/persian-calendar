package com.byagowi.persiancalendar.web

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.rows
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.astronomy
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.no_event
import com.byagowi.persiancalendar.shared.generated.resources.save
import com.byagowi.persiancalendar.ui.RailDestination
import com.byagowi.persiancalendar.ui.astronomy.CalendarMoon
import com.byagowi.persiancalendar.ui.calendar.CalendarDetailTabs
import com.byagowi.persiancalendar.ui.calendar.DetailsTab
import com.byagowi.persiancalendar.ui.calendar.calendarpager.DayDecoration
import com.byagowi.persiancalendar.ui.calendar.calendarpager.MonthColors
import com.byagowi.persiancalendar.ui.calendar.calendarpager.calendarDaysTable
import com.byagowi.persiancalendar.ui.calendar.calendarpager.pagerArrowSizeAndPadding
import com.byagowi.persiancalendar.ui.common.CalendarProgress
import com.byagowi.persiancalendar.ui.common.CalendarsFlow
import com.byagowi.persiancalendar.ui.common.ExpandArrow
import com.byagowi.persiancalendar.ui.common.NumberPicker
import com.byagowi.persiancalendar.ui.utils.useCalendarPanes
import com.byagowi.persiancalendar.web.resources.browser_only
import com.byagowi.persiancalendar.web.resources.date_details
import com.byagowi.persiancalendar.web.resources.hour_note
import io.github.cosinekitty.astronomy.Time
import io.github.persiancalendar.calendar.AbstractDate
import kotlinx.browser.localStorage
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.Clock
import com.byagowi.persiancalendar.web.resources.Res as WebRes

@Composable
fun CalendarScreen(state: CalendarState) {
    if (state.calendarPage != null) return CalendarViews(state)
    val size = LocalWindowInfo.current.containerDpSize
    if (size.useCalendarPanes) {
        Row(Modifier.fillMaxSize()) {
            CalendarGrid(state, Modifier.width(minOf(560.dp, size.width * .44f)).fillMaxHeight(), true)
            Agenda(state, Modifier.weight(1f).fillMaxHeight(), true)
        }
    } else {
        // The number of week rows changes with the month. Fill the space below the measured grid.
        Layout(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            content = {
                CalendarGrid(state, Modifier.fillMaxWidth(), false)
                Agenda(state, Modifier.fillMaxWidth(), false)
            },
        ) { [month, agenda], constraints ->
            val grid = month.measure(constraints.copy(minHeight = 0))
            val remaining = (constraints.minHeight - grid.height).coerceAtLeast(0)
            val panel = agenda.measure(constraints.copy(minHeight = remaining))
            layout(constraints.maxWidth, grid.height + panel.height) {
                grid.placeRelative(0, 0)
                panel.placeRelative(0, grid.height)
            }
        }
    }
}

@Composable
internal fun CalendarGrid(state: CalendarState, modifier: Modifier, wide: Boolean, weekMode: Boolean = false) {
    fun shift(direction: Int, year: Boolean = false) {
        if (weekMode) state.selected += direction * 7
        else state.shiftMonth(direction * if (year) 12 else 1)
    }
    val size = LocalWindowInfo.current.containerDpSize
    val threshold = with(androidx.compose.ui.platform.LocalDensity.current) { 60.dp.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    var vertical by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(
        modifier.draggable(
            state = rememberDraggableState { drag += it },
            orientation = Orientation.Horizontal,
            onDragStarted = { drag = 0f },
            onDragStopped = {
                if (abs(drag) > threshold) shift(if (drag > 0) 1 else -1)
            },
        ).draggable(
            state = rememberDraggableState { vertical += it },
            orientation = Orientation.Vertical,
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
        val cell = if (weekMode) ((size.height - 64.dp) / 2).coerceIn(280.dp, 440.dp) / 7
        else if (wide) minOf(80.dp, (maxHeight - 12.dp) / 7)
        else minOf(60.dp, maxWidth * .12f, size.height * .075f)
        val options = state.calendarOptions
        val measurer = rememberTextMeasurer(cacheSize = 48)
        val content = LocalContentColor.current
        val style = MaterialTheme.typography.bodySmall.copy(color = content.copy(alpha = .7f))
        val secondary = state.calendarOrder[1].takeIf { options.secondary }
        val digits = if (numeral.isArabic) numeral else secondary?.preferredNumeral ?: Numeral.ARABIC
        val grid = calendarDaysTable<Unit>(
            mainCalendar = state.mainCalendar,
            mainCalendarNumeral = numeral,
            numeral = numeral,
            weekStart = state.weekStart,
            weekEnds = state.weekends,
            weekDayTitle = { weekdays[it.ordinal] },
            shortTitle = { shortWeekdays[it.ordinal] },
            monthColors = MonthColors(
                contentColor = LocalContentColor.current,
                appointments = primary,
                holidays = primary,
                todayOutline = if (state.dark) primary else androidx.compose.ui.graphics.Color(0xff7a90c8),
                indicatorFill = LocalContentColor.current.copy(alpha = if (state.dark) .75f else 1f),
                holidaysFill = primary.copy(alpha = if (state.dark) .1f else .125f),
            ),
            todayCircleWidth = 2.dp,
            useLargeDigits = true,
            isArabicScript = state.rtl,
            isShowWeekOfYearEnabled = state.weekNumbers,
            eventsKey = state.eventGroups,
            dayDecoration = { day, _ ->
                val events = remember(day, state.eventGroups, state.hijriOffset) { day.events(state.eventGroups) }
                val hasNote = day in state.notes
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
            addEvent = { state.noteHour = 9 },
            onWeekClick = {
                state.selected = it
                state.openCalendarView(CalendarView.WeekView)
            },
            today = state.current,
            setSelectedDay = { state.selected = it },
            arrowAction = { previous, year -> shift(if (previous) -1 else 1, year) },
            modifier = Modifier.fillMaxWidth(),
        )
        val start = state.mainCalendar.getMonthStartFromMonthsDistance(state.selected, 0)
        val week = if (weekMode) state.selected.getWeekOfYear(Jdn(state.mainCalendar, start.year, 1, 1), state.weekStart) else null
        grid(start, Jdn(start), Unit, week, state.selected != state.current, state.selected)
    }
}

@Composable
fun DateDetails(state: CalendarState, skip: Calendar? = null, expanded: Boolean = state.expanded) {
    val day = state.selected
    val share = ShareFacilitator.create(stringResource(Res.string.calendar))
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, top = if (skip == null) 24.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (expanded) {
            val time = remember(day, state.current) {
                Time.fromMillisecondsSince1970(Clock.System.now().toEpochMilliseconds() + (day - state.current) * 86_400_000L)
            }
            val astronomy = stringResource(Res.string.astronomy)
            CalendarMoon(
                time, state.location[0] < 0,
                Modifier.padding(end = 8.dp).size(20.dp)
                    .semantics { contentDescription = astronomy }
                    .clickable { state.navigate(RailDestination.Astronomy) },
            )
        }
        Text(weekdays[day.weekDay.ordinal], color = MaterialTheme.colorScheme.primary)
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
            ExpandArrow(expanded, Modifier.size(20.dp), MaterialTheme.colorScheme.primary, stringResource(WebRes.string.date_details))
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
        val showTabs = wide || hasTimes
        val eventsTab = showTabs && state.detailTab == DetailsTab.Events
        val details: @Composable ColumnScope.() -> Unit = {
            if (showTabs) {
                CalendarDetailTabs(
                    tabs, state.detailTab,
                    { state.detailTab = it }, Modifier.padding(top = 8.dp),
                )
            }
            if (!showTabs || state.detailTab == DetailsTab.Calendar) DateDetails(state)
            if (hasTimes && state.detailTab == DetailsTab.Times) CalendarTimes(state)
            if (!showTabs || eventsTab) {
                val events = state.entries(day, includeNotes = true)
                if (events.isNotEmpty()) state.EventCards(
                    day, events, Modifier.padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 8.dp), compact = false,
                ) else if (eventsTab) Text(stringResource(Res.string.no_event), Modifier.padding(8.dp))
            } else if (!wide) state.notes[day]?.forEachIndexed { hour, note ->
                if (note.isNotBlank()) TextButton({ state.noteHour = hour }) { Text("${hour.num()}　$note") }
            }
        }
        if (wide) {
            Column(
                Modifier.heightIn(max = (height - 150.dp).coerceAtLeast(96.dp)).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = details,
            )
            if (!eventsTab) {
                HoursGrid(state, day, 1, Modifier.fillMaxWidth().weight(1f))
            }
        } else details()
    }
}

internal fun noteKey(day: Jdn, hour: Int) = "note:${day.value}:$hour"

internal fun readNotes(): Map<Jdn, List<String>> = buildMap<Jdn, MutableList<String>> {
    repeat(localStorage.length) { index ->
        val key = localStorage.key(index) ?: return@repeat
        if (!key.startsWith("note:")) return@repeat
        val day = key.substringAfter(':').substringBefore(':').toLongOrNull() ?: return@repeat
        val hour = key.substringAfterLast(':').toIntOrNull() ?: return@repeat
        if (hour !in 0..23 || key != "note:$day:$hour") return@repeat
        val text = localStorage.getItem(key)?.takeIf { it.isNotBlank() } ?: return@repeat
        getOrPut(Jdn(day)) { MutableList(24) { "" } }[hour] = text
    }
}

@Composable
internal fun HoursGrid(state: CalendarState, first: Jdn, count: Int, modifier: Modifier, fullScreen: Boolean = false) {
    val cellHeight = if (fullScreen) 64.dp else 48.dp
    val gutter = pagerArrowSizeAndPadding.dp
    val list = rememberLazyListState(7, with(LocalDensity.current) { (cellHeight - 16.dp).roundToPx() })
    LazyColumn(modifier, state = list) {
        items(24) { hour ->
            Row(Modifier.fillMaxWidth().height(cellHeight)) {
                Box(Modifier.size(gutter, cellHeight).offset(y = -cellHeight / 2), contentAlignment = Alignment.Center) {
                    if (hour != 0) {
                        Text("$hour:00".num(), style = MaterialTheme.typography.bodySmall)
                        HorizontalDivider(Modifier.width(8.dp).align(Alignment.CenterEnd))
                    }
                }
                repeat(count) { column ->
                    val day = first + column
                    VerticalDivider()
                    Column(Modifier.weight(1f).fillMaxHeight().clickable {
                        state.selected = day
                        state.noteHour = hour
                    }.semantics { contentDescription = day.label(state.mainCalendar) + spacedComma + "$hour:00".num() }) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(state.notes[day]?.get(hour).orEmpty(), Modifier.padding(horizontal = 8.dp), maxLines = 2)
                    }
                }
                if (count > 1) {
                    VerticalDivider()
                    Spacer(Modifier.width(gutter))
                }
            }
        }
    }
}

@Composable
fun NoteDialog(state: CalendarState, initialHour: Int) {
    val day = remember { state.selected }
    var hour by remember { mutableIntStateOf(initialHour) }
    val noteKey = noteKey(day, hour)
    val field = key(noteKey) { rememberTextFieldState(localStorage.getItem(noteKey).orEmpty()) }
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
                    label = { Text(stringResource(WebRes.string.hour_note)) },
                    inputTransformation = InputTransformation.maxLengthTrim(160),
                )
                LaunchedEffect(Unit) { focus.requestFocus() }
                Text(stringResource(WebRes.string.browser_only))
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
