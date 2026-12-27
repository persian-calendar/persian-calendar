package com.byagowi.persiancalendar.web

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.ui.calendar.CalendarSearchBar
import com.byagowi.persiancalendar.ui.calendar.DetailsTab
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec

private class SearchResult(val title: String, val date: Jdn, val alias: String? = null, val hour: Int? = null)

private fun CalendarState.searchableEvents(): List<SearchResult> = buildList {
    val groups = eventGroups
    val offset = mainCalendar.getMonthsDistance(current, selected)
    records.forEach { (calendar, days) ->
        val start = calendar.getMonthStartFromMonthsDistance(current, offset)
        for (day in days.values) for (record in day) {
            val event = record.forGroups(calendar, groups) ?: continue
            val year = start.year + if (event.month < start.month) 1 else 0
            val date = Jdn(calendar, year, event.month, event.day)
            add(SearchResult(event.title, date, event.metadata["alias"] as? String))
        }
    }
    for (calendar in calendars) {
        val today = current on calendar
        for (year in today.year..today.year + 1) {
            for (day in calendar.recurringEvents(year, groups).values) for (event in day) {
                if ((event.month >= today.month) == (year == today.year)) {
                    val date = Jdn(calendar, year, event.month, event.day)
                    add(SearchResult(event.title, date, event.metadata["alias"] as? String))
                }
            }
        }
    }
}

private fun CalendarState.searchableNotes() = buildList<SearchResult> {
    notes.forEach { (day, hours) ->
        if (day - current in -366..366) hours.forEachIndexed { hour, text ->
            if (text.isNotBlank()) add(SearchResult(text, day, hour = hour))
        }
    }
}.sortedBy { it.date.value }

@Composable
internal fun EventSearch(state: CalendarState, requestFocus: Boolean) {
    val field = rememberTextFieldState()
    val bar = rememberSearchBarState()
    val query = field.text.toString()
    val events = remember(state.current, state.selected, state.mainCalendar, state.eventGroups, state.hijriOffset, numeral) {
        state.searchableEvents()
    }
    val notes = remember(state.current, state.notes) { state.searchableNotes() }
    val matches = remember(query, events, notes) {
        if (query.isBlank()) return@remember emptyList()
        val regex = Regex("\\b" + Regex.escape(query.trim()), RegexOption.IGNORE_CASE)
        notes.filter { regex.containsMatchIn(it.title) }.take(100) + events.asSequence().filter {
            regex.containsMatchIn(it.title) || it.alias?.let(regex::containsMatchIn) == true
        }.take(50).toList()
    }
    LaunchedEffect(requestFocus) { if (requestFocus) bar.animateToExpanded() }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        CalendarSearchBar(
            field, bar, Modifier.semantics { contentDescription = "جستجوی رویدادها" },
            onClose = state::closePage,
        ) {
            LazyColumn {
                items(matches) { result ->
                    Box(Modifier.fillMaxWidth().clickable {
                        state.closePage()
                        state.selected = result.date
                        if (result.hour != null) {
                            state.detailTab = DetailsTab.Calendar
                            state.noteHour = result.hour
                        }
                    }.padding(horizontal = 24.dp, vertical = 20.dp)) {
                        AnimatedContent(result.title, transitionSpec = appCrossfadeSpec) { title ->
                            Text(
                                title, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                            )
                        }
                    }
                }
            }
        }
    }
}
