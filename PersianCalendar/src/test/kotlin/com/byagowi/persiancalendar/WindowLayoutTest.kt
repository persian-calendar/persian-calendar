package com.byagowi.persiancalendar

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.ui.utils.useCalendarPanes
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowLayoutTest {
    @Test
    fun compactWindowsStackTheCalendar() {
        assertFalse(DpSize(400.dp, 820.dp).useCalendarPanes)
        assertFalse(DpSize(540.dp, 390.dp).useCalendarPanes)
        assertFalse(DpSize(679.dp, 390.dp).useCalendarPanes)
        assertFalse(DpSize(720.dp, 960.dp).useCalendarPanes)
    }

    @Test
    fun landscapePhonesCanSplit() {
        assertTrue(DpSize(680.dp, 390.dp).useCalendarPanes)
    }

    @Test
    fun expandedWindowsHaveRoomForBothPanes() {
        for (size in listOf(DpSize(840.dp, 1100.dp), DpSize(1280.dp, 800.dp))) {
            assertTrue(size.useCalendarPanes)
        }
    }
}
