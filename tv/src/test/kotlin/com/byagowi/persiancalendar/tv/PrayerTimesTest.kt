package com.byagowi.persiancalendar.tv

import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.PrayTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

class PrayerTimesTest {
    private fun times(day: Int, latitude: Double = 35.6892) =
        PrayTimes(
            CalculationMethod.Tehran, 2026, 6, day, 3.5, Coordinates(latitude, 51.389, 0.0),
            AsrMethod.Standard, HighLatitudesMethod.None,
        )

    @Test
    fun nextAlertSkipsPastAndDisabledPrayers() {
        val today = times(21)
        val tomorrow = times(22)
        val days = sequenceOf(0L to today, 86_400_000L to tomorrow)
        val dawn = setOf(Prayer.Fajr.name)
        assertNull(nextPrayer(-1L, emptySet(), days))
        assertNull(nextPrayer(-1L, setOf(Prayer.Sunrise.name), days))
        val first = requireNotNull(prayerMillis(0L, today.fajr))
        assertEquals(PrayerMoment(listOf(Prayer.Fajr), first), nextPrayer(first - 1, dawn, days))
        val second = requireNotNull(prayerMillis(86_400_000L, tomorrow.fajr))
        assertEquals(PrayerMoment(listOf(Prayer.Fajr), second), nextPrayer(first, dawn, days))
        assertEquals(Prayer.Asr, nextPrayer(0L, setOf(Prayer.Isha.name, Prayer.Asr.name), days)?.prayers?.single())
    }

    @Test
    fun coincidentHighLatitudePrayersShareTheAlert() {
        val times =
            PrayTimes(
                CalculationMethod.Tehran, 2026, 6, 21, 2.0, Coordinates(60.0, 18.0, 0.0),
                AsrMethod.Standard, HighLatitudesMethod.NightMiddle,
            )
        val enabled = setOf(Prayer.Fajr.name, Prayer.Isha.name)
        val due = nextPrayer(-86_400_000L, enabled, sequenceOf(0L to times))
        assertEquals(listOf(Prayer.Fajr, Prayer.Isha), due?.prayers)
    }

    @Test
    fun missingPolarDawnDoesNotScheduleMidnight() {
        val times = times(21, latitude = 80.0)
        assertNull(prayerMillis(0L, times.fajr))
        assertNull(nextPrayer(-86_400_000L, setOf(Prayer.Fajr.name), sequenceOf(0L to times)))
    }

    @Test
    fun scheduleUsesCalculationOffsetOnClockChangeDay() {
        val clock =
            GregorianCalendar(TimeZone.getTimeZone("America/New_York")).apply {
                clear()
                set(2024, Calendar.MARCH, 10, 12, 0)
            }
        clock.timeInMillis = requireNotNull(prayerMillis(clock.timeInMillis, 6.25))
        assertEquals(6, clock[Calendar.HOUR_OF_DAY])
        assertEquals(15, clock[Calendar.MINUTE])
    }
}
