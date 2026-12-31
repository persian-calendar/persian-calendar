package com.byagowi.persiancalendar.web

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopTest {
    @Test
    fun desktopFollowsSystemUnlessOverridden() {
        val state = CalendarState()
        assertEquals(getItem("theme") ?: "system", state.theme)
        state.theme = "system"
        state.systemDark = true
        assertTrue(state.dark)
        state.systemDark = false
        assertFalse(state.dark)
        state.theme = "dark"
        assertTrue(state.dark)
        state.theme = "light"
        state.systemDark = true
        assertFalse(state.dark)
    }

    @Test
    fun shortcutsRespectSearchAndCalendarDirection() {
        val state = CalendarState()
        val day = state.selected
        fun press(key: String, command: Boolean = false) = state.shortcut(key, command, modified = false)
        assertTrue(press("f", command = true))
        assertTrue(state.searching)
        assertFalse(press("ArrowLeft"))
        assertEquals(day, state.selected)
        assertTrue(press("Escape"))
        assertFalse(state.searching)
        assertTrue(press("ArrowLeft"))
        assertEquals(day + if (state.rtl) 1 else -1, state.selected)
        assertTrue(press("y"))
        assertEquals(CalendarView.YearView, state.calendarPage)
        assertTrue(press("Escape"))
        assertEquals(null, state.calendarPage)
    }
}
