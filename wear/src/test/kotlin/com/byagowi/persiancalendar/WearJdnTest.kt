package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Jdn
import io.github.persiancalendar.calendar.CivilDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WearJdnTest {
    @Test
    fun weekdayLabelsFollowCalendarColumns() {
        val names = arrayOf("", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").inCalendarOrder()
        assertEquals(listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri"), names)
        assertEquals("Thu", names[Jdn(CivilDate(2025, 12, 18)).weekDay.ordinal])
    }

    @Test
    fun `test today returns valid Jdn`() {
        val today = Jdn.today()
        val civilDate = today.toCivilDate()

        assertTrue(civilDate.year in 2000..2100)
        assertTrue(civilDate.month in 1..12)
        assertTrue(civilDate.dayOfMonth in 1..31)
    }
}
