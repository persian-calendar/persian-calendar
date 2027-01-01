package com.byagowi.persiancalendar.app

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.dateIn
import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EventSearchTest {
    @Test
    fun searchDoesNotMoveLeapDayToMarch() {
        val event = CalendarRecord("Leap day", EventSource.International, false, 2, 29, emptyMap())
        assertNull(event.dateIn(Calendar.GREGORIAN, 2025))
        assertEquals(Jdn(Calendar.GREGORIAN, 2024, 2, 29), event.dateIn(Calendar.GREGORIAN, 2024))
    }
}
