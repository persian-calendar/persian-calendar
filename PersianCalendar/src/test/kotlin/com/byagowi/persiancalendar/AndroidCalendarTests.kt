package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.calculateDatePartsDifference
import com.byagowi.persiancalendar.utils.formatDate
import com.byagowi.persiancalendar.utils.toGregorianCalendar
import com.byagowi.persiancalendar.utils.toLinearDate
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.calendar.PersianDate
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class AndroidCalendarTests {
    @Test
    fun `calendar zone determines the date near midnight`() {
        val instant = Date(22 * 60 * 60 * 1000L)
        val utc = instant.toGregorianCalendar(TimeZone.getTimeZone("UTC"))
        val tehran = instant.toGregorianCalendar(TimeZone.getTimeZone(IRAN_TIMEZONE_ID))
        assertEquals(1, utc[GregorianCalendar.DAY_OF_MONTH])
        assertEquals(2, tehran[GregorianCalendar.DAY_OF_MONTH])
        assertEquals(utc.timeInMillis, tehran.timeInMillis)
    }

    @Test
    fun `test date parts difference`() {
        listOf(
            intArrayOf(1363, 3, 19, 1400, 11, 15, 37, 7, 27),
            intArrayOf(1400, 6, 31, 1400, 8, 1, 0, 1, 1),
            intArrayOf(1363, 11, 15, 1400, 11, 15, 37, 0, 0),
            intArrayOf(1363, 11, 14, 1400, 11, 15, 37, 0, 1),
            intArrayOf(1363, 11, 16, 1400, 11, 15, 36, 11, 29),
            intArrayOf(1400, 7, 15, 1400, 11, 15, 0, 4, 0),
            intArrayOf(1400, 8, 15, 1400, 11, 15, 0, 3, 0),
            intArrayOf(1400, 9, 15, 1400, 11, 15, 0, 2, 0),
            intArrayOf(1400, 10, 15, 1400, 11, 15, 0, 1, 0),
            // Adopted from https://www.ssu.ac.ir/cms/fileadmin/user_upload/Moavenatha/MBehdashti/Gostaresh/pdf/amar/dastor/Mohasebe-Sen.pdf
            // Except we don't have the same result
            intArrayOf(1360, 5, 20, 1379, 6, 10, 19, 0, 21),
            intArrayOf(1360, 5, 20, 1379, 6, 10, 19, 0, 21),
            intArrayOf(1360, 5, 20, 1360, 6, 10, 0, 0, 21),
        ).forEach { row ->
            val lower = PersianDate(row[0], row[1], row[2])
            val higher = PersianDate(row[3], row[4], row[5])
            val [y, m, d] = calculateDatePartsDifference(lower, higher, Calendar.SHAMSI)
            assertEquals(row[8], d)
            assertEquals(row[7], m)
            assertEquals(row[6], y)
        }
    }

    @Test
    fun numericDatesUseTheSelectedOrderWithoutChangingOtherFormatters() {
        val date = CivilDate(2024, 2, 9)
        val us = CalendarText(Language.EN_US, Numeral.ARABIC)
        assertEquals("2024-02-09", us.copy(iso8601DateFormat = true).toLinearDate(date))
        assertEquals("2/9/2024", us.toLinearDate(date))
    }

    @Test
    fun historicalDateUsesLocalizedMonthNames() {
        val text = CalendarText()
        run {
            // https://commons.wikimedia.org/wiki/File:Moz_4_293.pdf
            // FIXME: Change this to 6 when calendar dependency covers the year
            val jdn = Jdn(IslamicDate(1341, 11, 7))
            assertEquals(jdn.weekDay, WeekDay.FRIDAY)
            val persianDate = jdn.toPersianDate()
            assertEquals(
                "۳۲ جوزا ۱۳۰۲",
                text.formatDate(persianDate),
            )
        }
    }
}
