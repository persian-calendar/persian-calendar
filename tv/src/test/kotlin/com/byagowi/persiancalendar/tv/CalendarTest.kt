package com.byagowi.persiancalendar.tv

import androidx.compose.ui.input.key.Key
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.ShiftPlan
import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class CalendarTest {
    private val nowruz = Jdn(Calendar.SHAMSI, 1405, 1, 1)

    @Test
    fun horizontalArrowsCrossNewYearAndReverseInRtl() {
        val last = nowruz + 30
        assertEquals(nowruz - 1, gridDay(Key.DirectionRight, true, nowruz, nowruz, last))
        assertEquals(nowruz - 1, gridDay(Key.DirectionLeft, false, nowruz, nowruz, last))
        assertEquals(last + 1, gridDay(Key.DirectionLeft, true, last, nowruz, last))
        assertEquals(last + 1, gridDay(Key.DirectionRight, false, last, nowruz, last))
    }

    @Test
    fun verticalArrowsLeaveTheGridAtBothEdges() {
        val last = nowruz + 30
        assertEquals(nowruz + 7, gridDay(Key.DirectionDown, false, nowruz, nowruz, last))
        assertEquals(last - 7, gridDay(Key.DirectionUp, true, last, nowruz, last))
        assertNull(gridDay(Key.DirectionUp, true, nowruz + 6, nowruz, last))
        assertNull(gridDay(Key.DirectionDown, false, last - 6, nowruz, last))
        assertNull(gridDay(Key.DirectionCenter, true, nowruz, nowruz, last))
    }

    @Test
    fun pagingPreservesTheDayOrUsesTheLastDayOfAShorterMonth() {
        val gregorian = Calendar.GREGORIAN
        val january = Jdn(gregorian, 2024, 1, 31)
        assertEquals(Jdn(gregorian, 2024, 2, 29), moveDate(january, gregorian, 1))
        assertEquals(Jdn(gregorian, 2023, 12, 31), moveDate(january, gregorian, -1))
        assertEquals(nowruz - 1, moveDate(nowruz + 30, Calendar.SHAMSI, -1))
    }

    @Test
    fun pagingSkipsYearZeroAndUsesTheActualCivilMonthBoundaries() {
        for (calendar in listOf(Calendar.SHAMSI, Calendar.ISLAMIC)) {
            val first = Jdn(calendar, 1, 1, 1)
            val previous = Jdn(calendar, -1, 12, 1)
            assertEquals(previous, moveDate(first, calendar, -1))
            assertEquals(first, moveDate(previous, calendar, 1))
            assertEquals(first, monthStart(Jdn(calendar, -1, 1, 1), calendar, 12))
        }
        val calendar = Calendar.GREGORIAN
        val october = Jdn(calendar, 1582, 10, 1)
        assertEquals(Jdn(calendar, 1582, 10, 15), october + 4)
        assertEquals(21, monthStart(october, calendar, 1) - october)
    }

    @Test
    fun searchesTitlesAndAliasesWithoutTreatingInputAsARegex() {
        val entry = CalendarEntry(nowruz, "نیک‌خواهی (Team)", alias = "Spring")
        val entries = listOf(entry)
        assertEquals(entries, entries.matching(" نيك خواهي "))
        assertEquals(entries, entries.matching("(team"))
        assertEquals(entries, entries.matching("spring"))
        assertTrue(entries.matching("  ").isEmpty())
        assertTrue(entries.matching(".*").isEmpty())
    }

    @Test
    fun generatedEventsRespectGroupsAliasesAndOneTimeRules() {
        assertTrue(iranEvents(nowruz, nowruz, false, false, true).isEmpty())
        assertTrue(iranEvents(nowruz, nowruz, true, false, true).any {
            it.holiday && "نوروز" in it.title
        })
        val mother = Jdn(Calendar.ISLAMIC, 1447, 6, 20)
        assertTrue(iranEvents(mother, mother, true, false, false).matching("روز مادر").isNotEmpty())
        val eclipse = Jdn(Calendar.SHAMSI, 1401, 8, 3)
        val next = moveDate(eclipse, Calendar.SHAMSI, 12)
        assertTrue(iranEvents(eclipse, eclipse, true, true, true).matching("خورشیدگرفتگی").isNotEmpty())
        assertTrue(iranEvents(next, next, true, true, true).matching("خورشیدگرفتگی").isEmpty())
    }

    @Test
    fun allDayEventsUseUtcAndTimedEventsUseTheSelectedTimeZone() {
        val zone = TimeZone.getTimeZone("America/Los_Angeles")
        val epoch = Jdn(Calendar.GREGORIAN, 1970, 1, 1)
        assertEquals(epoch, eventDay(0L, true, zone))
        assertEquals(epoch - 1, eventDay(0L, false, zone))
        assertEquals(epoch - 1, eventDay(-1L, true, zone))
    }

    @Test
    fun shiftsRespectTheirStartDurationAndRepeatSetting() {
        val records = listOf(ShiftWorkRecord("Work:night", 2), ShiftWorkRecord("Off", 1))
        val plan = ShiftPlan(nowruz, true, records)
        assertNull(plan.shift(nowruz - 1))
        assertEquals("Work:night", plan.shift(nowruz + 1))
        assertEquals("Off", plan.shift(nowruz + 2))
        assertEquals("Work:night", plan.shift(nowruz + 3))
        assertNull(plan.copy(recurs = false).shift(nowruz + 3))
        val types = listOf("Work", "Off")
        val encoded = plan.encode(types)
        assertEquals(plan, decodeShiftPlan(encoded, types))
        val translated = decodeShiftPlan(encoded, listOf("کار", "تعطیل"))
        assertEquals("Work:night", translated?.shift(nowruz))
        assertEquals("تعطیل", translated?.shift(nowruz + 2))
        assertNull(decodeShiftPlan("${nowruz.value}\ntrue\n0:Work", types))
        assertNull(decodeShiftPlan("${nowruz.value}\ntrue\n1:", types))
        assertNull(decodeShiftPlan("invalid", types))
    }
}
