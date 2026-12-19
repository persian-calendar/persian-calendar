package com.byagowi.persiancalendar

import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlin.test.Test
import kotlin.test.assertEquals

class PreferencesTest {
    @Test
    fun successiveTogglesPreserveOtherCategories() {
        val preferences = mutablePreferencesOf()
        preferences.setEventEnabled(internationalKey, true)
        preferences.setEventEnabled(ancientIranKey, true)
        assertEquals(setOf(internationalKey, ancientIranKey), preferences[enabledEventsKey])
        preferences.setEventEnabled(internationalKey, false)
        assertEquals(setOf(ancientIranKey), preferences[enabledEventsKey])
    }
}
