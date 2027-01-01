package com.byagowi.persiancalendar.ui

import android.content.pm.ActivityInfo
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.edit
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.byagowi.persiancalendar.PREF_ATHAN_ALARM
import com.byagowi.persiancalendar.PREF_HOLIDAY_TYPES
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.PREF_SYSTEM_DARK_THEME
import com.byagowi.persiancalendar.PREF_SYSTEM_LIGHT_THEME
import com.byagowi.persiancalendar.PREF_THEME
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Season
import com.byagowi.persiancalendar.entities.eventsRepository
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.ui.about.AboutScreen
import com.byagowi.persiancalendar.ui.about.DeviceInformationScreen
import com.byagowi.persiancalendar.ui.about.LicensesScreen
import com.byagowi.persiancalendar.ui.astronomy.AstronomyScreen
import com.byagowi.persiancalendar.ui.calendar.CalendarScreen
import com.byagowi.persiancalendar.ui.calendar.ScheduleScreen
import com.byagowi.persiancalendar.ui.calendar.WeekScreen
import com.byagowi.persiancalendar.ui.calendar.monthview.MonthScreen
import com.byagowi.persiancalendar.ui.calendar.rememberDeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.common.LocalScreenTransitions
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.compass.CompassScreen
import com.byagowi.persiancalendar.ui.converter.ConverterScreen
import com.byagowi.persiancalendar.ui.level.LevelScreen
import com.byagowi.persiancalendar.ui.map.MapScreen
import com.byagowi.persiancalendar.ui.settings.SettingsScreen
import com.byagowi.persiancalendar.ui.settings.SettingsTab
import com.byagowi.persiancalendar.ui.theme.isDynamicGrayscale
import com.byagowi.persiancalendar.ui.utils.findDialogWindow
import com.byagowi.persiancalendar.ui.utils.isLight
import com.byagowi.persiancalendar.ui.utils.navigationRailTopGradient
import com.byagowi.persiancalendar.utils.preferences
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Composable
fun App(
    intentStartDestination: String?,
    modifier: Modifier = Modifier,
    initialJdn: Jdn? = null,
    newIntentCount: Int = 0,
    finish: () -> Unit,
) {
    // Keep the launch destination and at most one other top-level section in Back history.
    val sections = rememberNavBackStack(Screen.fromName(intentStartDestination))
    val roots =
        remember(sections.first()) {
            (Screen.navEntries.values - Screen.Exit + sections.first()).distinct()
        }
    val stacks = roots.associateWith { rememberNavBackStack(it) }
    val backStack = stacks.getValue(sections.last())
    // Display time and provider invalidation have different lifetimes and causes.
    val now by rememberAppClock()
    LockOrientationForCompassAndLevel(backStack)
    AppScaffold(
        modifier = modifier,
        selected = { Screen.navEntries.getValue(it).javaClass == backStack.lastOrNull()?.javaClass },
        onSelect = {
            when (val destination = Screen.navEntries.getValue(it)) {
                Screen.Exit -> finish()
                sections.last() -> backStack.popToRoot()
                else -> sections.selectSection(destination)
            }
        },
        railModifier = { expanded, height ->
            if (expanded) FixStatusBarIconsColor()
            Modifier.navigationRailTopGradient(height)
        },
        shadow = { ScrollShadow(it) },
        header = {
            val context = LocalContext.current
            val appearance = LocalAppearance.current
            NavigationRailHeader(now, appearance.theme.isDark) { isDark ->
                val systemTheme = if (isDark) appearance.systemLightTheme else appearance.systemDarkTheme
                context.preferences.edit {
                    putString(PREF_THEME, systemTheme.key)
                    putString(
                        if (isDark) PREF_SYSTEM_DARK_THEME else PREF_SYSTEM_LIGHT_THEME,
                        appearance.theme.key,
                    )
                }
            }
        },
    ) { railState ->
        AppDestinations(now, railState, sections, stacks, initialJdn, newIntentCount, finish)
    }
}

@Composable
private fun AppDestinations(
    now: Long,
    railState: WideNavigationRailState,
    sections: NavBackStack<NavKey>,
    stacks: Map<NavKey, NavBackStack<NavKey>>,
    initialJdn: Jdn?,
    newIntentCount: Int,
    finish: () -> Unit,
) {
    val zone = LocalContext.current.calendarTimeZone
    val backStack = stacks.getValue(sections.last())
    val atLaunchRoot = sections.size == 1 && backStack.size == 1
    val eventsRepository = LocalContext.current.eventsRepository
    val today = remember(now, zone) { Jdn.today(zone) }
    val deviceEventsCache = rememberDeviceCalendarEventsCache()
    SharedTransitionLayout {
        var bringDayCommand by rememberSaveable { mutableStateOf(initialJdn) }
        LaunchedEffect(newIntentCount) {
            if (newIntentCount > 0 && initialJdn != null) {
                sections.selectSection(Screen.Calendar)
                stacks.getValue(Screen.Calendar).popToRoot()
                bringDayCommand = initialJdn
            }
        }
        val commandBringDay: (Jdn) -> Unit = { day -> bringDayCommand = day }
        val coroutineScope = rememberCoroutineScope()
        val openNavigationRail: () -> Unit = { coroutineScope.launch { railState.expand() } }
        val navigateUp: () -> Unit = {
            when {
                backStack.size > 1 -> backStack.removeAt(backStack.lastIndex)
                sections.size > 1 -> sections.removeAt(sections.lastIndex)
                else -> finish()
            }
        }
        val navigateToHolidaysSettings: (String?) -> Unit = { item ->
            backStack +=
                Screen.Settings(
                    tab = SettingsTab.InterfaceCalendar,
                    settings = PREF_HOLIDAY_TYPES,
                    settingsItem = item,
                )
        }
        val navigateToCalendarsPrioritySettings = {
            backStack +=
                Screen.Settings(
                    tab = SettingsTab.InterfaceCalendar,
                    settings = PREF_MAIN_CALENDAR_KEY,
                )
        }
        val provider =
            entryProvider<NavKey> {
                entry<Screen.Calendar> {
                    CalendarScreen(
                        eventsRepository = eventsRepository,
                        deviceCalendarEventsCache = deviceEventsCache,
                        bringDayCommand = bringDayCommand,
                        clearBringDayCommand = { bringDayCommand = null },
                        openNavigationRail = openNavigationRail,
                        navigateToHolidaysSettings = navigateToHolidaysSettings,
                        navigateToSettingsLocationTabSetAthanAlarm = {
                            backStack +=
                                Screen.Settings(
                                    tab = SettingsTab.LocationAthan,
                                    settings = PREF_ATHAN_ALARM,
                                )
                        },
                        navigateToCalendarsPrioritySettings = navigateToCalendarsPrioritySettings,
                        navigateToSchedule = { day -> backStack += Screen.Schedule(day = day) },
                        navigateToWeek = { day -> backStack += Screen.Week(day = day) },
                        navigateToMonthView = { day -> backStack += Screen.Month(day = day) },
                        navigateToSettingsLocationTab = {
                            backStack += Screen.Settings(tab = SettingsTab.LocationAthan)
                        },
                        navigateToAstronomy = { day -> backStack += Screen.Astronomy(day = day) },
                        today = today,
                        now = now,
                    )
                }
                entry<Screen.Month> {
                    MonthScreen(
                        eventsRepository = eventsRepository,
                        navigateUp = navigateUp,
                        initiallySelectedDay = it.day,
                        today = today,
                        deviceCalendarEventsCache = deviceEventsCache,
                        commandBringDay = commandBringDay,
                    )
                }
                entry<Screen.Schedule> {
                    ScheduleScreen(
                        eventsRepository = eventsRepository,
                        deviceCalendarEventsCache = deviceEventsCache,
                        commandBringDay = commandBringDay,
                        navigateToHolidaysSettings = navigateToHolidaysSettings,
                        navigateUp = navigateUp,
                        initiallySelectedDay = it.day,
                        today = today,
                    )
                }
                entry<Screen.Week> {
                    WeekScreen(
                        eventsRepository = eventsRepository,
                        deviceCalendarEventsCache = deviceEventsCache,
                        commandBringDay = commandBringDay,
                        navigateToHolidaysSettings = navigateToHolidaysSettings,
                        initiallySelectedDay = it.day,
                        navigateUp = navigateUp,
                        today = today,
                        now = now,
                    )
                }
                entry<Screen.Converter> {
                    ConverterScreen(
                        showAncientEvents = eventsRepository.iranAncient,
                        openNavigationRail = openNavigationRail,
                        navigateToAstronomy = { day -> backStack += Screen.Astronomy(day = day) },
                        navigateToCalendarsPrioritySettings = navigateToCalendarsPrioritySettings,
                        noBackStackAction = navigateUp.takeIf { atLaunchRoot },
                        today = today,
                    )
                }
                entry<Screen.Compass> {
                    CompassScreen(
                        openNavigationRail = openNavigationRail,
                        navigateToLevel = { backStack += Screen.Level },
                        navigateToMap = { backStack += Screen.Map() },
                        noBackStackAction = navigateUp.takeIf { atLaunchRoot },
                        today = today,
                        now = now,
                    )
                }
                entry<Screen.Level> {
                    LevelScreen(
                        navigateUp = navigateUp,
                        navigateToCompass = { backStack += Screen.Compass },
                    )
                }
                entry<Screen.Astronomy> {
                    AstronomyScreen(
                        openNavigationRail = openNavigationRail,
                        navigateToMap = { time -> backStack += Screen.Map(time = time) },
                        initialTime =
                            rememberSaveable {
                                it.day?.toGregorianCalendar()?.timeInMillis
                                    ?: System.currentTimeMillis()
                            },
                        today = today,
                        noBackStackAction = navigateUp.takeIf { atLaunchRoot },
                    )
                }
                entry<Screen.Map> {
                    MapScreen(
                        navigateUp = navigateUp,
                        fromSettings = it.fromSettings,
                        initialTime = remember { it.time ?: System.currentTimeMillis() },
                        today = today,
                    )
                }
                entry<Screen.Settings> {
                    SettingsScreen(
                        hasEvents = !eventsRepository.isEmpty,
                        openNavigationRail = openNavigationRail,
                        deviceEventsCache = deviceEventsCache,
                        navigateToMap = { backStack += Screen.Map(fromSettings = true) },
                        initialTab = it.tab,
                        destination = it.settings,
                        destinationItem = it.settingsItem,
                    )
                }
                entry<Screen.About> {
                    AboutScreen(
                        hasIranEvents = eventsRepository.iranHolidays || eventsRepository.iranOthers,
                        openNavigationRail = openNavigationRail,
                        navigateToLicenses = { backStack += Screen.Licenses },
                        navigateToDeviceInformation = { backStack += Screen.Device },
                    )
                }
                entry<Screen.Licenses> { LicensesScreen(navigateUp = navigateUp) }
                entry<Screen.Device> { DeviceInformationScreen(navigateUp = navigateUp) }
            }
        // Keep each section's saveable state even while its entries are off screen.
        val entries =
            stacks.mapValues { (_, stack) ->
                rememberDecoratedNavEntries(
                    backStack = stack,
                    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator<NavKey>()),
                    entryProvider = provider,
                )
            }
        CompositionLocalProvider(LocalScreenTransitions provides this) {
            NavDisplay(
                entries = sections.flatMap { entries.getValue(it) },
                onBack = navigateUp,
                predictivePopTransitionSpec = {
                    ContentTransform(
                        targetContentEnter = fadeIn(),
                        initialContentExit = fadeOut(),
                    )
                },
            )
        }
    }
}

private fun NavBackStack<NavKey>.popToRoot() {
    while (size > 1) removeAt(lastIndex)
}

internal fun <T> MutableList<T>.selectSection(destination: T) {
    if (last() == destination) return
    if (size > 1) removeAt(lastIndex)
    if (first() != destination) add(destination)
}

private sealed interface Screen : NavKey {
    @Serializable
    data object Calendar : Screen

    @Serializable
    data class Schedule(val day: Jdn) : Screen

    @Serializable
    data class Week(val day: Jdn) : Screen

    @Serializable
    data class Month(val day: Jdn) : Screen

    @Serializable
    data object Converter : Screen

    @Serializable
    data object Compass : Screen

    @Serializable
    data object Level : Screen

    @Serializable
    data class Astronomy(val day: Jdn? = null) : Screen

    @Serializable
    data class Map(
        val fromSettings: Boolean = false,
        val time: Long? = null,
    ) : Screen

    @Serializable
    data class Settings(
        val tab: SettingsTab = SettingsTab.entries[0],
        val settings: String? = null,
        val settingsItem: String? = null,
    ) : Screen

    @Serializable
    data object About : Screen

    @Serializable
    data object Licenses : Screen

    @Serializable
    data object Device : Screen

    @Serializable
    data object Exit : Screen // Not a screen but is on the navigation rail, so

    companion object {
        val navEntries =
            RailDestination.entries.associateWith {
                when (it) {
                    RailDestination.Calendar -> Calendar
                    RailDestination.Converter -> Converter
                    RailDestination.Compass -> Compass
                    RailDestination.Astronomy -> Astronomy()
                    RailDestination.Settings -> Settings()
                    RailDestination.About -> About
                    RailDestination.Exit -> Exit
                }
            }

        fun fromName(value: String?): Screen =
            when (Shortcut.fromName(value)) {
                Shortcut.CONVERTER -> Converter
                Shortcut.COMPASS -> Compass
                Shortcut.LEVEL -> Level
                Shortcut.ASTRONOMY -> Astronomy()
                Shortcut.MAP -> Map()
                null -> Calendar
            }
    }
}

// Unfortunately some dialogs reset status bar icons color, this fixes it
@Composable
fun FixStatusBarIconsColor() {
    val view = LocalView.current
    val isBackgroundColorLight = MaterialTheme.colorScheme.background.isLight
    LaunchedEffect(isBackgroundColorLight) {
        view.findDialogWindow()?.let { window ->
            WindowInsetsControllerCompat(window, view).isAppearanceLightStatusBars =
                isBackgroundColorLight
        }
    }
}

@Composable
internal fun NavigationRailHeader(now: Long, isDark: Boolean?, onToggle: (Boolean) -> Unit) {
    val coordinates = LocalContext.current.appSettings.location.coordinates
    NavigationRailHeader(Season.fromTimeInMillis(now, coordinates), isDynamicGrayscale(), isDark, onToggle)
}

@Composable
private fun LockOrientationForCompassAndLevel(backStack: NavBackStack<NavKey>) {
    val activity = LocalActivity.current
    val currentStack by rememberUpdatedState(backStack)
    LaunchedEffect(key1 = Unit) {
        var isLocked = false
        snapshotFlow { currentStack.lastOrNull() }.collect {
            when (it) {
                Screen.Compass, Screen.Level -> {
                    if (!isLocked) {
                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
                        isLocked = true
                    }
                }

                else -> {
                    if (isLocked) {
                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        isLocked = false
                    }
                }
            }
        }
    }
}
