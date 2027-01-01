package com.byagowi.persiancalendar.app

import androidx.compose.ui.geometry.Offset
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.isHolidayFor
import com.byagowi.persiancalendar.entities.orderedOtherCalendars
import com.byagowi.persiancalendar.entities.yearForAnnualEvent
import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.ui.astronomy.zodiacAngleDelta
import com.byagowi.persiancalendar.ui.calendar.daylightProgress
import com.byagowi.persiancalendar.ui.converter.timeZoneLabel
import com.byagowi.persiancalendar.ui.converter.timeZonesNeedReset
import com.byagowi.persiancalendar.ui.level.LevelFeedback
import com.byagowi.persiancalendar.ui.level.LevelTilt
import com.byagowi.persiancalendar.ui.map.drawWrappedBody
import com.byagowi.persiancalendar.ui.map.forEachNightPixel
import com.byagowi.persiancalendar.ui.map.globePitch
import com.byagowi.persiancalendar.ui.map.worldMapWidth
import com.byagowi.persiancalendar.utils.prayerHourLabel
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedLogicTest {
    @Test
    fun changingSecondaryCalendarKeepsTheRemainingOrder() {
        val calendars = listOf(Calendar.SHAMSI, Calendar.GREGORIAN, Calendar.ISLAMIC, Calendar.NEPALI)
        val others = calendars.orderedOtherCalendars(Calendar.ISLAMIC)
        assertEquals(listOf(Calendar.ISLAMIC, Calendar.GREGORIAN, Calendar.NEPALI), others)
    }

    @Test
    fun annualEventsRollOverOnlyAfterTheirMonth() {
        val selected = Calendar.SHAMSI.createDate(1403, 6, 20)
        assertEquals(1404, selected.yearForAnnualEvent(5))
        assertEquals(1403, selected.yearForAnnualEvent(6))
        assertEquals(1403, selected.yearForAnnualEvent(7))
    }

    @Test
    fun holidaySelectionsAreIndependent() {
        fun holiday(source: EventSource, isHoliday: Boolean = true) =
            CalendarRecord("", source, isHoliday, 1, 1, emptyMap())

        assertTrue(holiday(EventSource.Iran).isHolidayFor(true, false))
        assertFalse(holiday(EventSource.Afghanistan).isHolidayFor(true, false))
        assertFalse(holiday(EventSource.Iran).isHolidayFor(false, true))
        assertTrue(holiday(EventSource.Afghanistan).isHolidayFor(false, true))
        assertTrue(holiday(EventSource.Nepal).isHolidayFor(false, false))
        assertFalse(holiday(EventSource.Iran, false).isHolidayFor(true, true))
    }

    @Test
    fun timeZoneResetAllowsOneMinuteOfClockDrift() {
        assertFalse(timeZonesNeedReset(0, 60000, false))
        assertTrue(timeZonesNeedReset(0, 60001, false))
        assertTrue(timeZonesNeedReset(60001, 0, false))
        assertTrue(timeZonesNeedReset(0, 0, true))
    }

    @Test
    fun levelFeedbackRequiresANewEntryAfterTwoQuietSeconds() {
        val feedback = LevelFeedback()
        assertTrue(feedback.shouldVibrate(true, 0))
        assertFalse(feedback.shouldVibrate(true, 3000))
        assertFalse(feedback.shouldVibrate(false, 3001))
        assertTrue(feedback.shouldVibrate(true, 3002))
        assertFalse(feedback.shouldVibrate(false, 3003))
        assertFalse(feedback.shouldVibrate(true, 5002))
        assertFalse(feedback.shouldVibrate(false, 5003))
        assertFalse(feedback.shouldVibrate(true, 5004))
    }

    @Test
    fun daylightTracksTheHorizonAndHandlesMissingSunrise() {
        assertEquals(.17f, daylightProgress(6.0, 6.0, 18.0))
        assertEquals(.5f, daylightProgress(12.0, 6.0, 18.0))
        assertEquals(.83f, daylightProgress(18.0, 6.0, 18.0))
        assertEquals(0f, daylightProgress(12.0, Double.NaN, 18.0))
        assertEquals(0f, daylightProgress(12.0, 12.0, 12.0))
    }

    @Test
    fun bubbleStaysInsideTheCircleAndReversesOnOppositeEdges() {
        val diagonal = LevelTilt(44.0, 44.0, 0.0)
        assertTrue(kotlin.math.hypot(diagonal.x, diagonal.y) <= 1.0)
        assertEquals(-LevelTilt(10.0, 80.0, 0.0).x, LevelTilt(10.0, -80.0, 0.0).x)
        assertEquals(-LevelTilt(80.0, 0.0, 10.0).x, LevelTilt(-80.0, 0.0, 10.0).x)
        assertTrue(LevelTilt(0.0, .8, 0.0).isLevel)
        assertFalse(LevelTilt(0.0, .9, 0.0).isLevel)
    }

    @Test
    fun timeZoneLabelsIncludeSignedFractionalOffsets() {
        assertEquals("St Johns (-03:30)", timeZoneLabel("America/St_Johns", -210))
        assertEquals("Kathmandu (+05:45)", timeZoneLabel("Asia/Kathmandu", 345))
        assertEquals("UTC (+00:00)", timeZoneLabel("UTC", 0))
    }

    @Test
    fun utcDaysStartAtMidnightOnBothSidesOfTheEpoch() {
        val epoch = Jdn(Calendar.GREGORIAN, 1970, 1, 1)
        assertEquals(epoch - 1, Jdn.fromUtcMillis(-1L))
        assertEquals(epoch, Jdn.fromUtcMillis(0L))
        assertEquals(-86_400_000L, (epoch - 1).utcStart())
        assertEquals(86_400_000L, (epoch + 1).utcStart())
    }

    @Test
    fun prayerHoursRoundAndWrapAtMidnight() {
        assertEquals("—", prayerHourLabel(Double.NaN))
        assertEquals("0:00", prayerHourLabel(23.999))
        assertEquals("23:45", prayerHourLabel(-0.25))
        assertEquals("5:03", prayerHourLabel(5.05))
    }

    @Test
    fun monthNavigationClampsLeapDaysAndPreservesElapsedDaysAtTheCutover() {
        val calendar = Calendar.GREGORIAN
        assertEquals(Jdn(calendar, 2025, 2, 28), calendar.shiftMonth(Jdn(calendar, 2024, 2, 29), 12))
        assertEquals(Jdn(calendar, 1582, 10, 15), calendar.shiftMonth(Jdn(calendar, 1582, 9, 5), 1))
    }

    @Test
    fun globeIconsWrapOnlyWhenTheyCrossTheMapSeam() {
        fun centers(x: Float) =
            buildList {
                drawWrappedBody(Offset(x, 100f), 36f) { add(it) }
            }
        val width = worldMapWidth.toFloat()
        assertEquals(listOf(Offset(10f, 100f), Offset(width + 10f, 100f)), centers(10f))
        assertEquals(listOf(Offset(width - 10f, 100f), Offset(-10f, 100f)), centers(width - 10f))
        assertEquals(listOf(Offset(36f, 100f)), centers(36f))
    }

    @Test
    fun globeFollowsVerticalDragAndLimitsPitch() {
        val limit = PI.toFloat() / 3
        assertEquals(-.25f, globePitch(0f, .25f))
        assertEquals(0f, globePitch(-.25f, -.25f))
        assertEquals(limit, globePitch(0f, -2f))
        assertEquals(-limit, globePitch(0f, 2f))
    }

    @Test
    fun nightMaskAtMidnightUtc() {
        val pixels = Array(60) { IntArray(120) }
        forEachNightPixel(0L, 3) { x, y, alpha -> pixels[y][x] = alpha }
        assertEquals(120, pixels[30][60]) // Greenwich meridian
        assertEquals(0, pixels[30][0]) // opposite meridian
        assertEquals(120, pixels[0][60]) // northern winter
        assertEquals(0, pixels[59][60])
    }

    @Test
    fun zodiacDragKeepsDirectionAcrossTheLeftEdge() {
        val turn = 2 * PI.toFloat()
        assertEquals(.1f, zodiacAngleDelta(.1f - turn), .00001f)
        assertEquals(-.1f, zodiacAngleDelta(turn - .1f), .00001f)
        assertEquals(-.1f, zodiacAngleDelta(-.1f))
    }
}
