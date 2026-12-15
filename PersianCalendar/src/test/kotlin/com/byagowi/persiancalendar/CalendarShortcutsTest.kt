package com.byagowi.persiancalendar

import androidx.compose.ui.input.key.Key
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.ui.calendar.keyboardDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CalendarShortcutsTest {
    private val calendar = Calendar.GREGORIAN
    private val day = Jdn(calendar, 2024, 1, 31)

    @Test
    fun arrowsFollowTheGridDirection() {
        assertEquals(day + 1, keyboardDay(Key.DirectionLeft, true, day, calendar))
        assertEquals(day - 1, keyboardDay(Key.DirectionLeft, false, day, calendar))
        assertEquals(day + 7, keyboardDay(Key.DirectionDown, true, day, calendar))
        assertNull(keyboardDay(Key.Tab, true, day, calendar))
    }

    @Test
    fun pagingClampsTheDayAndCrossesYearBoundaries() {
        assertEquals(Jdn(calendar, 2024, 2, 29), keyboardDay(Key.PageDown, true, day, calendar))
        assertEquals(Jdn(calendar, 2023, 12, 31), keyboardDay(Key.PageUp, false, day, calendar))
    }
}
