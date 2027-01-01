package com.byagowi.persiancalendar

import androidx.collection.IntIntPair
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.calculatePrayTimes
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class PrayTimeTests {
    @Test
    fun clockFormattingUsesTheSuppliedLanguageAndHourCycle() {
        val text = CalendarText(Language.EN_US, Numeral.ARABIC, clockIn24 = false, am = "AM", pm = "PM")
        assertEquals("12:00 AM", Clock.zero.toFormattedString(text))
        assertEquals("12:00 PM", Clock(12.0).toFormattedString(text))
        assertEquals("PM 1:30", Clock(13.5).toFormattedString(text.copy(language = Language.ZH_CN)))
        assertEquals("13:30", Clock(13.5).toFormattedString(text.copy(clockIn24 = true)))
    }

    @Test
    fun unavailableSunrise() {
        assertEquals(EN_DASH, Clock(Double.NaN).toFormattedString(CalendarText()))
    }

    @Test
    fun `smoke test different calculation methods`() {
        CalculationMethod.entries.forEach { method ->
            Coordinates(43.0, -80.0, 0.0).calculatePrayTimes(
                createCalendar("GMT-4:00", 2018, 9, 5),
                method,
                AsrMethod.Standard,
                HighLatitudesMethod.NightMiddle,
                method.defaultMidnight,
            )
        }
    }

    @Test
    fun `pray times calculations correctness`() {
        // https://praytimes.org/code/v2/js/examples/monthly.htm
        var prayTimes =
            Coordinates(43.0, -80.0, 0.0).calculatePrayTimes(
                createCalendar("GMT-4:00", 2018, 9, 5),
                CalculationMethod.MWL,
                AsrMethod.Standard,
                HighLatitudesMethod.NightMiddle,
                CalculationMethod.MWL.defaultMidnight,
            )

        assertEquals(IntIntPair(5, 9), Clock(prayTimes.fajr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(6, 48), Clock(prayTimes.sunrise).toHoursAndMinutesPair())
        assertEquals(IntIntPair(13, 18), Clock(prayTimes.dhuhr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(16, 57), Clock(prayTimes.asr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(19, 47), Clock(prayTimes.maghrib).toHoursAndMinutesPair())
        assertEquals(IntIntPair(21, 21), Clock(prayTimes.isha).toHoursAndMinutesPair())

        prayTimes =
            Coordinates(43.0, -80.0, 0.0).calculatePrayTimes(
                createCalendar("GMT-4:00", 2018, 9, 5),
                CalculationMethod.ISNA,
                AsrMethod.Standard,
                HighLatitudesMethod.NightMiddle,
                CalculationMethod.ISNA.defaultMidnight,
            )
        assertEquals(IntIntPair(5, 27), Clock(prayTimes.fajr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(6, 48), Clock(prayTimes.sunrise).toHoursAndMinutesPair())
        assertEquals(IntIntPair(13, 18), Clock(prayTimes.dhuhr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(16, 57), Clock(prayTimes.asr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(19, 47), Clock(prayTimes.maghrib).toHoursAndMinutesPair())
        assertEquals(IntIntPair(21, 8), Clock(prayTimes.isha).toHoursAndMinutesPair())

        prayTimes =
            Coordinates(43.0, -80.0, 0.0).calculatePrayTimes(
                createCalendar("GMT-4:00", 2018, 9, 5),
                CalculationMethod.Egypt,
                AsrMethod.Hanafi,
                HighLatitudesMethod.NightMiddle,
                CalculationMethod.Egypt.defaultMidnight,
            )
        assertEquals(IntIntPair(4, 59), Clock(prayTimes.fajr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(6, 48), Clock(prayTimes.sunrise).toHoursAndMinutesPair())
        assertEquals(IntIntPair(13, 18), Clock(prayTimes.dhuhr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(17, 53), Clock(prayTimes.asr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(19, 47), Clock(prayTimes.maghrib).toHoursAndMinutesPair())
        assertEquals(IntIntPair(21, 24), Clock(prayTimes.isha).toHoursAndMinutesPair())

        prayTimes =
            Coordinates(43.0, -80.0, 0.0).calculatePrayTimes(
                createCalendar("GMT-4:00", 2018, 9, 5),
                CalculationMethod.Makkah,
                AsrMethod.Standard,
                HighLatitudesMethod.NightMiddle,
                CalculationMethod.Makkah.defaultMidnight,
            )
        assertEquals(IntIntPair(5, 6), Clock(prayTimes.fajr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(6, 48), Clock(prayTimes.sunrise).toHoursAndMinutesPair())
        assertEquals(IntIntPair(13, 18), Clock(prayTimes.dhuhr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(16, 57), Clock(prayTimes.asr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(19, 47), Clock(prayTimes.maghrib).toHoursAndMinutesPair())
        assertEquals(IntIntPair(21, 17), Clock(prayTimes.isha).toHoursAndMinutesPair())

        prayTimes =
            Coordinates(43.0, -80.0, 0.0).calculatePrayTimes(
                createCalendar("GMT-4:00", 2018, 9, 5),
                CalculationMethod.Karachi,
                AsrMethod.Standard,
                HighLatitudesMethod.NightMiddle,
                CalculationMethod.Karachi.defaultMidnight,
            )
        assertEquals(IntIntPair(5, 9), Clock(prayTimes.fajr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(6, 48), Clock(prayTimes.sunrise).toHoursAndMinutesPair())
        assertEquals(IntIntPair(13, 18), Clock(prayTimes.dhuhr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(16, 57), Clock(prayTimes.asr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(19, 47), Clock(prayTimes.maghrib).toHoursAndMinutesPair())
        assertEquals(IntIntPair(21, 27), Clock(prayTimes.isha).toHoursAndMinutesPair())

        prayTimes =
            Coordinates(43.0, -80.0, 0.0).calculatePrayTimes(
                createCalendar("GMT-4:00", 2018, 9, 5),
                CalculationMethod.Jafari,
                AsrMethod.Standard,
                HighLatitudesMethod.NightMiddle,
                CalculationMethod.Jafari.defaultMidnight,
            )
        assertEquals(IntIntPair(5, 21), Clock(prayTimes.fajr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(6, 48), Clock(prayTimes.sunrise).toHoursAndMinutesPair())
        assertEquals(IntIntPair(13, 18), Clock(prayTimes.dhuhr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(16, 57), Clock(prayTimes.asr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(20, 5), Clock(prayTimes.maghrib).toHoursAndMinutesPair())
        assertEquals(IntIntPair(21, 2), Clock(prayTimes.isha).toHoursAndMinutesPair())

        prayTimes =
            Coordinates(43.0, -80.0, 0.0).calculatePrayTimes(
                createCalendar("GMT-4:00", 2018, 9, 5),
                CalculationMethod.Tehran,
                AsrMethod.Standard,
                HighLatitudesMethod.NightMiddle,
                CalculationMethod.Tehran.defaultMidnight,
            )
        assertEquals(IntIntPair(5, 10), Clock(prayTimes.fajr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(6, 48), Clock(prayTimes.sunrise).toHoursAndMinutesPair())
        assertEquals(IntIntPair(13, 18), Clock(prayTimes.dhuhr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(16, 57), Clock(prayTimes.asr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(20, 8), Clock(prayTimes.maghrib).toHoursAndMinutesPair())
        assertEquals(IntIntPair(21, 2), Clock(prayTimes.isha).toHoursAndMinutesPair())

        prayTimes =
            Coordinates(3.147778, 101.695278, 0.0).calculatePrayTimes(
                createCalendar("GMT+8:00", 2019, 6, 9),
                CalculationMethod.Tehran,
                AsrMethod.Standard,
                HighLatitudesMethod.NightMiddle,
                CalculationMethod.Tehran.defaultMidnight,
            )
        assertEquals(IntIntPair(5, 49), Clock(prayTimes.fajr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(7, 3), Clock(prayTimes.sunrise).toHoursAndMinutesPair())
        assertEquals(IntIntPair(13, 12), Clock(prayTimes.dhuhr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(16, 38), Clock(prayTimes.asr).toHoursAndMinutesPair())
        assertEquals(IntIntPair(19, 37), Clock(prayTimes.maghrib).toHoursAndMinutesPair())
        assertEquals(IntIntPair(20, 18), Clock(prayTimes.isha).toHoursAndMinutesPair())
    }

    private fun createCalendar(
        timeZone: String, year: Int, month: Int, dayOfMonth: Int,
    ): GregorianCalendar {
        return GregorianCalendar(TimeZone.getTimeZone(timeZone)).apply {
            set(year, month - 1, dayOfMonth, 0, 0)
        }
    }
}
