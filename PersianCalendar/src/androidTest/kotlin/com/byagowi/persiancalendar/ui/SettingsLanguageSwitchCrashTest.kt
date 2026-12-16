package com.byagowi.persiancalendar.ui

import android.content.Context
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.global.configureCalendarsAndLoadEvents
import com.byagowi.persiancalendar.global.eventsRepository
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
        val context: Context = ApplicationProvider.getApplicationContext()

        composeTestRule.setContent {
            NavigationMock {
                SettingsScreen(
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
                val current = eventsRepository
                configureCalendarsAndLoadEvents(context)
                assertSame(current, eventsRepository)
            }
            composeTestRule.waitForIdle()
        }

        repeat(2) {
            setLanguage(Language.EN_US)
            val englishEvents = eventsRepository
            setLanguage(Language.FA)
            assertNotSame(englishEvents, eventsRepository)
        }
    }
}
