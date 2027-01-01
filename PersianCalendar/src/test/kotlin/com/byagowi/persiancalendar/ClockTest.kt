package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Clock
import kotlin.test.Test
import kotlin.test.assertEquals

class ClockTest {
    @Test
    fun `TimeSlots works`() {
        ((24 * -10)..(24 * 10))
            .map {
                val clock = Clock(it / 10.0)
                "${clock.toHoursAndMinutesPair()}: ${clock.timeSlot}"
            }.let {}
        repeat(24 * 2 + 1) {
            val clock = Clock(it / 2.0)
            "${clock.toHoursAndMinutesPair()}: ${clock.timeSlot}".let {}
        }
        listOf(
            2.0 to Clock.TimeSlot.Dawn,
            4.0 to Clock.TimeSlot.Dawn,
            7.0 to Clock.TimeSlot.Morning,
            10.0 to Clock.TimeSlot.Midday,
            15.0 to Clock.TimeSlot.Sunset,
            19.0 to Clock.TimeSlot.Evening,
            22.0 to Clock.TimeSlot.Dusk,
            1.0 to Clock.TimeSlot.Dusk,
            1.5 to Clock.TimeSlot.Dusk,
        ).forEach { [hour, slot] ->
            assertEquals(slot, Clock(hour).timeSlot, "$hour")
        }
    }
}
