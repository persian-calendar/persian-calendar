package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.ui.calendar.calendarpager.pageForMonthsDistance
import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarPagerTest {
    @Test
    fun monthPagesStayInBoundsForDistantLaunchDates() {
        assertEquals(0, pageForMonthsDistance(2501))
        assertEquals(0, pageForMonthsDistance(2500))
        assertEquals(2500, pageForMonthsDistance(0))
        assertEquals(4999, pageForMonthsDistance(-2499))
        assertEquals(4999, pageForMonthsDistance(-2500))
    }
}
