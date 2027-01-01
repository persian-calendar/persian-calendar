package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.utils.nextPrayerToday
import com.byagowi.persiancalendar.utils.upcomingPrayer
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.PrayTimes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpcomingPrayerTest {
    private fun times(day: Int, latitude: Double) =
        PrayTimes(
            CalculationMethod.MWL, 2026, 6, day, 0.0, Coordinates(latitude, 0.0, 0.0),
            AsrMethod.Standard, HighLatitudesMethod.NightMiddle,
        )

    @Test
    fun `after the last prayer use the next day's actual fajr`() {
        val today = times(1, 35.0)
        val tomorrow = times(2, 35.0)
        val late = Clock(23.99)
        assertNull(today.nextPrayerToday(PrayTime.athans, late))
        val next = assertNotNull(today.upcomingPrayer(PrayTime.athans, late) { tomorrow })
        assertTrue(next.tomorrow)
        assertEquals(PrayTime.FAJR, next.prayer)
        assertNotEquals(today.fajr, tomorrow.fajr)
        assertEquals(Clock(tomorrow.fajr), next.time)
    }

    @Test
    fun `unavailable polar times never displace a valid noon`() {
        val polar = times(21, 80.0)
        assertTrue(polar.sunrise.isNaN())
        val sunrise = listOf(PrayTime.SUNRISE)
        assertNull(polar.upcomingPrayer(sunrise, Clock(0.0)) { polar })
        val next = polar.nextPrayerToday(sunrise + PrayTime.DHUHR, Clock(0.0))
        assertEquals(PrayTime.DHUHR, next)
    }
}
