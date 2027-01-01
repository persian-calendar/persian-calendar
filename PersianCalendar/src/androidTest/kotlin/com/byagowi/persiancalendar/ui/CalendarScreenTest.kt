package com.byagowi.persiancalendar.ui

import android.content.Context
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_DISMISSED_TIMES
import com.byagowi.persiancalendar.PREF_EXACT_ALARM_IGNORED_COUNT
import com.byagowi.persiancalendar.PREF_OTHER_CALENDARS_KEY
import com.byagowi.persiancalendar.PREF_SECONDARY_CALENDAR_IN_TABLE
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.eventsRepository
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.ui.calendar.CalendarDetailPager
import com.byagowi.persiancalendar.ui.calendar.CalendarScreen
import com.byagowi.persiancalendar.ui.calendar.DetailsTab
import com.byagowi.persiancalendar.ui.calendar.PrayerTimesPanel
import com.byagowi.persiancalendar.ui.calendar.calendarpager.skipZeroWidthPager
import com.byagowi.persiancalendar.ui.calendar.monthview.MonthScreen
import com.byagowi.persiancalendar.ui.calendar.rememberDeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.common.AppDropdownMenu
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuGroup
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.dismissAlarmPrompt
import com.byagowi.persiancalendar.utils.isAlarmPromptDismissed
import com.byagowi.persiancalendar.utils.saveSecondaryCalendar
import com.byagowi.persiancalendar.utils.shouldOfferTimesSetup
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()
    private val today = Jdn.today()

    @Test
    fun calendarTextOverrideFollowsChanges() {
        val text = mutableStateOf(CalendarText(clockIn24 = false))
        var observed: Boolean? = null
        composeTestRule.setContent {
            CompositionLocalProvider(LocalCalendarText provides text.value) {
                observed = LocalCalendarText.current.clockIn24
            }
        }
        composeTestRule.runOnIdle {
            assertEquals(false, observed)
            text.value = text.value.copy(clockIn24 = true)
        }
        composeTestRule.runOnIdle { assertEquals(true, observed) }
    }

    @Test
    fun timesSetupRequiresAnUndismissedPromptAndNoExplicitLanguage() {
        val context = checkNotNull(ApplicationProvider.getApplicationContext<Context>())
        val preferences = context.getSharedPreferences("timesSetupTest", Context.MODE_PRIVATE)
        preferences.edit { clear() }
        assertEquals(true, preferences.shouldOfferTimesSetup(Language.FA))
        assertEquals(true, preferences.shouldOfferTimesSetup(Language.FA_AF))
        assertEquals(false, preferences.shouldOfferTimesSetup(Language.UR))
        preferences.edit { putBoolean(PREF_DISMISSED_TIMES, true) }
        assertEquals(false, preferences.shouldOfferTimesSetup(Language.FA))
        preferences.edit {
            remove(PREF_DISMISSED_TIMES)
            putString(PREF_APP_LANGUAGE, Language.FA.code)
        }
        assertEquals(false, preferences.shouldOfferTimesSetup(Language.FA))
    }

    @Test
    fun alarmAndBatteryPromptsHaveSeparateDismissals() {
        val context = checkNotNull(ApplicationProvider.getApplicationContext<Context>())
        val preferences = context.getSharedPreferences("alarmPromptTest", Context.MODE_PRIVATE)
        preferences.edit {
            clear()
            putInt(PREF_EXACT_ALARM_IGNORED_COUNT, 1)
        }
        preferences.dismissAlarmPrompt(needsExactAlarmAccess = true)
        assertEquals(2, preferences.getInt(PREF_EXACT_ALARM_IGNORED_COUNT, 0))
        assertEquals(true, preferences.isAlarmPromptDismissed(needsExactAlarmAccess = true))
        assertEquals(false, preferences.isAlarmPromptDismissed(needsExactAlarmAccess = false))
        preferences.dismissAlarmPrompt(needsExactAlarmAccess = false)
        assertEquals(true, preferences.isAlarmPromptDismissed(needsExactAlarmAccess = false))
    }

    @Test
    fun hidingSecondaryCalendarPreservesItsPriority() {
        val context = checkNotNull(ApplicationProvider.getApplicationContext<Context>())
        val preferences = context.getSharedPreferences("secondaryCalendarTest", Context.MODE_PRIVATE)
        val calendars = listOf(Calendar.SHAMSI, Calendar.GREGORIAN, Calendar.ISLAMIC)
        preferences.saveSecondaryCalendar(Calendar.ISLAMIC, calendars)
        assertEquals(true, preferences.getBoolean(PREF_SECONDARY_CALENDAR_IN_TABLE, false))
        assertEquals("ISLAMIC,GREGORIAN", preferences.getString(PREF_OTHER_CALENDARS_KEY, null))
        preferences.saveSecondaryCalendar(null, calendars)
        assertEquals(false, preferences.contains(PREF_SECONDARY_CALENDAR_IN_TABLE))
        assertEquals("ISLAMIC,GREGORIAN", preferences.getString(PREF_OTHER_CALENDARS_KEY, null))
    }

    @Test
    fun monthDayReturnsToCalendar() {
        val calendarSettings = ApplicationProvider.getApplicationContext<Context>().appSettings.calendars
        val mainCalendar = calendarSettings.mainCalendar
        val mainCalendarNumeral = calendarSettings.mainCalendarNumeral
        val start = Jdn(mainCalendar.getMonthStartFromMonthsDistance(today, 0))
        var selected: Jdn? = null
        var closed = false
        composeTestRule.setContent {
            NavigationMock {
                MonthScreen(
                    eventsRepository = LocalContext.current.eventsRepository,
                    navigateUp = { closed = true },
                    initiallySelectedDay = start,
                    today = today,
                    deviceCalendarEventsCache = rememberDeviceCalendarEventsCache(),
                    commandBringDay = { selected = it },
                )
            }
        }
        // Tall windows can also show the same day of the following month.
        composeTestRule
            .onAllNodesWithText(mainCalendarNumeral.format(2), useUnmergedTree = true)[0]
            .performTouchInput { click() }
        composeTestRule.runOnIdle {
            assertEquals(start + 1, selected)
            assertEquals(true, closed)
        }
    }

    @Test
    fun calendarPagerFollowsTapsExternalSelectionsAndRemovedTabs() {
        val selected = mutableStateOf(DetailsTab.Calendar)
        val tabs = mutableStateOf(DetailsTab.entries.toList())
        var events = ""
        var times = ""
        composeTestRule.setContent {
            events = stringResource(DetailsTab.Events.title)
            times = stringResource(DetailsTab.Times.title)
            CalendarDetailPager(tabs.value, selected.value, { selected.value = it }) {
                Text("Content ${it.name}")
            }
        }
        composeTestRule.onNodeWithText(events).performClick()
        composeTestRule.runOnIdle { assertEquals(DetailsTab.Events, selected.value) }
        composeTestRule.runOnIdle { selected.value = DetailsTab.Times }
        composeTestRule.onNodeWithText(times).assertIsSelected()
        composeTestRule.runOnIdle { tabs.value = listOf(DetailsTab.Calendar, DetailsTab.Events) }
        composeTestRule.runOnIdle { assertEquals(DetailsTab.Calendar, selected.value) }
    }

    @Test
    fun prayerLocationDistinguishesTapFromLongPress() {
        val expanded = mutableStateOf(false)
        var settings = 0
        composeTestRule.setContent {
            PrayerTimesPanel(
                expanded = expanded.value,
                city = "Tehran",
                methodLabel = "Method",
                toggle = { expanded.value = !expanded.value },
                openSettings = { settings++ },
                showSun = true,
                overview = {},
                times = { if (expanded.value) Text("Expanded") },
            )
        }
        composeTestRule.onNodeWithText("Tehran").performClick()
        composeTestRule.onNodeWithText("Expanded").assertExists()
        composeTestRule.onNodeWithText("Method").performTouchInput { longClick() }
        composeTestRule.runOnIdle { assertEquals(1, settings) }
        composeTestRule.onNodeWithText("Expanded").assertExists()
    }

    @Test
    fun longGroupedMenuCanScrollToAndSelectLastOption() {
        var selected = -1
        composeTestRule.setContent {
            AppDropdownMenu(expanded = true, onDismissRequest = {}, grouped = true) {
                repeat(2) { group ->
                    AppDropdownMenuGroup(group, 2) {
                        repeat(20) { index ->
                            val option = group * 20 + index
                            AppDropdownMenuItem({ Text("Option $option") }) { selected = option }
                        }
                    }
                }
            }
        }
        composeTestRule.onNodeWithText("Option 39").performScrollTo().performClick()
        composeTestRule.runOnIdle { assertEquals(39, selected) }
    }

    @Test
    fun zeroWidthPagerDefersPagesUntilVisible() {
        val width = mutableStateOf(0.dp)
        val composed = mutableSetOf<Int>()
        composeTestRule.setContent {
            NavigationMock {
                HorizontalPager(
                    state = rememberPagerState(initialPage = 10) { 20 },
                    modifier = Modifier.size(width.value, 80.dp).skipZeroWidthPager(),
                ) { page ->
                    SideEffect { composed.add(page) }
                    Spacer(Modifier.size(80.dp))
                }
            }
        }
        composeTestRule.runOnIdle {
            assertEquals(emptySet<Int>(), composed)
            width.value = 80.dp
        }
        composeTestRule.runOnIdle { assertEquals(setOf(10), composed) }
    }

    @Test
    fun calendarScreenSmokeTest() {
        composeTestRule.setContent {
            NavigationMock {
                CalendarScreen(
                    eventsRepository = LocalContext.current.eventsRepository,
                    deviceCalendarEventsCache = rememberDeviceCalendarEventsCache(),
                    bringDayCommand = null,
                    clearBringDayCommand = {},
                    openNavigationRail = {},
                    navigateToSchedule = {},
                    navigateToMonthView = {},
                    navigateToHolidaysSettings = {},
                    navigateToSettingsLocationTab = {},
                    navigateToSettingsLocationTabSetAthanAlarm = {},
                    navigateToCalendarsPrioritySettings = {},
                    navigateToAstronomy = {},
                    navigateToWeek = {},
                    today = today,
                    now = System.currentTimeMillis(),
                )
            }
        }
    }

//    @Test
//    fun secondaryCalendarTitleDoesNotOverflowAtMaximumFontScale() {
//        val context = InstrumentationRegistry.getInstrumentation().targetContext
//        val preferences = context.preferences
//        val keys = listOf(
//            PREF_APP_LANGUAGE,
//            PREF_ENGLISH_GREGORIAN_PERSIAN_MONTHS,
//            PREF_LOCAL_NUMERAL,
//            PREF_MAIN_CALENDAR_KEY,
//            PREF_OTHER_CALENDARS_KEY,
//            PREF_SECONDARY_CALENDAR_IN_TABLE,
//        )
//        val originalPreferences = keys.associateWith { preferences.all[it] }
//
//        val testResult = runCatching {
//            preferences.edit(commit = true) {
//                putString(PREF_APP_LANGUAGE, "fa")
//                putBoolean(PREF_ENGLISH_GREGORIAN_PERSIAN_MONTHS, true)
//                putBoolean(PREF_LOCAL_NUMERAL, true)
//                putString(PREF_MAIN_CALENDAR_KEY, Calendar.SHAMSI.name)
//                putString(PREF_OTHER_CALENDARS_KEY, Calendar.GREGORIAN.name)
//                putBoolean(PREF_SECONDARY_CALENDAR_IN_TABLE, true)
//            }
//            composeTestRule.runOnUiThread {
//                context.appSettings.reloadPreferences(context)
//                context.appSettings.refreshLanguageResources(context)
//            }
//
//            val fixedToday = Jdn(Calendar.SHAMSI, 1405, 5, 7)
//            composeTestRule.setContent {
//                val density = LocalDensity.current
//                CompositionLocalProvider(
//                    LocalDensity provides Density(density.density, fontScale = 2f),
//                    LocalLayoutDirection provides LayoutDirection.Rtl,
//                ) {
//                    Box(Modifier.width(412.dp).fillMaxHeight()) {
//                        NavigationMock {
//                            CalendarScreen(
//                                0, {}, null, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, fixedToday, 0,
//                            )
//                        }
//                    }
//                }
//            }
//
//            repeat(6) {
//                composeTestRule.onAllNodesWithContentDescription("ماه قبل")[0].performClick()
//                composeTestRule.waitForIdle()
//            }
//
//            val textLayoutResults = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
//            composeTestRule.onNodeWithText("جنوری–فبروری ۲۰۲۶", useUnmergedTree = true)
//                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
//                    it(textLayoutResults)
//                }
//            assertFalse(textLayoutResults.single().hasVisualOverflow)
//        }
//
//        preferences.edit(commit = true) {
//            keys.forEach { key ->
//                when (val value = originalPreferences[key]) {
//                    null -> remove(key)
//                    is Boolean -> putBoolean(key, value)
//                    is String -> putString(key, value)
//                    else -> error("Unsupported preference type for $key")
//                }
//            }
//        }
//        composeTestRule.runOnUiThread {
//            context.appSettings.reloadPreferences(context)
//            context.appSettings.refreshLanguageResources(context)
//        }
//        testResult.getOrThrow()
//    }
}
