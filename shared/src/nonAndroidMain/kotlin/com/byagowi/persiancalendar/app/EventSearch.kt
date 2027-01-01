package com.byagowi.persiancalendar.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.dateIn
import com.byagowi.persiancalendar.entities.eventsByDay
import com.byagowi.persiancalendar.entities.yearForAnnualEvent
import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.ui.calendar.DetailsTab
import com.byagowi.persiancalendar.ui.calendar.EventSearchContent
import com.byagowi.persiancalendar.ui.calendar.createSearchRegex

private class SearchResult(
    val title: String, val date: Jdn, val alias: String? = null, val hour: Int? = null, val personal: Boolean = false,
)

private fun CalendarState.searchableEvents(): List<SearchResult> =
    buildList {
        val groups = eventGroups
        eventsByDay.forEach { (calendar, days) ->
            val start = selected on calendar

            fun include(event: CalendarRecord, year: Int) {
                val date = event.dateIn(calendar, year) ?: return
                add(SearchResult(event.title, date, event.metadata["alias"] as? String))
            }
            for (day in days.values) {
                for (record in day) {
                    val event = record.forGroups(calendar, groups) ?: continue
                    include(event, start.yearForAnnualEvent(event.month))
                }
            }
            for (year in start.year..start.year + 1) {
                for (day in calendar.recurringEvents(year, groups).values) {
                    for (event in day) {
                        if ((event.month >= start.month) == (year == start.year)) include(event, year)
                    }
                }
            }
        }
    }

private fun CalendarState.searchableNotes() =
    buildList<SearchResult> {
        deviceEvents.forEach { (day, events) ->
            events.forEach { add(SearchResult(it.title, day, personal = true)) }
        }
        notes.forEach { (day, hours) ->
            if (day - current in -366..366)
                hours.forEachIndexed { hour, text ->
                    if (text.isNotBlank()) add(SearchResult(text, day, hour = hour))
                }
        }
    }.sortedBy { it.date.value }

@Composable
internal fun EventSearch(state: CalendarState, requestFocus: Boolean) {
    val events =
        remember(state.selected, state.eventGroups, state.hijriOffset, numeral) {
            state.searchableEvents()
        }
    val notes = remember(state.current, state.notes, state.deviceEvents) { state.searchableNotes() }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        EventSearchContent(
            requestFocus, events,
            titleOf = { it.title },
            aliasOf = { it.alias },
            onClose = state::closePage,
            onSelect = { result ->
                state.selected = result.date
                if (result.hour != null) {
                    state.detailTab = DetailsTab.Calendar
                    state.noteHour = result.hour
                } else if (result.personal)
                    state.detailTab = DetailsTab.Events
            },
        ) { query ->
            remember(query, notes) {
                if (query.isBlank()) return@remember emptyList()
                val regex = createSearchRegex(query.trim())
                notes
                    .asSequence()
                    .filter { regex.containsMatchIn(it.title) }
                    .take(100)
                    .toList()
            }
        }
    }
}
