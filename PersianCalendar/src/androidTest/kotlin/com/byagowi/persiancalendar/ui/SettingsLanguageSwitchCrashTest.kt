package com.byagowi.persiancalendar.ui

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_ASR_HANAFI_JURISTIC
import com.byagowi.persiancalendar.PREF_HOLIDAY_TYPES
import com.byagowi.persiancalendar.PREF_LOCAL_NUMERAL
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.PREF_OTHER_CALENDARS_KEY
import com.byagowi.persiancalendar.PREF_PRAY_TIME_METHOD
import com.byagowi.persiancalendar.PREF_WEEK_ENDS
import com.byagowi.persiancalendar.PREF_WEEK_START
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.eventsRepository
import com.byagowi.persiancalendar.global.configureCalendarsAndLoadEvents
import com.byagowi.persiancalendar.global.updateStoredPreference
import com.byagowi.persiancalendar.ui.calendar.rememberDeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.settings.SettingsScreen
import com.byagowi.persiancalendar.ui.settings.SettingsTab
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.saveLanguage
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsLanguageSwitchCrashTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun switchingLanguageBackAndForthDoesNotCrash() {
        val context = checkNotNull(ApplicationProvider.getApplicationContext<Context>())

        composeTestRule.setContent {
            NavigationMock {
                SettingsScreen(
                    hasEvents = !LocalContext.current.eventsRepository.isEmpty,
                    deviceEventsCache = rememberDeviceCalendarEventsCache(),
                    openNavigationRail = {},
                    navigateToMap = {},
                    initialTab = SettingsTab.InterfaceCalendar,
                    destination = null,
                    destinationItem = null,
                )
            }
        }

        fun setLanguage(language: Language) {
            composeTestRule.runOnUiThread {
                context.preferences.saveLanguage(language)
                updateStoredPreference(context)
                configureCalendarsAndLoadEvents(context)
                // Compare before Android delivers any pending locale configuration change.
                val current = context.eventsRepository
                configureCalendarsAndLoadEvents(context)
                assertSame(current, context.eventsRepository)
            }
            composeTestRule.waitForIdle()
        }

        val preferences = context.preferences
        val saved = preferences.all
        val holidays = preferences.getStringSet(PREF_HOLIDAY_TYPES, null)
        val weekEnds = preferences.getStringSet(PREF_WEEK_ENDS, null)
        val outcome =
            runCatching {
                repeat(2) {
                    setLanguage(Language.EN_US)
                    val englishEvents = context.eventsRepository
                    setLanguage(Language.FA)
                    assertNotSame(englishEvents, context.eventsRepository)
                }
            }
        composeTestRule.runOnUiThread {
            preferences.edit {
                for (key in listOf(
                    PREF_APP_LANGUAGE, PREF_MAIN_CALENDAR_KEY, PREF_OTHER_CALENDARS_KEY,
                    PREF_WEEK_START, PREF_PRAY_TIME_METHOD,
                )) {
                    putString(key, saved[key] as? String)
                }
                for (key in listOf(PREF_LOCAL_NUMERAL, PREF_ASR_HANAFI_JURISTIC)) {
                    val value = saved[key] as? Boolean
                    if (value == null) remove(key) else putBoolean(key, value)
                }
                putStringSet(PREF_HOLIDAY_TYPES, holidays)
                putStringSet(PREF_WEEK_ENDS, weekEnds)
            }
            updateStoredPreference(context)
            configureCalendarsAndLoadEvents(context)
        }
        outcome.getOrThrow()
    }
}
