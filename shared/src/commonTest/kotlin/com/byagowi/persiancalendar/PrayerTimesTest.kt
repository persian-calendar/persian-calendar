package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.utils.nextPrayerToday
import com.byagowi.persiancalendar.utils.prayerTimesAt
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PrayerTimesTest {
    @Test
    fun nextPrayerUsesOnlyVisibleTimesAndStopsAtTheLastOne() {
        val method = CalculationMethod.Tehran
        val times =
            Jdn(Calendar.GREGORIAN, 2027, 1, 1).prayerTimesAt(
                method, 3.5, Coordinates(35.6892, 51.389, 0.0), false, HighLatitudesMethod.NightMiddle, method.defaultMidnight,
            )
        val compact = PrayTime.allTimes(true).filter { it.isAlwaysShown(true) }
        assertEquals(PrayTime.DHUHR, times.nextPrayerToday(compact, times.fajr))
        assertEquals(PrayTime.SUNRISE, times.nextPrayerToday(PrayTime.allTimes(true), times.fajr))
        assertEquals(null, times.nextPrayerToday(compact, times.maghrib))
        assertFalse(PrayTime.SUNSET in PrayTime.allTimes(false))
    }
}
