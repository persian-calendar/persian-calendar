package com.byagowi.persiancalendar.web

import com.byagowi.persiancalendar.entities.Calendar
import kotlin.test.Test
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class EventsTest {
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
