package com.byagowi.persiancalendar.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.shared.R as SharedR

private enum class View(val label: Int) {
    Month(SharedR.string.month), Week(SharedR.string.week), Schedule(SharedR.string.schedule),
}

private enum class Popup { Events, Search, Shifts }

@Composable
internal fun CalendarScreen(state: TvState, focusRequester: FocusRequester) {
    var view by rememberSaveable { mutableStateOf(View.Month) }
    var popup by rememberSaveable { mutableStateOf<Popup?>(null) }
    val types = shiftTitles()
    var shifts by remember(types) {
        mutableStateOf(ShiftPlan.decode(state.prefs.getString(shiftPreference, null), types))
    }
    val selected = state.selected
    val date = selected on state.calendar
    val week = view == View.Week
    val first = if (week) selected - (selected.weekDay - state.weekStart)
    else Jdn(state.calendar, date.year, date.month, 1)
    val last = if (week) first + 6 else monthStart(first, state.calendar, 1) - 1
    val entries = calendarEntries(state, first, last)
    val events = remember(entries) { entries.groupBy { it.day } }
    val today = stringResource(SharedR.string.today)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    fun page(offset: Int) {
        state.selected = if (week) selected + 7 * offset else moveDate(selected, state.calendar, offset)
    }
    fun details() {
        popup = Popup.Events
    }
    Column(
        Modifier.fillMaxSize().onPreviewKeyEvent {
            if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (it.key) {
                Key.PageUp -> page(-1)
                Key.PageDown -> page(1)
                else -> return@onPreviewKeyEvent false
            }
            true
        },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            View.entries.forEach { option ->
                val focus = if (option == view) Modifier.focusRequester(focusRequester)
                else Modifier
                TvAction(stringResource(option.label), focus.weight(1f), selected = view == option) {
                    view = option
                }
            }
            TvDateAction(state, selected, Modifier.weight(1.7f)) { state.selected = it }
            TvAction(today, Modifier.weight(1f)) { state.selected = state.today }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvPanel(Modifier.weight(1.5f).fillMaxHeight()) {
                val period = stringResource(if (week) SharedR.string.week else SharedR.string.month)
                val previous = stringResource(SharedR.string.previous_x, period)
                val next = stringResource(SharedR.string.next_x, period)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TvAction(
                        if (rtl) "→" else "←", Modifier.semantics { contentDescription = previous },
                    ) { page(-1) }
                    Text(
                        "${state.monthName(state.calendar, date.month)} ${state.format(date.year)}",
                        Modifier.weight(1f), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    TvAction(
                        if (rtl) "←" else "→", Modifier.semantics { contentDescription = next },
                    ) { page(1) }
                }
                if (view != View.Schedule) {
                    CalendarGrid(
                        state, first, last, events, shifts,
                        if (week) Modifier.height(80.dp) else Modifier.weight(1f),
                        ::details,
                    )
                }
                if (view != View.Month) {
                    key(first) {
                        val days = (first..last).filter {
                            week || it in events || shifts?.shift(it) != null
                        }.toList()
                        Agenda(state, days, events, shifts, Modifier.weight(1f)) {
                            state.selected = it
                            details()
                        }
                    }
                }
            }
            val items = events[selected].orEmpty()
            TvPanel(Modifier.weight(1f).fillMaxHeight()) {
                val heading = if (selected == state.today) "$today  ·  " else ""
                TvTitle(heading + state.weekday(selected))
                state.calendars.forEach {
                    TvText(state.date(selected, it), muted = it != state.calendar)
                }
                shifts?.shift(selected)?.let {
                    Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TvAction(stringResource(SharedR.string.events), Modifier.fillMaxWidth()) { details() }
                if (items.isEmpty()) TvText(stringResource(SharedR.string.no_event), muted = true)
                else Text(
                    items.take(5).joinToString("\n") { it.label(state) },
                    Modifier.weight(1f), overflow = TextOverflow.Ellipsis, fontSize = 16.sp,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TvAction(stringResource(SharedR.string.search_in_events), Modifier.weight(1f)) {
                popup = Popup.Search
            }
            TvAction(stringResource(SharedR.string.shift_work_settings), Modifier.weight(1f)) {
                popup = Popup.Shifts
            }
            AddEventAction(selected, Modifier.weight(1f))
        }
    }

    val close = { popup = null }
    when (popup) {
        Popup.Events -> EventDetails(
            state, events[selected].orEmpty(), shifts?.shift(selected), close,
        )
        Popup.Search -> EventSearch(state, close)
        Popup.Shifts -> ShiftDialog(state, shifts, types, close) { shifts = it }
        null -> Unit
    }
}

@Composable
private fun Agenda(
    state: TvState,
    days: List<Jdn>,
    events: Map<Jdn, List<CalendarEntry>>,
    shifts: ShiftPlan?,
    modifier: Modifier,
    open: (Jdn) -> Unit,
) {
    if (days.isEmpty()) {
        TvText(stringResource(SharedR.string.nothing_scheduled))
        return
    }
    LazyColumn(
        modifier.fillMaxWidth().padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(days, key = { it.value }) { day ->
            val entries = events[day].orEmpty()
            val summary = listOfNotNull(
                state.weekday(day) + " " + state.format((day on state.calendar).dayOfMonth),
                shifts?.shift(day), entries.firstOrNull()?.label(state),
                if (entries.size > 1) state.format("+${entries.size - 1}") else null,
            ).joinToString("  ·  ")
            TvAction(summary, Modifier.fillMaxWidth(), selected = state.selected == day) { open(day) }
        }
    }
}

@Composable
private fun CalendarGrid(
    state: TvState,
    first: Jdn,
    last: Jdn,
    events: Map<Jdn, List<CalendarEntry>>,
    shifts: ShiftPlan?,
    modifier: Modifier,
    open: () -> Unit,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var focused by remember { mutableStateOf(false) }
    val selected = state.selected
    val offset = first.weekDay - state.weekStart
    val rows = (last - first + offset) / 7 + 1
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    val description = listOfNotNull(
        state.weekday(selected), state.date(selected), shifts?.shift(selected),
        events[selected]?.firstOrNull()?.label(state),
    ).joinToString(", ")
    Column(
        modifier.fillMaxWidth().saveTvFocus().onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent {
                if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                state.selected = gridDay(it.key, rtl, selected, first, last)
                    ?: return@onPreviewKeyEvent false
                true
            }
            .clickable(onClickLabel = stringResource(SharedR.string.events), onClick = open)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Row {
            repeat(7) {
                Text(
                    state.weekday(first - offset + it, short = true).take(if (state.persian) 1 else 3),
                    Modifier.weight(1f), textAlign = TextAlign.Center,
                    color = colors.onSurfaceVariant, fontSize = 15.sp,
                )
            }
        }
        repeat(rows) { row ->
            Row(Modifier.weight(1f)) {
                repeat(7) { column ->
                    val day = first + (row * 7 + column - offset)
                    val active = day == selected
                    val highlight = active && focused
                    val items = events[day].orEmpty()
                    val color = when {
                        highlight -> colors.onPrimary
                        items.any { it.holiday } -> colors.error
                        else -> colors.onSurface
                    }
                    val background = when {
                        highlight -> colors.primary
                        active -> colors.primary.copy(alpha = .24f)
                        else -> Color.Transparent
                    }
                    val outline = if (day == state.today && day >= first && day <= last) {
                        Modifier.border(2.dp, colors.primary, shape)
                    } else Modifier
                    Box(
                        Modifier.weight(1f).fillMaxHeight().padding(2.dp)
                            .background(background, shape).then(outline),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (day >= first && day <= last) {
                            Text(
                                state.format((day on state.calendar).dayOfMonth),
                                color = color, fontSize = 19.sp,
                            )
                            if (items.isNotEmpty()) Box(
                                Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                                    .size(4.dp).background(color, CircleShape),
                            )
                            shifts?.shift(day)?.let {
                                Text(
                                    it.take(1),
                                    Modifier.align(Alignment.TopEnd).padding(horizontal = 3.dp),
                                    fontSize = 12.sp, color = color,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun CalendarEntry.label(state: TvState) = when {
    time != null -> "${state.time(time)}  $title"
    holiday -> "◆  $title"
    else -> title
}

@Composable
private fun EventDetails(
    state: TvState,
    events: List<CalendarEntry>,
    shift: String?,
    close: () -> Unit,
) {
    TvDialog(state.weekday(state.selected) + "  ·  " + state.date(state.selected), close) {
        if (shift != null) TvText(shift)
        if (events.isEmpty()) TvText(stringResource(SharedR.string.no_event))
        events.forEach { event ->
            var focused by remember { mutableStateOf(false) }
            val border = if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary)
            else Modifier
            val text = if (event.holiday) stringResource(SharedR.string.holiday_title, event.title)
            else event.label(state)
            TvText(
                text, Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }
                    .focusable().then(border).padding(8.dp),
            )
        }
    }
}

@Composable
private fun EventSearch(state: TvState, close: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val calendar = state.calendar
    val year = (state.selected on calendar).year
    val search = stringResource(SharedR.string.search_in_events)
    TvDialog("$search  ·  ${state.format(year)}", close) {
        TvInput(search, query, { query = it }, Modifier.fillMaxWidth())
        if (query.isBlank()) return@TvDialog
        val first = Jdn(calendar, year, 1, 1)
        val entries = calendarEntries(state, first, monthStart(first, calendar, 12) - 1)
        val matches = remember(entries, query) { entries.matching(query) }
        if (matches.isEmpty()) TvText(stringResource(R.string.cal_no_matches))
        LazyColumn(
            Modifier.heightIn(max = 220.dp).fillMaxWidth().padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(matches) { event ->
                val text = state.date(event.day) + "  ·  " + event.label(state)
                TvAction(text, Modifier.fillMaxWidth()) {
                    state.selected = event.day
                    close()
                }
            }
        }
    }
}
