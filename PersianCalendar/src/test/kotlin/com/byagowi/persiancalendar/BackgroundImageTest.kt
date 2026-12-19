package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.ui.settings.interfacecalendar.imagePreferenceValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class BackgroundImageTest {
    @Test
    fun replacingAnImageChangesTheCacheKeyEvenWithTheSameName() {
        val name = "background.jpg"
        val first = imagePreferenceValue(name)
        val replacement = imagePreferenceValue(name)
        assertNotEquals(first, replacement)
        assertEquals(name, replacement.substringAfter('/'))
        assertEquals(STORED_IMAGE_NAME, imagePreferenceValue(null).substringAfter('/'))
    }
}
