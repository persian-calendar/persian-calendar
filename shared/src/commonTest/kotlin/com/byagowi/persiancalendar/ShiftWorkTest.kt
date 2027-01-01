package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.ShiftPlan
import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import com.byagowi.persiancalendar.ui.calendar.shiftwork.needsTitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShiftWorkTest {
    @Test
    fun onlyNonzeroShiftsRequireTitles() {
        assertTrue(ShiftWorkRecord("", 3).needsTitle)
        assertTrue(ShiftWorkRecord("  ", 1).needsTitle)
        assertFalse(ShiftWorkRecord("", 0).needsTitle)
        assertFalse(ShiftWorkRecord("Night", 3).needsTitle)
    }

    @Test
    fun shiftsRespectTheirStartDurationAndRepeatSetting() {
        val nowruz = Jdn(Calendar.SHAMSI, 1405, 1, 1)
        val records = listOf(ShiftWorkRecord("Work:night", 2), ShiftWorkRecord("Off", 1))
        val plan = ShiftPlan(nowruz, true, records)
        assertNull(plan.shift(nowruz - 1))
        assertEquals("Work:night", plan.shift(nowruz + 1))
        assertEquals("Off", plan.shift(nowruz + 2))
        assertEquals("Work:night", plan.shift(nowruz + 3))
        assertNull(plan.copy(recurs = false).shift(nowruz + 3))
    }
}
