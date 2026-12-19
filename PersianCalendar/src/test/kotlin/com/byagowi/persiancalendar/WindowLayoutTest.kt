package com.byagowi.persiancalendar

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.ui.calendar.calendarpager.homeCalendarPagerSize
import com.byagowi.persiancalendar.ui.utils.useCalendarPanes
import com.byagowi.persiancalendar.ui.utils.usePersistentRail
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowLayoutTest {
    @Test
    fun pagerLeavesSpaceForDetailsAndSystemBars() {
        val compact = homeCalendarPagerSize(false, 540.dp, 300.dp, 24.dp)
        assertEquals(540.dp, compact.width)
        assertTrue(compact.height < 200.dp)
        val phone = homeCalendarPagerSize(false, 400.dp, 730.dp, 24.dp)
        assertEquals(DpSize(400.dp, 365.dp), phone)
        val wide = homeCalendarPagerSize(true, 1280.dp, 480.dp, 24.dp)
        assertEquals(DpSize(560.dp, 456.dp), wide)
    }

    @Test
    fun compactWindowsStackTheCalendar() {
        assertFalse(DpSize(400.dp, 820.dp).useCalendarPanes)
        assertFalse(DpSize(540.dp, 390.dp).useCalendarPanes)
        assertFalse(DpSize(679.dp, 390.dp).useCalendarPanes)
        assertFalse(DpSize(720.dp, 960.dp).useCalendarPanes)
    }

    @Test
    fun landscapePhonesCanSplitWithoutReservingRailSpace() {
        assertTrue(DpSize(680.dp, 390.dp).useCalendarPanes)
        assertFalse(DpSize(900.dp, 390.dp).usePersistentRail)
        assertFalse(DpSize(839.dp, 600.dp).usePersistentRail)
    }

    @Test
    fun expandedWindowsHaveRoomForBothPanesAndNavigation() {
        for (size in listOf(DpSize(840.dp, 1100.dp), DpSize(1280.dp, 800.dp))) {
            assertTrue(size.useCalendarPanes)
            assertTrue(size.usePersistentRail)
        }
    }
}
