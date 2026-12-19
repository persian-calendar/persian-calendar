package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.ui.calendar.WeekPagerDates
import com.byagowi.persiancalendar.ui.calendar.dayInWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeekNavigationTest {
    @Test
    fun `saved page indices survive midnight and today can move to a new week`() {
        val anchor = Jdn(2460000L)
        val tomorrow = anchor + 1
        val pages = WeekPagerDates(anchor, tomorrow.weekDay)
        val restored = WeekPagerDates(anchor, tomorrow.weekDay)
        assertEquals(pages.weekPage(anchor) + 1, restored.weekPage(tomorrow))
        assertEquals(pages.dayPage(anchor) + 1, restored.dayPage(tomorrow))
        for (offset in -14..14) {
            val selected = anchor + offset
            assertEquals(selected, restored.day(pages.dayPage(selected)))
            val start = restored.weekStartDate(pages.weekPage(selected))
            assertTrue(selected - start in 0..<7)
        }
    }

    @Test
    fun `every selected weekday stays inside the destination week for every week start`() {
        repeat(7) { offset ->
            val start = Jdn(2460000L) + offset
            WeekDay.entries.forEach { weekday ->
                val destination = start.dayInWeek(weekday)
                assertTrue(destination - start in 0..<7)
                assertEquals(weekday, destination.weekDay)
            }
        }
    }
}
