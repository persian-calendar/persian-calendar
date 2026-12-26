package com.byagowi.persiancalendar.tv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import com.byagowi.persiancalendar.entities.Jdn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val eventOrder = compareBy<CalendarEntry>({ it.day.value }, { !it.holiday })

@Composable
internal fun calendarEntries(
    state: TvState,
    first: Jdn,
    last: Jdn,
): List<CalendarEntry> {
    val zone = state.zone
    val holidays = state.showHolidays
    val other = state.showEvents
    return key(first, last, holidays, other, zone) {
        val entries by produceState(emptyList<CalendarEntry>()) {
            value = withContext(Dispatchers.Default) {
                iranEvents(first, last, holidays, other, zone.id == "Asia/Tehran")
                    .sortedWith(eventOrder)
            }
        }
        entries
    }
}
