package com.byagowi.persiancalendar.tv

import com.byagowi.persiancalendar.entities.Jdn
import io.github.persiancalendar.calendar.CivilDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

class ConverterTest {
    @Test
    fun calculatorAcceptsLocalizedDigitsAndRemoteOperators() {
        assertEquals("12", calculate("۲٫۵ × (٣ + ١) + ۶ ÷ ۳"))
        assertEquals("-7", calculate("۲ − ۳^۲"))
        assertEquals("0d 1h 30m 0s", calculate("1h + 30m")?.lineSequence()?.first())
        assertNull(calculate("۱ + ("))
    }

    @Test
    fun dateChangePreservesLocalClockAcrossDaylightSaving() {
        val zone = TimeZone.getTimeZone("America/New_York")
        val start =
            GregorianCalendar(zone)
                .apply {
                    clear()
                    set(2024, Calendar.MARCH, 9, 8, 45)
                }.timeInMillis
        val day = Jdn(CivilDate(2024, 3, 10))
        val next = changeZoneDate(start, zone, day)
        assertEquals(23 * 3_600_000L, next - start)
        assertEquals(day, dayInZone(next, zone))
        assertEquals(day + 1, dayInZone(next, TimeZone.getTimeZone("Pacific/Auckland")))
    }
}
