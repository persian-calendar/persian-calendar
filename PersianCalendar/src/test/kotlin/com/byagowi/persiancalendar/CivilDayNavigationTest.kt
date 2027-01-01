package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.utils.millisOn
import com.byagowi.persiancalendar.utils.toCivilDate
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours

class CivilDayNavigationTest {
    @Test
    fun `day jumps preserve the wall clock in both directions across DST`() {
        fun checkDay(month: Int, day: Int, hour: Int, elapsedHours: Int) {
            val calendar =
                GregorianCalendar(TimeZone.getTimeZone("America/New_York")).apply {
                    clear()
                    set(2026, month - 1, day, hour, 30)
                }
            val start = calendar.timeInMillis
            val date = Jdn(calendar.toCivilDate())
            calendar.timeInMillis = calendar.millisOn(date + 1)
            assertEquals(start + elapsedHours.hours.inWholeMilliseconds, calendar.timeInMillis)
            assertEquals(date + 1, Jdn(calendar.toCivilDate()))
            assertEquals(start, calendar.millisOn(date))
        }
        checkDay(3, 7, 23, 23)
        checkDay(11, 1, 0, 25)
    }
}
