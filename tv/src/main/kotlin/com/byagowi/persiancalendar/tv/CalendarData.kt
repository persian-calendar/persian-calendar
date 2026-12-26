package com.byagowi.persiancalendar.tv

import androidx.compose.ui.input.key.Key
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.dateIn
import com.byagowi.persiancalendar.entities.forEachRecurringEvent
import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.generated.gregorianEvents
import com.byagowi.persiancalendar.generated.islamicEvents
import com.byagowi.persiancalendar.generated.persianEvents

// Horizontal movement wraps into neighboring months. Vertical edges let focus leave the grid.
internal fun gridDay(key: Key, rtl: Boolean, day: Jdn, first: Jdn, last: Jdn): Jdn? = when (key) {
    Key.DirectionLeft -> day + if (rtl) 1 else -1
    Key.DirectionRight -> day + if (rtl) -1 else 1
    Key.DirectionUp -> (day - 7).takeIf { it >= first }
    Key.DirectionDown -> (day + 7).takeIf { it <= last }
    else -> null
}

internal data class CalendarEntry(
    val day: Jdn,
    val title: String,
    val holiday: Boolean = false,
    val alias: String? = null,
    val time: Long? = null,
)

private fun String.searchText() = trim().replace('ي', 'ی').replace('ك', 'ک').replace('‌', ' ')

internal fun List<CalendarEntry>.matching(query: String): List<CalendarEntry> {
    val term = query.searchText()
    if (term.isBlank()) return emptyList()
    return filter {
        it.title.searchText().contains(term, ignoreCase = true) ||
            it.alias?.searchText()?.contains(term, ignoreCase = true) == true
    }
}

private val eventSources by lazy {
    mapOf(
        Calendar.SHAMSI to persianEvents,
        Calendar.ISLAMIC to islamicEvents,
        Calendar.GREGORIAN to gregorianEvents,
    )
}

internal fun iranEvents(
    first: Jdn,
    last: Jdn,
    holidays: Boolean,
    other: Boolean,
    inIran: Boolean,
): List<CalendarEntry> = buildList {
    if (!holidays && !other) return@buildList
    for ((calendar, events) in eventSources) {
        for (year in (first on calendar).year..(last on calendar).year) {
            if (year == 0) continue
            fun include(record: CalendarRecord) {
                val iran = record.source == EventSource.Iran
                if (!iran && record.source != EventSource.IranFormer) return
                val always = record.metadata["alwaysDisplayed"] == true
                val holiday = holidays && record.isHoliday
                if (!other && !holiday && !always) return
                if (!inIran && calendar == Calendar.ISLAMIC && !always && !holiday) return
                val day = record.dateIn(calendar, year) ?: return
                if (day < first || day > last) return
                add(CalendarEntry(day, record.title, holiday, record.metadata["alias"] as? String))
            }
            events.forEach(::include)
            calendar.forEachRecurringEvent(year, { source, _ -> source == EventSource.Iran }) { record, _ ->
                include(record)
            }
        }
    }
}
