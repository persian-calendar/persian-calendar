package com.byagowi.persiancalendar.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.byagowi.persiancalendar.ui.calendar.rememberDeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.settings.SettingsScreen
import com.byagowi.persiancalendar.ui.settings.SettingsTab
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun bringInterfaceCalendarTab() {
        composeTestRule.setContent {
            NavigationMock {
                SettingsScreen(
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
