package com.byagowi.persiancalendar

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WidgetConfigurationTest {
    @Test
    fun restoreOverlappingAgeWidgetIds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("widget-restore-test", Context.MODE_PRIVATE)
        prefs.edit {
            clear()
            putString(PREF_TITLE_AGE_WIDGET + 1, "First")
            putString(PREF_TITLE_AGE_WIDGET + 2, "Second")
            putLong(PREF_SELECTED_DATE_AGE_WIDGET + 2, 123L)
            putLong(PREF_SELECTED_DATE_AGE_WIDGET_START + 2, 100L)
            putFloat(PREF_WIDGET_TEXT_SCALE + 1, 1.5f)
            putString(PREF_SELECTED_WIDGET_BACKGROUND_COLOR + 1, "#ffffff")
            putString(PREF_SELECTED_WIDGET_TEXT_COLOR + 1, "#000000")
        }
        AgeWidget().restorePreferences(prefs, intArrayOf(1, 2), intArrayOf(2, 3))
        assertFalse(prefs.contains(PREF_TITLE_AGE_WIDGET + 1))
        assertFalse(prefs.contains(PREF_SELECTED_DATE_AGE_WIDGET + 2))
        assertEquals("First", prefs.getString(PREF_TITLE_AGE_WIDGET + 2, null))
        assertEquals("Second", prefs.getString(PREF_TITLE_AGE_WIDGET + 3, null))
        assertEquals(123L, prefs.getLong(PREF_SELECTED_DATE_AGE_WIDGET + 3, 0))
        assertEquals(100L, prefs.getLong(PREF_SELECTED_DATE_AGE_WIDGET_START + 3, 0))
        assertEquals(1.5f, prefs.getFloat(PREF_WIDGET_TEXT_SCALE + 2, 0f), 0f)
        assertEquals("#ffffff", prefs.getString(PREF_SELECTED_WIDGET_BACKGROUND_COLOR + 2, null))
        assertEquals("#000000", prefs.getString(PREF_SELECTED_WIDGET_TEXT_COLOR + 2, null))
    }
}
