package com.byagowi.persiancalendar.app

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NotesTest {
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
}
