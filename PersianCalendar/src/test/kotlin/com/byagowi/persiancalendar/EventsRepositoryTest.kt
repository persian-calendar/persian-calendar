package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Language
import io.github.persiancalendar.calendar.IslamicDate
import kotlin.test.Test
import kotlin.test.assertEquals

class EventsRepositoryTest {
    @Test
    fun `Test whether events repository sets IslamicDate global variable correctly`() {
        run {
            EventsRepository(emptySet(), Language.FA_AF)
            assertEquals(IslamicDate.useUmmAlQura, true)
        }
        run {
            EventsRepository(emptySet(), Language.PS)
            assertEquals(IslamicDate.useUmmAlQura, true)
        }
        run {
            EventsRepository(emptySet(), Language.FA)
            assertEquals(IslamicDate.useUmmAlQura, false)
        }
    }
}
