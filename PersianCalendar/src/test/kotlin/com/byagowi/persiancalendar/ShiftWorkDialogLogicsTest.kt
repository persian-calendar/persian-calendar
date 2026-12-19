package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import com.byagowi.persiancalendar.ui.calendar.shiftwork.needsTitle
import com.byagowi.persiancalendar.ui.calendar.shiftwork.trimEmptyRows
import com.byagowi.persiancalendar.utils.normalizeShiftTitles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShiftWorkDialogLogicsTest {
    @Test
    fun builtInShiftKeysSurviveLanguageChanges() {
        val saved = "Morning=2,Off=1,Custom=3,n=2"
        val keys = normalizeShiftTitles(saved, mapOf("d" to "Morning", "r" to "Off"))
        assertEquals("d=2,r=1,Custom=3,n=2", keys)
        assertEquals(keys, normalizeShiftTitles(keys, mapOf("d" to "صبح", "r" to "تعطیل")))
        assertEquals(saved, normalizeShiftTitles(saved, mapOf("e" to "Off", "r" to "Off")))
    }

    @Test
    fun onlyNonzeroShiftsRequireTitles() {
        assertTrue(ShiftWorkRecord("", 3).needsTitle)
        assertTrue(ShiftWorkRecord("  ", 1).needsTitle)
        assertFalse(ShiftWorkRecord("", 0).needsTitle)
        assertFalse(ShiftWorkRecord("Night", 3).needsTitle)
    }

    @Test
    fun addEmptyOnEmptyState() {
        val input = listOf<ShiftWorkRecord>()
        val expected = listOf(ShiftWorkRecord("", 0))
        assertReducerIntegrity(expected, input)
    }

    @Test
    fun removeEmptyRowsOfState() {
        val input = listOf(
            ShiftWorkRecord("a", 1),
            ShiftWorkRecord("b", 1),
            ShiftWorkRecord("", 0),
            ShiftWorkRecord(" ", 0), // We consider blank empty as well
            ShiftWorkRecord("c", 0), // Not empty as type has some value
            ShiftWorkRecord("", 1), // Not empty as type has some value
            ShiftWorkRecord(" ", 1), // Not empty as type has some value
            ShiftWorkRecord("", 0),
        )
        val expected = listOf(
            ShiftWorkRecord("a", 1),
            ShiftWorkRecord("b", 1),
            ShiftWorkRecord("c", 0),
            ShiftWorkRecord("", 1),
            ShiftWorkRecord(" ", 1),
            ShiftWorkRecord("", 0),
        )
        assertReducerIntegrity(expected, input)
    }

    @Test
    fun addEndingEmptyRowToState() {
        val input = listOf(
            ShiftWorkRecord("a", 1),
            ShiftWorkRecord("b", 1),
            ShiftWorkRecord("c", 1),
        )
        val expected = listOf(
            ShiftWorkRecord("a", 1),
            ShiftWorkRecord("b", 1),
            ShiftWorkRecord("c", 1),
            ShiftWorkRecord("", 0),
        )
        assertReducerIntegrity(expected, input)
    }

    private fun assertReducerIntegrity(
        expected: List<ShiftWorkRecord>, input: List<ShiftWorkRecord>,
    ) {
        val actual = input.toMutableList()
        assertTrue(trimEmptyRows(actual)) // changes the state
        assertEquals(expected, actual)
        assertFalse(trimEmptyRows(actual)) // doesn't change the state
    }
}
