package com.byagowi.persiancalendar.app

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.dateIn
import com.byagowi.persiancalendar.entities.eventsByDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CalendarEventsTest {
    @Test
    fun searchRespectsTheSameInclusiveYearsAsTheCalendar() {
        val calendar = Calendar.SHAMSI
        val event = eventsByDay.getValue(calendar).getValue(423).single { it.metadata["endingPersianYear"] == 1402 }
        for (year in listOf(1395, 1396, 1402, 1403)) {
            val day = Jdn(calendar, year, 4, 23)
            val expected = day.takeIf { year in 1396..1402 }
            assertEquals(expected, event.dateIn(calendar, year))
            assertEquals(expected != null, day.events(setOf(EventGroup.Other)).any { it.title == event.title })
        }
    }

    @Test
    fun recurringHolidaysAreIndexedOncePerYearAndSelection() {
        val calendar = Calendar.ISLAMIC
        val groups = setOf(EventGroup.Holidays)
        val events = calendar.recurringEvents(1448, groups)
        val lastDay = calendar.getMonthLength(1448, 2)
        assertTrue(events[200 + lastDay].orEmpty().any { it.isHoliday })
        assertSame(events, calendar.recurringEvents(1448, groups))
        assertNotSame(events, calendar.recurringEvents(1449, groups))
        assertTrue(calendar.recurringEvents(1448, emptySet()).isEmpty())
    }
}
