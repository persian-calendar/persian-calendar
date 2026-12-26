package com.byagowi.persiancalendar.tv

import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.ui.astronomy.planetaryHours
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.PrayTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyToolsTest {
    @Test
    fun planetaryHoursRunForwardAcrossMidnightInReykjavik() {
        val day = Jdn(CivilDate(2026, 6, 21))
        for (hour in listOf(1.0, 12.0, 23.0)) {
            val rows = planetaryHours(day, hour, true) {
                val (year, month, date) = it.toCivilDate()
                PrayTimes(
                    CalculationMethod.Tehran, year, month, date, .0, Coordinates(64.1466, -21.9426, .0),
                    AsrMethod.Standard, HighLatitudesMethod.None,
                )
            }.withOvernightSunset(hour, true)
            assertEquals(24, rows.size)
            assertTrue(rows.all { (it.to - it.from).mod(24.0) in .01..2.0 })
            assertEquals(hour != 1.0, rows.single { it.upcoming }.isDay)
        }
    }
}
