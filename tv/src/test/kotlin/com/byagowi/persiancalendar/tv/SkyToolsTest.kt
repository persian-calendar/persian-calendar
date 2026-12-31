package com.byagowi.persiancalendar.tv

import android.hardware.Sensor
import android.view.Surface
import androidx.compose.ui.input.key.Key
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.kaabaLocation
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
        val fromTehran = EarthPosition(35.6892, 51.389).toEarthHeading(kaabaLocation)
        assertEquals(218.4f, fromTehran.heading, .1f)
        assertEquals(1944L, fromTehran.km)
    }

    @Test
    fun compassRequiresAnAbsoluteHeadingButLevelDoesNot() {
        val accelerometer = Sensor.TYPE_ACCELEROMETER
        val magnetometer = Sensor.TYPE_MAGNETIC_FIELD
        val rotation = Sensor.TYPE_ROTATION_VECTOR
        fun types(level: Boolean, vararg hardware: Int) = sensorTypes(level) { it in hardware }
        assertEquals(emptyList<Int>(), types(true))
        assertEquals(emptyList<Int>(), types(false))
        assertEquals(emptyList<Int>(), types(false, accelerometer, Sensor.TYPE_GAME_ROTATION_VECTOR))
        assertEquals(emptyList<Int>(), types(false, magnetometer))
        assertEquals(listOf(accelerometer), types(true, accelerometer))
        assertEquals(listOf(accelerometer, magnetometer), types(false, accelerometer, magnetometer))
        assertEquals(listOf(rotation), types(false, rotation, accelerometer, magnetometer))
        assertEquals(listOf(rotation), types(true, rotation))
    }

    @Test
    fun levelAccountsForDisplayRotationAndAnUprightMount() {
        assertEquals(0f, screenTilt(0f, 9.81f, 0f, Surface.ROTATION_0).x, .001f)
        assertEquals(30f, screenTilt(0f, 8.5f, 4.9f, Surface.ROTATION_0).y, .1f)
        assertEquals(-30f, screenTilt(8.5f, 0f, -4.9f, Surface.ROTATION_0).x, .1f)
        val tilt = screenTilt(1f, 9.81f, 0f, Surface.ROTATION_0)
        assertEquals(5.82f, tilt.x, .01f)
        assertEquals(0f, tilt.y, .01f)
        assertEquals(tilt, screenTilt(-9.81f, 1f, 0f, Surface.ROTATION_90))
        assertEquals(tilt, screenTilt(9.81f, -1f, 0f, Surface.ROTATION_270))
        assertEquals(tilt, screenTilt(-1f, -9.81f, 0f, Surface.ROTATION_180))
    }
}
