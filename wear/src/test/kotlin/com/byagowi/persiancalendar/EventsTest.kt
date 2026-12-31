package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.generated.EventSource
import io.github.persiancalendar.calendar.CivilDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventsTest {
    @Test
    fun fixedAndRecurringIranianHolidaysStayEnabledWithoutOptionalEvents() {
        val nowruz = Jdn(Calendar.SHAMSI, 1404, 1, 1)
        val endOfSafar = Jdn(Calendar.ISLAMIC, 1448, 3, 1) - 1
        for ((day, title) in listOf(nowruz to "نوروز", endOfSafar to "امام رضا")) {
            val events = getEventsOfDay(emptySet(), day.toCivilDate())
            assertTrue(events.any { title in it.title && (it.type as? EntryType.Holiday)?.source == EventSource.Iran })
        }
    }

    @Test
    fun `programmers day follows leap years and the international event setting`() {
        fun hasEvent(date: CivilDate, enabled: Set<String>) =
            getEventsOfDay(enabled, date).any { "برنامه‌نویس" in it.title }

        val enabled = setOf(internationalKey)
        assertTrue(hasEvent(CivilDate(2024, 9, 12), enabled))
        assertTrue(hasEvent(CivilDate(2025, 9, 13), enabled))
        assertFalse(hasEvent(CivilDate(2025, 9, 12), enabled))
        assertFalse(hasEvent(CivilDate(2025, 9, 13), emptySet()))
    }
}
