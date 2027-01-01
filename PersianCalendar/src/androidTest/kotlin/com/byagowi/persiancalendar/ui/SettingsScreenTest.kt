package com.byagowi.persiancalendar.ui

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.byagowi.persiancalendar.entities.eventsRepository
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.ui.calendar.rememberDeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.settings.SettingsMultiChoice
import com.byagowi.persiancalendar.ui.settings.SettingsScreen
import com.byagowi.persiancalendar.ui.settings.SettingsTab
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun pendingSettingsAreDiscardedOnCancelAndSavedOnAccept() {
        var saved = setOf("a")
        var cancel = ""
        var accept = ""
        composeTestRule.setContent {
            cancel = stringResource(Res.string.cancel)
            accept = stringResource(Res.string.accept)
            SettingsMultiChoice("Items", "", saved, mapOf("a" to "First", "b" to "Second")) { saved = it }
        }

        fun click(label: String) = composeTestRule.onNodeWithText(label).performClick()
        click("Items")
        click("First")
        click(cancel)
        assertEquals(setOf("a"), saved)
        click("Items")
        click("Second")
        click(accept)
        assertEquals(setOf("a", "b"), saved)
    }

    @Test
    fun bringInterfaceCalendarTab() {
        composeTestRule.setContent {
            NavigationMock {
                SettingsScreen(
                    hasEvents = !LocalContext.current.eventsRepository.isEmpty,
                    deviceEventsCache = rememberDeviceCalendarEventsCache(),
                    openNavigationRail = {},
                    navigateToMap = {},
                    initialTab = SettingsTab.InterfaceCalendar,
                    destination = "",
                    destinationItem = "",
                )
            }
        }
    }

    @Test
    fun bringWidgetNotificationTab() {
        composeTestRule.setContent {
            NavigationMock {
                SettingsScreen(
                    hasEvents = !LocalContext.current.eventsRepository.isEmpty,
                    deviceEventsCache = rememberDeviceCalendarEventsCache(),
                    openNavigationRail = {},
                    navigateToMap = {},
                    initialTab = SettingsTab.WidgetNotification,
                    destination = "",
                    destinationItem = "",
                )
            }
        }
    }

    @Test
    fun bringLocationAthanTab() {
        composeTestRule.setContent {
            NavigationMock {
                SettingsScreen(
                    hasEvents = !LocalContext.current.eventsRepository.isEmpty,
                    deviceEventsCache = rememberDeviceCalendarEventsCache(),
                    openNavigationRail = {},
                    navigateToMap = {},
                    initialTab = SettingsTab.LocationAthan,
                    destination = "",
                    destinationItem = "",
                )
            }
        }
    }
}
