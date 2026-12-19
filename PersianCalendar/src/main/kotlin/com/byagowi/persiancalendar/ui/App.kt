package com.byagowi.persiancalendar.ui

import android.content.pm.ActivityInfo
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalWideNavigationRail
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Season
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.systemDarkTheme
import com.byagowi.persiancalendar.global.systemLightTheme
import com.byagowi.persiancalendar.global.userSetTheme
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about
import com.byagowi.persiancalendar.shared.generated.resources.astronomy
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.compass
import com.byagowi.persiancalendar.shared.generated.resources.date_converter
import com.byagowi.persiancalendar.shared.generated.resources.exit
import com.byagowi.persiancalendar.shared.generated.resources.open_navigation_rail
import com.byagowi.persiancalendar.shared.generated.resources.season
import com.byagowi.persiancalendar.shared.generated.resources.settings
import com.byagowi.persiancalendar.shared.generated.resources.theme_dark
import com.byagowi.persiancalendar.shared.generated.resources.theme_light
import com.byagowi.persiancalendar.ui.about.AboutScreen
import com.byagowi.persiancalendar.ui.about.DeviceInformationScreen
import com.byagowi.persiancalendar.ui.about.LicensesScreen
import com.byagowi.persiancalendar.ui.astronomy.AstronomyScreen
import com.byagowi.persiancalendar.ui.calendar.CalendarScreen
import com.byagowi.persiancalendar.ui.calendar.ScheduleScreen
import com.byagowi.persiancalendar.ui.calendar.WeekScreen
import com.byagowi.persiancalendar.ui.calendar.monthview.MonthScreen
import com.byagowi.persiancalendar.ui.calendar.rememberDeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.common.DrawerArrowDrawable
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.compass.CompassScreen
import com.byagowi.persiancalendar.ui.converter.ConverterScreen
import com.byagowi.persiancalendar.ui.icons.astrologyIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.cancelIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.dateRangeIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.exploreIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.infoIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.modeNightIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.settingsIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.swapVerticalCircleIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.lightModeOutlinedIcon
import com.byagowi.persiancalendar.ui.level.LevelScreen
import com.byagowi.persiancalendar.ui.map.MapScreen
import com.byagowi.persiancalendar.ui.settings.SettingsScreen
import com.byagowi.persiancalendar.ui.settings.SettingsTab
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.isDynamicGrayscale
import com.byagowi.persiancalendar.ui.utils.findDialogWindow
import com.byagowi.persiancalendar.ui.utils.isLight
import com.byagowi.persiancalendar.ui.utils.navigationRailTopGradient
import com.byagowi.persiancalendar.ui.utils.usePersistentRail
import com.byagowi.persiancalendar.utils.preferences
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.stringResource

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
    val roots = remember(sections.first()) {
        (Screen.navEntries.map { it.first } - Screen.Exit + sections.first()).distinct()
    }
    val stacks = roots.associateWith { rememberNavBackStack(it) }
    val backStack = stacks.getValue(sections.last())
    val railState = rememberWideNavigationRailState()
    // Display time and provider invalidation have different lifetimes and causes.
    val now by rememberAppClock()
    LockOrientationForCompassAndLevel(backStack)
    Row(modifier) {
        AppNavigationRail(now, railState, backStack, finish) { destination ->
            if (sections.last() == destination) backStack.popToRoot()
            else sections.selectSection(destination)
        }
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
    val backStack = stacks.getValue(sections.last())
    val atLaunchRoot = sections.size == 1 && backStack.size == 1
    val today = remember(now) { Jdn.today() }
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
            backStack += Screen.Settings(
                tab = SettingsTab.InterfaceCalendar,
                settings = PREF_HOLIDAY_TYPES,
                settingsItem = item,
            )
        }
        val navigateToCalendarsPrioritySettings = {
            backStack += Screen.Settings(
                tab = SettingsTab.InterfaceCalendar,
                settings = PREF_MAIN_CALENDAR_KEY,
            )
        }
        val provider = entryProvider<NavKey> {
            entry<Screen.Calendar> {
                CalendarScreen(
                    deviceCalendarEventsCache = deviceEventsCache,
                    bringDayCommand = bringDayCommand,
                    clearBringDayCommand = { bringDayCommand = null },
                    openNavigationRail = openNavigationRail,
                    navigateToHolidaysSettings = navigateToHolidaysSettings,
                    navigateToSettingsLocationTabSetAthanAlarm = {
                        backStack += Screen.Settings(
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
                    navigateUp = navigateUp,
                    initiallySelectedDay = it.day,
                    today = today,
                    deviceCalendarEventsCache = deviceEventsCache,
                    commandBringDay = commandBringDay,
                )
            }
            entry<Screen.Schedule> {
                ScheduleScreen(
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
                    initialTime = rememberSaveable {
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
                    openNavigationRail = openNavigationRail,
                    navigateToLicenses = { backStack += Screen.Licenses },
                    navigateToDeviceInformation = { backStack += Screen.Device },
                )
            }
            entry<Screen.Licenses> { LicensesScreen(navigateUp = navigateUp) }
            entry<Screen.Device> { DeviceInformationScreen(navigateUp = navigateUp) }
        }
        // Keep each section's saveable state even while its entries are off screen.
        val entries = stacks.mapValues { (_, stack) ->
            rememberDecoratedNavEntries(
                backStack = stack,
                entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator<NavKey>()),
                entryProvider = provider,
            )
        }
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
        val navEntries = listOf(
            Triple(Calendar, dateRangeIcon, Res.string.calendar),
            Triple(Converter, swapVerticalCircleIcon, Res.string.date_converter),
            Triple(Compass, exploreIcon, Res.string.compass),
            Triple(Astronomy(), astrologyIcon, Res.string.astronomy),
            Triple(Settings(), settingsIcon, Res.string.settings),
            Triple(About, infoIcon, Res.string.about),
            Triple(Exit, cancelIcon, Res.string.exit),
        )

        fun fromName(value: String?): Screen = when (Shortcut.fromName(value)) {
            Shortcut.CONVERTER -> Converter
            Shortcut.COMPASS -> Compass
            Shortcut.LEVEL -> Level
            Shortcut.ASTRONOMY -> Astronomy()
            Shortcut.MAP -> Map()
            null -> Calendar
        }
    }
}

/** [androidx.compose.material3.tokens.NavigationRailExpandedTokens.ContainerWidthMinimum] **/
private val railWidth = 220.dp

@Composable
private fun AppNavigationRail(
    now: Long,
    railState: WideNavigationRailState,
    backStack: NavBackStack<NavKey>,
    finish: () -> Unit,
    selectSection: (Screen) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val startPadding = WindowInsets.safeDrawing.asPaddingValues()
        .calculateStartPadding(layoutDirection = LocalLayoutDirection.current)
    val persistent = LocalWindowInfo.current.containerDpSize.usePersistentRail
    val expanded = !persistent || railState.targetValue == WideNavigationRailValue.Expanded
    // Keep the animation running as Material moves the header into the modal window.
    val arrowFraction by animateFloatAsState(if (expanded) 1f else 0f)
    ModalWideNavigationRail(
        hideOnCollapse = !persistent,
        colors = run {
            val colors = WideNavigationRailDefaults.colors()
            colors.copy(
                containerColor = animateColor(colors.containerColor).value,
                contentColor = animateColor(colors.contentColor).value,
                modalContainerColor = animateColor(colors.modalContainerColor).value,
                modalScrimColor = animateColor(colors.modalScrimColor).value,
                modalContentColor = animateColor(colors.modalContentColor).value,
            )
        },
        state = railState,
        modifier = if (persistent) Modifier else Modifier.width(railWidth + startPadding),
        contentPadding = if (persistent) PaddingValues(top = 8.dp)
        else WideNavigationRailDefaults.ContentPadding,
        windowInsets = if (persistent) WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)
        else WindowInsets(),
    ) {
        if (expanded) FixStatusBarIconsColor()
        val gradientHeight = if (persistent) WindowInsets.safeDrawing.getTop(LocalDensity.current) else null
        Column(Modifier.navigationRailTopGradient(gradientHeight)) {
            if (persistent) {
                val title = stringResource(
                    if (expanded) Res.string.close else Res.string.open_navigation_rail,
                )
                IconButton(
                    onClick = { coroutineScope.launch { railState.toggle() } },
                    modifier = Modifier
                        .padding(start = startPadding + 24.dp, bottom = 8.dp)
                        .semantics { contentDescription = title },
                ) {
                    DrawerArrowDrawable(fraction = arrowFraction.coerceIn(0f, 1f))
                }
            }
            BoxWithConstraints {
                // Material reserves 20 dp at the start, 32 dp inside the indicator and 32 dp for the icon and gap.
                val labelModifier = if (expanded) {
                    Modifier.width((maxWidth - startPadding - 84.dp).coerceAtLeast(0.dp))
                } else Modifier
                val scrollState = rememberScrollState()
                Column(
                    Modifier
                        .padding(start = startPadding)
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (expanded) Box(
                        Modifier
                            .semantics(mergeDescendants = true) { this.hideFromAccessibility() }
                            .clearAndSetSemantics {},
                    ) {
                        NavigationRailSeasonsPager(now)
                        NavigationRailDarkModeToggle()
                    }
                    val defaultColors = WideNavigationRailItemDefaults.colors()
                    val colors = defaultColors.copy(
                        selectedIconColor = animateColor(defaultColors.selectedIconColor).value,
                        selectedTextColorTopIconPosition = animateColor(defaultColors.selectedTextColorTopIconPosition).value,
                        selectedTextColorStartIconPosition = animateColor(defaultColors.selectedTextColorStartIconPosition).value,
                        selectedIndicatorColor = animateColor(defaultColors.selectedIndicatorColor).value,
                        unselectedIconColor = animateColor(defaultColors.unselectedIconColor).value,
                        unselectedTextColor = animateColor(defaultColors.unselectedTextColor).value,
                        disabledIconColor = animateColor(defaultColors.disabledIconColor).value,
                        disabledTextColor = animateColor(defaultColors.disabledTextColor).value,
                    )
                    Screen.navEntries.forEach { [screen, icon, titleRes] ->
                        WideNavigationRailItem(
                            icon = { Icon(imageVector = icon, contentDescription = null) },
                            colors = colors,
                            railExpanded = expanded,
                            label = {
                                Text(
                                    text = stringResource(titleRes),
                                    modifier = labelModifier,
                                    maxLines = 1,
                                    fontSize = LocalTextStyle.current.fontSize,
                                    autoSize = TextAutoSize.StepBased(
                                        minFontSize = 6.sp,
                                        maxFontSize = LocalTextStyle.current.fontSize,
                                    ),
                                )
                            },
                            selected = screen.javaClass == backStack.lastOrNull()?.javaClass,
                            onClick = {
                                if (screen == Screen.Exit) finish() else coroutineScope.launch {
                                    railState.collapse()
                                    selectSection(screen)
                                }
                            },
                        )
                    }
                }
                ScrollShadow(scrollState)
            }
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
private fun NavigationRailSeasonsPager(now: Long) {
    val actualSeason = Season.fromTimeInMillis(now, coordinates).ordinal
    val pageSize = 200
    val pagerState = rememberPagerState(pageSize / 2 + actualSeason, pageCount = { pageSize })
    LaunchedEffect(actualSeason) { pagerState.animateScrollToPage(pageSize / 2 + actualSeason) }

    val isDynamicGrayscale = isDynamicGrayscale()
    val imageFilter = remember(isDynamicGrayscale) {
        if (!isDynamicGrayscale) null
        // Consider gray scale themes of Android 14
        // And apply a gray scale filter https://stackoverflow.com/a/75698731
        else ColorFilter.colorMatrix(ColorMatrix().also { it.setToSaturation(0f) })
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier
            .padding(top = 10.dp, bottom = 10.dp, start = 20.dp)
            .clip(MaterialTheme.shapes.extraLarge),
        pageSpacing = 8.dp,
    ) {
        val season = Season.entries[it % 4]
        Image(
            bitmap = imageResource(season.imageRes),
            contentScale = ContentScale.FillWidth,
            contentDescription = "${stringResource(Res.string.season)}$spacedColon${
                stringResource(season.nameStringRes)
            }",
            colorFilter = imageFilter,
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge),
        )
    }
}

@Composable
private fun BoxScope.NavigationRailDarkModeToggle() {
    // If current theme is default theme, isDark is null so no toggle is shown also
    val isDark = userSetTheme.isDark ?: return
    val context = LocalContext.current
    Crossfade(
        targetState = if (isDark) lightModeOutlinedIcon else modeNightIcon,
        modifier = Modifier
            .semantics { this.hideFromAccessibility() }
            .padding(bottom = 20.dp, end = 8.dp)
            .align(Alignment.BottomEnd)
            .clickable(
                indication = ripple(bounded = false),
                interactionSource = null,
                onClick = {
                    val systemTheme = if (isDark) systemLightTheme else systemDarkTheme
                    context.preferences.edit {
                        putString(PREF_THEME, systemTheme.key)
                        putString(
                            if (isDark) PREF_SYSTEM_DARK_THEME else PREF_SYSTEM_LIGHT_THEME,
                            userSetTheme.key,
                        )
                    }
                },
            )
            .background(
                animateColor(MaterialTheme.colorScheme.surface.copy(alpha = .5f)).value,
                MaterialTheme.shapes.extraLarge,
            )
            .padding(8.dp),
    ) {
        val tint by animateColor(MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) .9f else .6f))
        Icon(
            it,
            stringResource(
                if (isDark) Res.string.theme_dark else Res.string.theme_light,
            ),
            tint = tint,
        )
    }
}

@Composable
private fun LockOrientationForCompassAndLevel(backStack: NavBackStack<NavKey>) {
    val activity = LocalActivity.current
    val currentStack by rememberUpdatedState(backStack)
    LaunchedEffect(key1 = Unit) {
        var isLocked = false
        snapshotFlow { currentStack.lastOrNull() }.collect {
            when (it) {
                Screen.Compass, Screen.Level -> if (!isLocked) {
                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
                    isLocked = true
                }

                else -> if (isLocked) {
                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    isLocked = false
                }
            }
        }
    }
}
