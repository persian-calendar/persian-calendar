package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.ui.calendar.dayInWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeekNavigationTest {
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
