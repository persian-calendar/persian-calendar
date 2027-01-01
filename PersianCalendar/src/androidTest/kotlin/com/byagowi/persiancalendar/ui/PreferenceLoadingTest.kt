package com.byagowi.persiancalendar.ui

import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SdkSuppress
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_DYNAMIC_ICON_ENABLED
import com.byagowi.persiancalendar.PREF_HIGH_LATITUDES_METHOD
import com.byagowi.persiancalendar.PREF_LATITUDE
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.global.highLatitudesMethod
import com.byagowi.persiancalendar.global.isDynamicIconEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.updateStoredPreference
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.supportsDynamicIcon
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PreferenceLoadingTest {
    private val app = ApplicationProvider.getApplicationContext<Context>()
    private val context = object : ContextWrapper(app) {
        override fun getSharedPreferences(name: String, mode: Int) =
            app.getSharedPreferences("preferenceLoadingTest", mode)
    }

    @Before
    fun prepare() {
        context.preferences.edit {
            clear()
            putString(PREF_APP_LANGUAGE, language.code)
        }
    }

    @After
    fun restore() = updateStoredPreference(app)

    @Test
    fun highLatitudeMethodUsesTheNewLocationImmediately() {
        context.preferences.edit {
            putString(PREF_HIGH_LATITUDES_METHOD, HighLatitudesMethod.AngleBased.name)
            putString(PREF_LATITUDE, "60")
        }
        updateStoredPreference(context)
        assertEquals(HighLatitudesMethod.AngleBased, highLatitudesMethod)
        context.preferences.edit { putString(PREF_LATITUDE, "35") }
        updateStoredPreference(context)
        assertEquals(HighLatitudesMethod.NightMiddle, highLatitudesMethod)
    }

    @Test
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O)
    fun iconEligibilityUsesTheNewCalendarImmediately() {
        context.preferences.edit { putBoolean(PREF_DYNAMIC_ICON_ENABLED, true) }
        for (calendar in listOf(Calendar.NEPALI, Calendar.SHAMSI)) {
            context.preferences.edit { putString(PREF_MAIN_CALENDAR_KEY, calendar.name) }
            updateStoredPreference(context)
            assertEquals(calendar == Calendar.SHAMSI, isDynamicIconEnabled)
        }
        assertEquals(false, supportsDynamicIcon(Calendar.GREGORIAN, Language.EN_US))
    }
}
