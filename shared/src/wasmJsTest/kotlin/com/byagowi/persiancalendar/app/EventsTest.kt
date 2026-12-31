package com.byagowi.persiancalendar.app

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.dateIn
import com.byagowi.persiancalendar.entities.eventsByDay
import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class EventsTest {
    @Test
    fun editingOneHourPreservesOtherNotesAndRemovesEmptyDays() {
        val state = CalendarState()
        val day = Jdn(Calendar.GREGORIAN, 2026, 12, 26)
        state.saveNote(day, 9, "first")
        state.saveNote(day, 10, "second")
        val before = state.notes
        state.saveNote(day, 9, "")
        assertEquals("first", before.getValue(day)[9])
        assertEquals("second", state.notes.getValue(day)[10])
        assertEquals(state.notes, readNotes())
        state.saveNote(day, 10, "")
        assertNull(state.notes[day])
        assertNull(readNotes()[day])
    }

    @Test
    fun searchDoesNotMoveLeapDayToMarch() {
        val event = CalendarRecord("Leap day", EventSource.International, false, 2, 29, emptyMap())
        assertNull(event.dateIn(Calendar.GREGORIAN, 2025))
        assertEquals(Jdn(Calendar.GREGORIAN, 2024, 2, 29), event.dateIn(Calendar.GREGORIAN, 2024))
    }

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
