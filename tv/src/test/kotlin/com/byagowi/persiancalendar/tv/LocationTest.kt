package com.byagowi.persiancalendar.tv

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LocationTest {
    @Test
    fun manualCoordinatesAcceptPersianAndArabicNumbers() {
        assertEquals(-35.25, parseCoordinate("  −۳۵٫۲۵  "))
        assertEquals(51.5, parseCoordinate("٥١,٥"))
        assertNull(parseCoordinate("۱۲٫۳٫۴"))
        assertNull(parseCoordinate(" "))
        assertNotNull(validCoordinates(-90.0, 180.0))
        assertNull(validCoordinates(null, 0.0))
        assertNull(validCoordinates(90.1, 0.0))
        assertNull(validCoordinates(0.0, -180.1))
        assertNull(validCoordinates(Double.NaN, Double.POSITIVE_INFINITY))
    }

    @Test
    fun localMidnightUsesTheSelectedZoneEvenBeforeTheEpoch() {
        val epoch = Jdn(Calendar.GREGORIAN, 1970, 1, 1)
        val tehran = TimeZone.getTimeZone(gmtOffset(210))
        assertEquals("GMT+03:30", tehran.id)
        assertEquals("GMT-00:30", gmtOffset(-30))
        assertEquals(epoch - 1, dayInZone(-210 * 60_000L - 1, tehran))
        assertEquals(epoch, dayInZone(-210 * 60_000L, tehran))
        assertEquals(epoch + 1, dayInZone(20 * 3_600_000L + 30 * 60_000, tehran))
    }
}
