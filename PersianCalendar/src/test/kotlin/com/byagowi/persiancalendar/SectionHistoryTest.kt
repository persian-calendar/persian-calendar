package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.ui.selectSection
import kotlin.test.Test
import kotlin.test.assertEquals

class SectionHistoryTest {
    @Test
    fun returningToCalendarDoesNotReopenTheConverterOnBack() {
        val history = mutableListOf("calendar")
        history.selectSection("converter")
        history.selectSection("calendar")
        assertEquals(listOf("calendar"), history)
    }

    @Test
    fun repeatedSwitchesRetainOnlyTheShortcutAndCurrentSection() {
        val history = mutableListOf("compass")
        history.selectSection("settings")
        history.selectSection("settings")
        history.selectSection("calendar")
        history.selectSection("settings")
        assertEquals(listOf("compass", "settings"), history)
    }
}
