package com.byagowi.persiancalendar.tv

import androidx.compose.ui.input.key.Key
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.ui.astronomy.planetaryHours
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.PrayTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun mapCrossesTheDateLineButStopsAtPoles() {
        val north = EarthPosition(89.0, 179.0)
        val south = EarthPosition(-89.0, -179.0)
        assertEquals(EarthPosition(90.0, 179.0), north.move(Key.DirectionUp, 1))
        assertEquals(EarthPosition(-90.0, -179.0), south.move(Key.DirectionDown, 1))
        assertEquals(EarthPosition(89.0, -179.0), north.move(Key.DirectionRight, 4))
        assertEquals(EarthPosition(-89.0, 179.0), south.move(Key.DirectionLeft, 4))
        assertNull(north.move(Key.DirectionCenter, 1))
        assertNull(north.move(Key.Back, 1))
    }

    @Test
    fun qiblaNeedsOnlyTheMapPosition() {
        val fromTehran = EarthPosition(35.6892, 51.389).toEarthHeading(kaaba)
        assertEquals(218.4f, fromTehran.heading, .1f)
        assertEquals(1944L, fromTehran.km)
    }
}
