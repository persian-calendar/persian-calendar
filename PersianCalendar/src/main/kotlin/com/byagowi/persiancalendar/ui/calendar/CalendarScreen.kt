package com.byagowi.persiancalendar.ui.calendar

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.byagowi.persiancalendar.BuildConfig
import com.byagowi.persiancalendar.DEFAULT_NOTIFY_DATE
import com.byagowi.persiancalendar.LAST_CHOSEN_TAB_KEY
import com.byagowi.persiancalendar.PREF_DISMISSED_TIMES
import com.byagowi.persiancalendar.PREF_LAST_APP_VISIT_VERSION
import com.byagowi.persiancalendar.PREF_NOTIFY_DATE
import com.byagowi.persiancalendar.PREF_NOTIFY_IGNORED
import com.byagowi.persiancalendar.PREF_OUTDATED_SHOWN
import com.byagowi.persiancalendar.PREF_SHOW_DEVICE_CALENDAR_EVENTS
import com.byagowi.persiancalendar.PREF_SHOW_WEEK_OF_YEAR_NUMBER
import com.byagowi.persiancalendar.PREF_SWIPE_DOWN_ACTION
import com.byagowi.persiancalendar.PREF_SWIPE_UP_ACTION
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.ask_calendar_permission
import com.byagowi.persiancalendar.shared.generated.resources.ask_user_to_set_location
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.enable_exact_alarm_permission
import com.byagowi.persiancalendar.shared.generated.resources.enable_notification
import com.byagowi.persiancalendar.shared.generated.resources.events
import com.byagowi.persiancalendar.shared.generated.resources.exempt_from_battery_optimizations
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.shared.generated.resources.yes
import com.byagowi.persiancalendar.ui.LocalAppearance
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.LocalWeekPreferences
import com.byagowi.persiancalendar.ui.astronomy.PlanetaryHoursDialog
import com.byagowi.persiancalendar.ui.booleanPreference
import com.byagowi.persiancalendar.ui.calendar.calendarpager.CalendarPager
import com.byagowi.persiancalendar.ui.calendar.calendarpager.applyOffset
import com.byagowi.persiancalendar.ui.calendar.calendarpager.calendarPagerState
import com.byagowi.persiancalendar.ui.calendar.calendarpager.homeCalendarPagerSize
import com.byagowi.persiancalendar.ui.calendar.calendarpager.pageForMonthsDistance
import com.byagowi.persiancalendar.ui.calendar.reports.MonthPrayerTimes
import com.byagowi.persiancalendar.ui.calendar.shiftwork.ShiftWorkDialog
import com.byagowi.persiancalendar.ui.calendar.times.TimesTab
import com.byagowi.persiancalendar.ui.calendar.yearview.YearActions
import com.byagowi.persiancalendar.ui.calendar.yearview.YearView
import com.byagowi.persiancalendar.ui.calendar.yearview.YearViewCommand
import com.byagowi.persiancalendar.ui.calendar.yearview.yearSubtitle
import com.byagowi.persiancalendar.ui.calendar.yearview.yearViewIsInYearSelection
import com.byagowi.persiancalendar.ui.calendar.yearview.yearViewLazyListState
import com.byagowi.persiancalendar.ui.calendar.yearview.yearViewOffset
import com.byagowi.persiancalendar.ui.common.AskForCalendarPermissionDialog
import com.byagowi.persiancalendar.ui.common.CalendarsOverview
import com.byagowi.persiancalendar.ui.common.DatePickerDialog
import com.byagowi.persiancalendar.ui.common.NavigationMenuArrow
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.ThreeDotsDropdownMenu
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import com.byagowi.persiancalendar.ui.touchExplorationEnabled
import com.byagowi.persiancalendar.ui.utils.FoldPanes
import com.byagowi.persiancalendar.ui.utils.enabledCalendarsWithDefault
import com.byagowi.persiancalendar.ui.utils.expandedSearchTopGradient
import com.byagowi.persiancalendar.ui.utils.materialCornerExtraLargeNoBottomEnd
import com.byagowi.persiancalendar.ui.utils.materialCornerExtraLargeTop
import com.byagowi.persiancalendar.ui.utils.performLongPress
import com.byagowi.persiancalendar.ui.utils.rememberSeparatingFold
import com.byagowi.persiancalendar.ui.utils.useCalendarPanes
import com.byagowi.persiancalendar.utils.AddEventData
import com.byagowi.persiancalendar.utils.addEvent
import com.byagowi.persiancalendar.utils.dismissAlarmPrompt
import com.byagowi.persiancalendar.utils.getEnabledAlarms
import com.byagowi.persiancalendar.utils.hasAnyWidgetUpdateRecently
import com.byagowi.persiancalendar.utils.isAlarmPromptDismissed
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.millisOn
import com.byagowi.persiancalendar.utils.monthFormatForSecondaryCalendar
import com.byagowi.persiancalendar.utils.monthName
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.requestExactAlarmAccess
import com.byagowi.persiancalendar.utils.saveSecondaryCalendar
import com.byagowi.persiancalendar.utils.shouldOfferTimesSetup
import com.byagowi.persiancalendar.utils.viewEvent
import io.github.persiancalendar.calendar.AbstractDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.util.GregorianCalendar

@Composable
fun SharedTransitionScope.CalendarScreen(
    eventsRepository: EventsRepository,
    deviceCalendarEventsCache: DeviceCalendarEventsCache,
    bringDayCommand: Jdn?,
    clearBringDayCommand: () -> Unit,
    openNavigationRail: () -> Unit,
    navigateToSchedule: (Jdn) -> Unit,
    navigateToMonthView: (Jdn) -> Unit,
    navigateToHolidaysSettings: (item: String?) -> Unit,
    navigateToSettingsLocationTab: () -> Unit,
    navigateToSettingsLocationTabSetAthanAlarm: () -> Unit,
    navigateToCalendarsPrioritySettings: () -> Unit,
    navigateToAstronomy: (Jdn) -> Unit,
    navigateToWeek: (Jdn) -> Unit,
    today: Jdn,
    now: Long,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    val settings = LocalContext.current.appSettings
    val shiftWorkSettings = settings.shiftWork
    val deviceCalendarSettings = settings.deviceCalendars
    val calendarSettings = LocalCalendars.current
    val mainCalendar = calendarSettings.mainCalendar
    val enabledCalendars = calendarSettings.enabledCalendars
    val isGradient = LocalAppearance.current.isGradient
    val [coordinates, cityName] = settings.location
    val isTalkBackEnabled = touchExplorationEnabled()
    var selectedDay by rememberSaveable { mutableStateOf(today) }
    var isHighlighted by rememberSaveable { mutableStateOf(false) }

    fun Jdn.pagerMonthsDistance() = -mainCalendar.getMonthsDistance(baseJdn = today, toJdn = this)
    val calendarPagerState = calendarPagerState(bringDayCommand?.pagerMonthsDistance() ?: 0)
    val selectedMonthOffset = -applyOffset(calendarPagerState.currentPage)
    val coroutineScope = rememberCoroutineScope()
    val bringDay: BringDay = { jdn: Jdn, highlight: Boolean, immediate: Boolean ->
        isHighlighted = highlight
        selectedDay = jdn
        val page = pageForMonthsDistance(jdn.pagerMonthsDistance())
        if (calendarPagerState.currentPage != page)
            coroutineScope.launch {
                if (immediate)
                    calendarPagerState.scrollToPage(page)
                else
                    calendarPagerState.animateScrollToPage(page)
            }
    }
    bringDayCommand?.let {
        bringDay(it, it != today, true)
        clearBringDayCommand()
    }
    if (!isHighlighted && selectedDay != today) selectedDay = today

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var addAction by remember { mutableStateOf({}) }
    val addEvent = addEvent(deviceCalendarEventsCache::refresh, snackbarHostState)
    val viewEvent = viewEvent(deviceCalendarEventsCache::refresh)
    val fold = rememberSeparatingFold()
    val usePanes = fold != null || LocalWindowInfo.current.containerDpSize.useCalendarPanes

    val density = LocalDensity.current

    var fabPlaceholderHeight by remember { mutableStateOf<Dp?>(null) }

    val swipeUpActions =
        remember {
            mapOf(
                SwipeUpAction.Schedule to { navigateToSchedule(selectedDay) },
                SwipeUpAction.WeekView to { navigateToWeek(selectedDay) },
                SwipeUpAction.None to { bringDay(selectedDay - 7, true, false) },
            )
        }

    var isInSearch by rememberSaveable { mutableStateOf(false) }
    var yearViewCalendar by rememberSaveable { mutableStateOf<Calendar?>(null) }
    var isYearView by rememberSaveable { mutableStateOf(false) }
    var isCalendarPagerVisible by remember(usePanes) { mutableStateOf(true) }
    val backButtonFraction =
        remember { mutableFloatStateOf(if (isYearView || !isCalendarPagerVisible) 1f else 0f) }
    var isAddEventBoxEnabled by remember { mutableStateOf(false) }
    LaunchedEffect(isYearView, isAddEventBoxEnabled, isCalendarPagerVisible) {
        animate(
            initialValue = backButtonFraction.floatValue,
            targetValue = if (isYearView || isAddEventBoxEnabled || !isCalendarPagerVisible) 1f else 0f,
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
        ) { value, _ -> backButtonFraction.floatValue = value }
    }
    val yearViewLazyListState =
        if (isYearView)
            yearViewLazyListState(
                today,
                selectedMonthOffset,
                yearViewCalendar ?: mainCalendar,
            )
        else
            null
    val yearViewScale = if (isYearView) rememberSaveable { mutableFloatStateOf(1f) } else null

    val swipeDownActions =
        remember {
            mapOf(
                SwipeDownAction.MonthView to { navigateToMonthView(selectedDay) },
                SwipeDownAction.YearView to {
                    isInSearch = false
                    isYearView = true
                },
                SwipeDownAction.None to { bringDay(selectedDay + 7, true, false) },
            )
        }

    val swipes by rememberSwipePreferences()
    fun swipe(up: Boolean) {
        if (up)
            swipeUpActions[swipes.up]?.invoke()
        else
            swipeDownActions[swipes.down]?.invoke()
    }

    var removeThirdTab by remember { mutableStateOf(false) }
    val isTablet = LocalResources.current.getBoolean(R.bool.is_tablet)
    val tabs =
        listOfNotNull(
            (DetailsTab.Calendar to @Composable { _: List<CalendarEvent<*>>, _: Boolean ->
                CalendarsTab(
                    showAncientEvents = eventsRepository.iranAncient,
                    selectedDay = selectedDay,
                    today = today,
                    navigateToAstronomy = navigateToAstronomy,
                    navigateToCalendarsPrioritySettings = navigateToCalendarsPrioritySettings,
                    topPadding = (if (deviceCalendarSettings.enabled && isTablet) 0 else 8).dp,
                )
            }).takeIf { enabledCalendars.size > 1 },
            (DetailsTab.Events to @Composable { appointments: List<CalendarEvent<*>>, isLoading: Boolean ->
                Column {
                    SelectedDayEvents(selectedDay, appointments.isEmpty(), isLoading) { modifier ->
                        DayEvents(appointments, navigateToHolidaysSettings, viewEvent, modifier, compact = false)
                    }

//        if (PREF_HOLIDAY_TYPES !in context.preferences && language.isIranExclusive) {
//            Spacer(Modifier.height(16.dp))
//            EncourageActionLayout(
//                header = stringResource(R.string.warn_if_events_not_set),
//                discardAction = {
//                    context.preferences.edit {
//                        putStringSet(PREF_HOLIDAY_TYPES, EventsRepository.iranDefault)
//                    }
//                },
//                acceptAction = { navigateToHolidaysSettings(null) },
//            )
//        } else
                    if (!deviceCalendarSettings.enabled) {
                        val context = LocalContext.current
                        if (PREF_SHOW_DEVICE_CALENDAR_EVENTS !in context.preferences) {
                            var showDialog by remember { mutableStateOf(false) }
                            if (showDialog) AskForCalendarPermissionDialog { showDialog = false }

                            EncourageActionLayout(
                                header = stringResource(Res.string.ask_calendar_permission),
                                discardAction = {
                                    context.preferences.edit {
                                        putBoolean(
                                            PREF_SHOW_DEVICE_CALENDAR_EVENTS,
                                            false,
                                        )
                                    }
                                },
                                acceptButton = stringResource(Res.string.yes),
                                acceptAction = { showDialog = true },
                            )
                        }
                    }
                }
//                        if (when {
//                                eventsRepository.iranOthers -> true
//                                eventsRepository.iranHolidays && appointments.isNotEmpty() -> true
//                                else -> false
//                            } && !isTalkBackEnabled
//                        ) {
//                            var showDialog by rememberSaveable { mutableStateOf(false) }
//                            if (showDialog) NoteOnAppointments(
//                                onDismissRequest = { showDialog = false },
//                            )
//                            Icon(
//                                imageVector = Icons.AutoMirrored.Default.Help,
//                                contentDescription = null,
//                                modifier = Modifier
//                                    .size(36.dp)
//                                    .padding(start = 8.dp)
//                                    .clickable { showDialog = true },
//                                tint = MaterialTheme.colorScheme.primary,
//                            )
//                        }
            }).takeIf {
                !eventsRepository.isEmpty || shiftWorkSettings.records.isNotEmpty() || isTablet
            },
            (DetailsTab.Times to @Composable { _: List<CalendarEvent<*>>, _: Boolean ->
                if (coordinates != null)
                    TimesTab(
                        cityName = cityName,
                        settings = settings.prayerSettings,
                        navigateToSettingsLocationTab = navigateToSettingsLocationTab,
                        navigateToAstronomy = navigateToAstronomy,
                        coordinates = coordinates,
                        selectedDay = selectedDay,
                        now = now,
                        today = today,
                    )
                else
                    Column {
                        EncourageActionLayout(
                            modifier = Modifier.padding(vertical = 16.dp),
                            header = stringResource(Res.string.ask_user_to_set_location),
                            discardAction = {
                                context.preferences.edit { putBoolean(PREF_DISMISSED_TIMES, true) }
                                removeThirdTab = true
                            },
                            acceptAction = navigateToSettingsLocationTab,
                            hideOnAccept = false,
                        )
                    }
            }).takeIf {
                !removeThirdTab && (coordinates != null || context.preferences.shouldOfferTimesSetup(language))
            },
        ).toMap()
    val isButtonsMode = deviceCalendarSettings.enabled || tabs.isEmpty() || isTablet
    var preferredTab by rememberSaveable {
        val lastChosenIndex = context.preferences.getInt(LAST_CHOSEN_TAB_KEY, 0)
        mutableStateOf(DetailsTab.entries.getOrNull(lastChosenIndex))
    }
    val selectedTab =
        preferredTab?.takeIf { it in tabs } ?: run {
            if (isButtonsMode) null else tabs.keys.firstOrNull()
        }

    val keyboardFocus = remember { FocusRequester() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var keyboardSearch by remember { mutableStateOf(false) }
    if (!isYearView && !isInSearch && !isAddEventBoxEnabled && isCalendarPagerVisible) {
        CalendarShortcuts(rtl)
        LaunchedEffect(Unit) { keyboardFocus.requestFocus() }
    }
    Scaffold(
        modifier =
            modifier.onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || event.nativeKeyEvent.repeatCount > 0 || isYearView || isAddEventBoxEnabled ||
                    event.isAltPressed || event.isMetaPressed || event.isShiftPressed
                )
                    return@onKeyEvent false
                if (isInSearch) {
                    if (event.key != Key.Escape) return@onKeyEvent false
                    isInSearch = false
                } else if (event.isCtrlPressed) {
                    when (event.key) {
                        Key.F -> {
                            keyboardSearch = true
                            isInSearch = true
                        }

                        Key.T -> {
                            yearViewCalendar = null
                            bringDay(today, false, false)
                        }

                        Key.N -> {
                            addEvent(AddEventData.fromJdn(selectedDay, mainCalendar, calendarText))
                        }
                        else -> {
                            return@onKeyEvent false
                        }
                    }
                } else {
                    when (event.key) {
                        Key.W -> navigateToWeek(selectedDay)
                        Key.M -> navigateToMonthView(selectedDay)
                        Key.Y -> isYearView = true
                        Key.A -> navigateToSchedule(selectedDay)
                        else -> return@onKeyEvent false
                    }
                }
                true
            },
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            var toolbarHeight by remember { mutableStateOf(0.dp) }
            CalendarSearchBar(isInSearch) { isInSearchValue ->
                Box(
                    modifier =
                        (if (isInSearchValue || isYearView) {
                            if (toolbarHeight > 0.dp) {
                                Modifier.requiredHeight(toolbarHeight)
                            } else {
                                Modifier
                            }
                        } else {
                            Modifier.onSizeChanged {
                                toolbarHeight = with(density) { it.height.toDp() }
                            }
                        }).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isInSearchValue)
                        Search(
                            requestFocus = keyboardSearch,
                            closeSearch = { isInSearch = false },
                            enabledEvents =
                                remember(today, eventsRepository) {
                                    eventsRepository.getEnabledEvents(today)
                                },
                            bringEvent = { bringDay(it.searchDate(today, selectedMonthOffset), true, true) },
                        ) { query ->
                            deviceCalendarEventsCache.rememberDeviceCalendarSearch(query, today).data
                        }
                    else
                        Toolbar(
                            openNavigationRail = openNavigationRail,
                            swipeUpActions = swipeUpActions,
                            swipeDownActions = swipeDownActions,
                            openSearch = {
                                keyboardSearch = false
                                isInSearch = true
                            },
                            yearViewLazyListState = yearViewLazyListState,
                            yearViewScale = yearViewScale,
                            isYearView = isYearView,
                            onIsYearViewChange = { isYearView = it },
                            backButtonFraction = backButtonFraction,
                            isAddEventBoxEnabled = isAddEventBoxEnabled,
                            onAddEventBoxEnabledChange = { isAddEventBoxEnabled = it },
                            yearViewCalendar = yearViewCalendar,
                            onYearViewCalendarChange = { yearViewCalendar = it },
                            today = today,
                            now = now,
                            hasToolbarHeight = toolbarHeight > 0.dp,
                            selectedMonthOffset = selectedMonthOffset,
                            isHighlighted = isHighlighted,
                            selectedDay = selectedDay,
                            bringDay = bringDay,
                            canToggleCalendarPager = isButtonsMode && !usePanes,
                            toggleCalendarPager = { isCalendarPagerVisible = !isCalendarPagerVisible },
                            isCalendarPagerVisible = isCalendarPagerVisible,
                        )
                }
            }
        },
        floatingActionButton = {
            val windowHeightPx =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    LocalActivity.current
                        ?.windowManager
                        ?.currentWindowMetrics
                        ?.bounds
                        ?.height()
                } else {
                    null
                }

            val isCurrentDestination =
                run {
                    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
                    lifecycle.isAtLeast(Lifecycle.State.RESUMED)
                }
            AddEventButton(
                visible =
                    !isYearView && (selectedTab == DetailsTab.Events || isButtonsMode) &&
                        when (selectedTab) {
                            DetailsTab.Events, null -> true
                            else -> false
                        },
                modifier =
                    Modifier
                        .padding(end = 8.dp)
                        .onGloballyPositioned {
                            if (windowHeightPx != null)
                                fabPlaceholderHeight = with(density) {
                                    (windowHeightPx - it.positionInWindow().y).toDp()
                                } + 4.dp
                        }.renderInSharedTransitionScopeOverlay(
                            renderInOverlay = { isCurrentDestination && isTransitionActive },
                        ),
                isGradient = isGradient,
                onClick = {
                    if (!isButtonsMode || ((isTalkBackEnabled || !deviceCalendarSettings.enabled) && !isAddEventBoxEnabled)) {
                        addEvent(AddEventData.fromJdn(selectedDay, mainCalendar, calendarText))
                    } else {
                        addAction()
                    }
                },
            )
        },
    ) { paddingValues ->
        // Record the visit; provider loading owns its own lifecycle.
        LaunchedEffect(Unit) {
            context.preferences.edit {
                putInt(PREF_LAST_APP_VISIT_VERSION, BuildConfig.VERSION_CODE)
            }
        }
        val bottomPadding = paddingValues.calculateBottomPadding()
        BoxWithConstraints(
            Modifier
                .padding(top = paddingValues.calculateTopPadding())
                .then(
                    if (usePanes)
                        Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Start),
                        )
                    else
                        Modifier,
                ),
        ) {
            val maxWidth = this.maxWidth
            val maxHeight = this.maxHeight
            val pagerSize = homeCalendarPagerSize(usePanes, maxWidth, maxHeight, bottomPadding)

            AnimatedContent(
                targetState = isYearView,
                transitionSpec = {
                    val direction =
                        if (targetState)
                            AnimatedContentTransitionScope.SlideDirection.Down
                        else
                            AnimatedContentTransitionScope.SlideDirection.Up
                    slideIntoContainer(
                        towards = direction,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    ).togetherWith(slideOutOfContainer(direction))
                },
            ) { isYearViewState ->
                if (isYearViewState && yearViewLazyListState != null && yearViewScale != null)
                    YearView(
                        eventsRepository = eventsRepository,
                        selectedDay = selectedDay,
                        selectedMonthOffset = selectedMonthOffset,
                        closeYearView = { isYearView = false },
                        lazyListState = yearViewLazyListState,
                        scale = yearViewScale,
                        maxWidth = maxWidth,
                        yearViewCalendar = yearViewCalendar,
                        onYearViewCalendarChange = { yearViewCalendar = it },
                        maxHeight = maxHeight,
                        deviceCalendarEventsCache = deviceCalendarEventsCache,
                        bottomPadding =
                            bottomPadding
                                // For screens without navigation bar, at least make sure it has some bottom padding
                                .coerceAtLeast(24.dp),
                        today = today,
                        modifier =
                            Modifier.graphicsLayer {
                                alpha = backButtonFraction.floatValue.coerceIn(0f, 1f)
                            },
                    ) { calendar, monthsDistance ->
                        if (mainCalendar == calendar) {
                            coroutineScope.launch {
                                calendarPagerState.scrollToPage(
                                    pageForMonthsDistance(-monthsDistance),
                                )
                            }
                        } else {
                            val date =
                                calendar.getMonthStartFromMonthsDistance(
                                    baseJdn = today,
                                    monthsDistance = monthsDistance,
                                )
                            bringDay(Jdn(date), true, true)
                        }
                    }

                if (!isYearViewState) {
                    @Composable
                    fun Details(detailsModifier: Modifier) =
                        Details(
                            eventsRepository = eventsRepository,
                            selectedTab = selectedTab,
                            isTablet = isTablet,
                            onSelectedTabChange = {
                                preferredTab = it
                                context.preferences.edit {
                                    putInt(LAST_CHOSEN_TAB_KEY, it?.ordinal ?: -1)
                                }
                            },
                            selectedDay = selectedDay,
                            onAddActionChange = { addAction = it },
                            bringDay = bringDay,
                            today = today,
                            now = now,
                            viewEvent = viewEvent,
                            addEvent = addEvent,
                            snackbarHostState = snackbarHostState,
                            isAddEventBoxEnabled = isAddEventBoxEnabled,
                            onAddEventBoxEnabledChange = { isAddEventBoxEnabled = it },
                            fabPlaceholderHeight = fabPlaceholderHeight,
                            deviceCalendarEventsCache = deviceCalendarEventsCache,
                            navigateToHolidaysSettings = navigateToHolidaysSettings,
                            numeral = numeral,
                            workTitle = shiftWorkSettings::workTitle,
                            onSwipe = ::swipe,
                            modifier = detailsModifier,
                            isButtonsMode = isButtonsMode,
                            tabs = tabs,
                        )

                    @Composable
                    fun CalendarPager(pagerModifier: Modifier, size: DpSize = pagerSize) =
                        CalendarPager(
                            eventsRepository = eventsRepository,
                            selectedDay = selectedDay,
                            isHighlighted = isHighlighted,
                            deviceCalendarEventsCache = deviceCalendarEventsCache,
                            changeSelectedDay = { day: Jdn ->
                                isHighlighted = true
                                selectedDay = day
                            },
                            today = today,
                            calendarPagerState = calendarPagerState,
                            yearViewCalendar = yearViewCalendar,
                            addEvent = addEvent,
                            suggestedPagerSize = size,
                            navigateToWeek = navigateToWeek,
                            modifier =
                                pagerModifier
                                    .focusRequester(keyboardFocus)
                                    .onKeyEvent { event ->
                                        if (event.type != KeyEventType.KeyDown || !event.nativeKeyEvent.hasNoModifiers() || isInSearch || isAddEventBoxEnabled) return@onKeyEvent false
                                        val anchor =
                                            if (selectedDay.pagerMonthsDistance() == -selectedMonthOffset) {
                                                selectedDay
                                            } else {
                                                Jdn(
                                                    mainCalendar.getMonthStartFromMonthsDistance(
                                                        today,
                                                        selectedMonthOffset,
                                                    ),
                                                )
                                            }
                                        val target =
                                            keyboardDay(event.key, rtl, anchor, mainCalendar)
                                                ?: return@onKeyEvent false
                                        if (applyOffset(target.pagerMonthsDistance()) in 0..<calendarPagerState.pageCount) {
                                            bringDay(target, true, false)
                                        }
                                        true
                                    }.focusable()
                                    .detectSwipe { ::swipe },
                        )

                    if (fold != null)
                        FoldPanes(
                            fold = fold,
                            first = {
                                BoxWithConstraints(
                                    Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    val width = this.maxWidth.coerceAtMost(560.dp)
                                    val height = (this.maxHeight - bottomPadding).coerceIn(0.dp, width)
                                    CalendarPager(Modifier.size(width, height), DpSize(width, height))
                                }
                            },
                            second = { ScreenSurface { Details(Modifier.fillMaxSize()) } },
                        )
                    else
                        CalendarPanes(
                            wide = usePanes,
                            pagerSize = pagerSize,
                            availableHeight = maxHeight,
                            gridVisible = isCalendarPagerVisible,
                            modifier = if (usePanes) Modifier else Modifier.clip(materialCornerExtraLargeTop()),
                            grid = { CalendarPager(it) },
                            details = { modifier ->
                                if (usePanes)
                                    ScreenSurface(
                                        modifier = modifier,
                                        shape = materialCornerExtraLargeNoBottomEnd(),
                                        drawBehindSurface = false,
                                    ) {
                                        Details(
                                            Modifier.fillMaxHeight().windowInsetsPadding(
                                                WindowInsets.safeDrawing.only(WindowInsetsSides.End),
                                            )
                                        )
                                    }
                                else
                                    ScreenSurface(
                                        workaroundClipBug = true,
                                        mayNeedDragHandleToDivide = true,
                                    ) { Details(modifier) }
                            },
                        )
                }
            }
        }
    }

    LaunchedEffect(today, eventsRepository) {
        if (mainCalendar == Calendar.SHAMSI && eventsRepository.iranOthers && !today.isYearSupportedOnApp && language.isIranExclusive) {
            val preferences = context.preferences
            if (PREF_OUTDATED_SHOWN !in preferences) {
                snackbarHostState.showSnackbar(
                    message = "تقویم بروز نیست و مناسبتی در این سال نمایش نمی‌دهد، اگر بروزرسانی وجود ندارد احتمالاً باید برنامه‌ای دیگر استفاده کنید",
                    duration = SnackbarDuration.Long,
                    withDismissAction = true,
                )
                preferences.edit { putBoolean(PREF_OUTDATED_SHOWN, true) }
            }
        }
    }
}

private typealias BringDay = (day: Jdn, highlight: Boolean, immediate: Boolean) -> Unit

@Composable
private fun Details(
    eventsRepository: EventsRepository,
    selectedDay: Jdn,
    onAddActionChange: (() -> Unit) -> Unit,
    bringDay: BringDay,
    today: Jdn,
    now: Long,
    addEvent: (AddEventData) -> Unit,
    viewEvent: (CalendarEvent.DeviceCalendarEvent) -> Unit,
    snackbarHostState: SnackbarHostState,
    fabPlaceholderHeight: Dp?,
    isAddEventBoxEnabled: Boolean,
    onAddEventBoxEnabledChange: (Boolean) -> Unit,
    deviceCalendarEventsCache: DeviceCalendarEventsCache,
    isTablet: Boolean,
    tabs: Map<DetailsTab, @Composable (List<CalendarEvent<*>>, Boolean) -> Unit>,
    navigateToHolidaysSettings: (item: String?) -> Unit,
    numeral: Numeral,
    workTitle: (Jdn) -> String?,
    onSwipe: (Boolean) -> Unit,
    selectedTab: DetailsTab?,
    onSelectedTabChange: (DetailsTab?) -> Unit,
    isButtonsMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(
        modifier
            .detectHorizontalSwipe(selectedDay) {
                { isLeft ->
                    val newJdn = selectedDay + if (isLeft xor isRtl) -1 else 1
                    bringDay(newJdn, true, false)
                }
            }.detectSwipe { onSwipe },
    ) {
        val detailsWidth = this.maxWidth

        val dayDeviceEventsState = deviceCalendarEventsCache.getDeviceEventsOfDay(selectedDay)
        val dayDeviceEvents = dayDeviceEventsState.data
        val isDayEventsLoading =
            dayDeviceEventsState.status == CalendarProviderStatus.Loading &&
                !dayDeviceEventsState.hasResult
        val scale =
            remember {
                mutableFloatStateOf(
                    if (isTablet)
                        .75f
                    else
                        (maxHeight.value / (25f * defaultCellHeight)).coerceIn(
                            .5f,
                            1.5f,
                        ),
                )
            }
        val cellHeight = (defaultCellHeight * scale.floatValue).dp
        val initialScroll =
            with(LocalDensity.current) { (cellHeight * initialHour - 16.dp).roundToPx() }
        val scrollState = rememberScrollState(initialScroll)
        LaunchedEffect(selectedDay, isButtonsMode) {
            onAddEventBoxEnabledChange(false)
            scrollState.animateScrollTo(initialScroll)
        }

        val tabList = tabs.keys.toList()
        if (!isButtonsMode)
            CalendarAgenda(
                tabList, selectedTab, onSelectedTabChange, selectedDay, today, numeral,
                workTitle, fabPlaceholderHeight ?: 0.dp,
                onSwipe = onSwipe,
            ) { tab ->
                tabs[tab]?.invoke(readEventsWithEquinox(eventsRepository, selectedDay, dayDeviceEvents), isDayEventsLoading)
            }
        else
            DaysView(
                eventsRepository = eventsRepository,
                bottomPadding = fabPlaceholderHeight ?: 0.dp,
                onAddActionChange = onAddActionChange,
                startingDay = selectedDay,
                selectedDay = selectedDay,
                onSelectedDayChange = {
                    // Not needed for one day view
                },
                addEvent = addEvent,
                viewEvent = viewEvent,
                days = 1,
                now = now,
                isAddEventBoxEnabled = isAddEventBoxEnabled,
                onAddEventBoxEnabledChange = onAddEventBoxEnabledChange,
                snackbarHostState = snackbarHostState,
                navigateToHolidaysSettings = navigateToHolidaysSettings,
                hasWeekPager = true,
                deviceEvents = dayDeviceEvents,
                screenWidth = detailsWidth,
                scrollState = scrollState,
                scale = scale,
                initialScroll = initialScroll,
                cellHeight = cellHeight,
                scrollableModifier = Modifier.calendarEdgeSwipe(scrollState, onSwipe),
                numeral = numeral,
            ) { appointments, headerScrollState, onHasContentChange ->
                val shiftWorkTitle = workTitle(selectedDay)
                onHasContentChange(tabs.isNotEmpty() || !shiftWorkTitle.isNullOrEmpty())

                CalendarAgenda(
                    tabList, selectedTab, onSelectedTabChange, selectedDay, today, numeral,
                    workTitle, fabPlaceholderHeight ?: 0.dp, headerScrollState,
                    onSwipe = onSwipe,
                ) { tab -> tabs[tab]?.invoke(appointments, isDayEventsLoading) }
            }
    }
}

@Composable
private fun SharedTransitionScope.CalendarsTab(
    showAncientEvents: Boolean,
    selectedDay: Jdn,
    today: Jdn,
    navigateToCalendarsPrioritySettings: () -> Unit,
    navigateToAstronomy: (Jdn) -> Unit,
    topPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val calendarSettings = LocalCalendars.current
    val mainCalendar = calendarSettings.mainCalendar
    val enabledCalendars = calendarSettings.enabledCalendars
    val isNotifyDate = booleanPreference(PREF_NOTIFY_DATE, DEFAULT_NOTIFY_DATE)
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier
            .clickable(
                onClickLabel = stringResource(Res.string.more),
                onClick = { isExpanded = !isExpanded },
            ).padding(top = topPadding, bottom = 12.dp),
    ) {
        CalendarsOverview(
            showAncientEvents = showAncientEvents,
            jdn = selectedDay,
            today = today,
            navigateToCalendarsPrioritySettings = navigateToCalendarsPrioritySettings,
            selectedCalendar = mainCalendar,
            shownCalendars = enabledCalendars,
            isExpanded = isExpanded,
            navigateToAstronomy = navigateToAstronomy,
        )

        val context = LocalContext.current
        val hasExactAlarmAccess = rememberExactAlarmAccess()
        val needsExactAlarmAccess = getEnabledAlarms(context).isNotEmpty() && !hasExactAlarmAccess
        if (PREF_SHOW_DEVICE_CALENDAR_EVENTS !in context.preferences) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ActivityCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED && PREF_NOTIFY_IGNORED !in context.preferences && today.isYearSupportedOnApp
            ) {
                val launcher =
                    rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission(),
                    ) { isGranted ->
                        context.preferences.edit { putBoolean(PREF_NOTIFY_DATE, isGranted) }
                    }
                EncourageActionLayout(
                    header = stringResource(Res.string.enable_notification),
                    acceptButton = stringResource(Res.string.yes),
                    discardAction = {
                        context.preferences.edit { putBoolean(PREF_NOTIFY_IGNORED, true) }
                    },
                ) { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        } else if (showEncourageToExemptFromBatteryOptimizations(needsExactAlarmAccess, isNotifyDate) &&
            (isNotifyDate || needsExactAlarmAccess)
        ) {
            fun ignore() = context.preferences.dismissAlarmPrompt(needsExactAlarmAccess)

            fun requestExemption() {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }.onFailure(logException).onFailure { ignore() }
            }

            EncourageActionLayout(
                header =
                    stringResource(
                        if (needsExactAlarmAccess)
                            Res.string.enable_exact_alarm_permission
                        else
                            Res.string.exempt_from_battery_optimizations,
                    ),
                acceptButton = stringResource(Res.string.yes),
                discardAction = ::ignore,
            ) {
                if (needsExactAlarmAccess) requestExactAlarmAccess(context) else requestExemption()
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun showEncourageToExemptFromBatteryOptimizations(
    needsExactAlarmAccess: Boolean, isNotifyDate: Boolean,
): Boolean {
    val context = LocalContext.current
    val isAnyAthanSet = getEnabledAlarms(context).isNotEmpty()
    if (!isNotifyDate && !isAnyAthanSet && !hasAnyWidgetUpdateRecently()) return false
    return !context.preferences.isAlarmPromptDismissed(needsExactAlarmAccess) &&
        (needsExactAlarmAccess || !isIgnoringBatteryOptimizations(context))
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    return runCatching {
        context.getSystemService<PowerManager>()?.isIgnoringBatteryOptimizations(
            context.applicationContext.packageName,
        )
    }.onFailure(logException).getOrNull() == true
}

@Composable
private fun Search(
    requestFocus: Boolean,
    closeSearch: () -> Unit,
    enabledEvents: List<CalendarEvent<*>>,
    bringEvent: (CalendarEvent<*>) -> Unit,
    personalResults: @Composable (String) -> List<CalendarEvent<*>>,
) {
    var alpha by rememberSaveable { mutableFloatStateOf(1f) }
    PredictiveBackHandler { flow ->
        runCatching {
            flow.collect { alpha = 1 - it.progress }
        }.onSuccess { closeSearch() }.onFailure { alpha = 1f }
    }
    EventSearchContent(
        requestFocus, enabledEvents,
        titleOf = { it.title },
        aliasOf = { it.metadata[EventsRepository.EVENT_ALIAS] as? String },
        personalResults = personalResults,
        onClose = closeSearch,
        modifier = Modifier.expandedSearchTopGradient(WindowInsets.safeDrawing.getTop(LocalDensity.current)),
        direction = { it.directionality },
        onSelect = bringEvent,
    )
}

@Composable
private fun SharedTransitionScope.Toolbar(
    openNavigationRail: () -> Unit,
    swipeUpActions: Map<SwipeUpAction, () -> Unit>,
    swipeDownActions: Map<SwipeDownAction, () -> Unit>,
    openSearch: () -> Unit,
    yearViewCalendar: Calendar?,
    onYearViewCalendarChange: (Calendar?) -> Unit,
    isYearView: Boolean,
    onIsYearViewChange: (Boolean) -> Unit,
    backButtonFraction: MutableFloatState,
    isAddEventBoxEnabled: Boolean,
    onAddEventBoxEnabledChange: (Boolean) -> Unit,
    yearViewLazyListState: LazyListState?,
    yearViewScale: MutableFloatState?,
    selectedMonthOffset: Int,
    selectedDay: Jdn,
    isHighlighted: Boolean,
    bringDay: BringDay,
    today: Jdn,
    now: Long,
    hasToolbarHeight: Boolean,
    canToggleCalendarPager: Boolean,
    toggleCalendarPager: () -> Unit,
    isCalendarPagerVisible: Boolean,
) {
    val calendarText = LocalCalendarText.current
    val calendarSettings = LocalCalendars.current
    val mainCalendar = calendarSettings.mainCalendar
    val secondaryCalendar = calendarSettings.secondaryCalendar
    val isTalkBackEnabled = touchExplorationEnabled()
    val coroutineScope = rememberCoroutineScope()
    val selectedMonth =
        mainCalendar.getMonthStartFromMonthsDistance(
            baseJdn = today,
            monthsDistance = selectedMonthOffset,
        )
    val yearViewOffset = yearViewOffset(yearViewLazyListState)
    val yearViewIsInYearSelection = yearViewIsInYearSelection(yearViewScale)

    val onBackPressed = {
        when {
            isAddEventBoxEnabled -> {
                onAddEventBoxEnabledChange(false)
            }

            !isCalendarPagerVisible -> {
                toggleCalendarPager()
            }

            isYearView -> {
                onIsYearViewChange(false)
                onYearViewCalendarChange(null)
            }
        }
    }

    AppTopBar(
        title = {
            val title: String
            val subtitle: String
            run {
                val yearViewCalendar = yearViewCalendar
                val secondaryCalendar =
                    yearViewCalendar.takeIf { it != mainCalendar } ?: secondaryCalendar
                if (isYearView && yearViewCalendar != null) {
                    title = ""
                    subtitle =
                        yearSubtitle(
                            today, yearViewCalendar,
                            if (yearViewCalendar != mainCalendar) mainCalendar else secondaryCalendar,
                            numeral, yearViewOffset, yearViewIsInYearSelection, isTalkBackEnabled,
                        ) { year, range -> language.inParentheses.format(year, range) }
                } else if (secondaryCalendar == null) {
                    val selectedDate = selectedDay on mainCalendar
                    title =
                        if (isCalendarPagerVisible) {
                            selectedMonth.monthName(calendarText)
                        } else {
                            language.dm.format(
                                numeral.format(selectedDate.dayOfMonth),
                                selectedDate.monthName(calendarText),
                            )
                        }
                    subtitle = numeral.format(selectedMonth.year)
                } else {
                    val selectedDate = selectedDay on mainCalendar
                    title =
                        if (isCalendarPagerVisible)
                            language.my.format(
                                selectedMonth.monthName(calendarText), numeral.format(selectedMonth.year),
                            )
                        else
                            language.dmy.format(
                                numeral.format(selectedDate.dayOfMonth),
                                selectedDate.monthName(calendarText),
                                numeral.format(selectedDate.year),
                            )
                    val isCurrentMonth =
                        selectedDate.year == selectedMonth.year && selectedDate.month == selectedMonth.month
                    subtitle =
                        if (!isCalendarPagerVisible) {
                            val selectedSecondaryDate = selectedDay on secondaryCalendar
                            language.dmy.format(
                                numeral.format(selectedSecondaryDate.dayOfMonth),
                                selectedSecondaryDate.monthName(calendarText),
                                numeral.format(selectedSecondaryDate.year),
                            )
                        } else if (isHighlighted && isCurrentMonth) {
                            val selectedSecondaryDate = selectedDay on secondaryCalendar
                            language.my.format(
                                selectedSecondaryDate.monthName(calendarText),
                                numeral.format(selectedSecondaryDate.year),
                            )
                        } else {
                            calendarText.monthFormatForSecondaryCalendar(selectedMonth, secondaryCalendar)
                        }
                }
            }
            CalendarToolbarTitle(
                title, subtitle,
                mainCalendar = mainCalendar,
                secondaryCalendar = secondaryCalendar,
                yearViewCalendar = yearViewCalendar,
                enabledCalendarsWithDefault = enabledCalendarsWithDefault,
                onYearViewCalendarChange = onYearViewCalendarChange,
                isYearView = isYearView,
                yearViewIsInYearSelection = yearViewIsInYearSelection,
                canToggleCalendarPager = canToggleCalendarPager,
                isTalkBackEnabled = isTalkBackEnabled,
                hasToolbarHeight = hasToolbarHeight,
                useFullNames = language.isArabicScript,
                backFraction = { backButtonFraction.floatValue },
                onHapticFeedback = LocalHapticFeedback.current::performLongPress,
            ) {
                if (canToggleCalendarPager) {
                    toggleCalendarPager()
                } else if (isYearView) {
                    coroutineScope.launch {
                        YearViewCommand.ToggleYearSelection.execute(yearViewLazyListState, yearViewScale)
                    }
                } else {
                    onYearViewCalendarChange(mainCalendar)
                    onIsYearViewChange(true)
                }
            }
        },
        navigationIcon = {
            if (isYearView || isAddEventBoxEnabled || !isCalendarPagerVisible)
                PredictiveBackHandler { flow ->
                    runCatching {
                        flow.collect { backButtonFraction.floatValue = 1 - it.progress }
                    }.onSuccess { onBackPressed() }.onFailure {
                        animate(
                            initialValue = backButtonFraction.floatValue,
                            targetValue = 1f,
                        ) { value, _ -> backButtonFraction.floatValue = value }
                    }
                }
            NavigationMenuArrow(
                fraction = backButtonFraction.floatValue,
                action = if (backButtonFraction.floatValue == 0f) openNavigationRail else onBackPressed,
            )
        },
        actions = {
            YearActions(isYearView, yearViewLazyListState, yearViewScale) {
                onYearViewCalendarChange(mainCalendar)
            }
            CalendarActions(
                showToday = selectedMonthOffset != 0 || isHighlighted || isAddEventBoxEnabled,
                today = {
                    if (isAddEventBoxEnabled) {
                        onAddEventBoxEnabledChange(false)
                    } else {
                        onYearViewCalendarChange(null)
                        bringDay(today, false, false)
                    }
                },
                search = openSearch,
                visible = !isYearView,
                todayShortcut = if (isAddEventBoxEnabled) null else "Ctrl+T",
            ) {
                Menu(
                    selectedDay = selectedDay,
                    selectedMonth = selectedMonth,
                    bringDay = bringDay,
                    swipeUpActions = swipeUpActions,
                    swipeDownActions = swipeDownActions,
                    isTalkBackEnabled = isTalkBackEnabled,
                    today = today,
                    now = now,
                )
            }
        },
    )
}

@Composable
private fun SharedTransitionScope.Menu(
    swipeUpActions: Map<SwipeUpAction, () -> Unit>,
    swipeDownActions: Map<SwipeDownAction, () -> Unit>,
    bringDay: BringDay,
    selectedDay: Jdn,
    selectedMonth: AbstractDate,
    isTalkBackEnabled: Boolean,
    today: Jdn,
    now: Long,
) {
    val astronomy = LocalContext.current.appSettings.astronomy
    val calendarSettings = LocalCalendars.current
    val secondaryCalendar = calendarSettings.secondaryCalendar
    val enabledCalendars = calendarSettings.enabledCalendars
    val weekPreferences = LocalWeekPreferences.current
    val coordinates = LocalContext.current.appSettings.location.coordinates
    val context = LocalContext.current

    val swipes by rememberSwipePreferences()
    var showDatePickerDialog by rememberSaveable { mutableStateOf(false) }
    if (showDatePickerDialog)
        DatePickerDialog(
            initialJdn = selectedDay,
            onDismissRequest = { showDatePickerDialog = false },
            today = today,
            onSuccess = { bringDay(it, true, false) },
        )

    var showShiftWorkDialog by rememberSaveable { mutableStateOf(false) }
    if (showShiftWorkDialog)
        ShiftWorkDialog(
            selectedJdn = selectedDay,
            onDismissRequest = { showShiftWorkDialog = false },
        )

    var showPlanetaryHoursDialog by rememberSaveable { mutableStateOf(false) }
    if (showPlanetaryHoursDialog)
        coordinates?.also {
            PlanetaryHoursDialog(
                coordinates = it,
                now = GregorianCalendar().apply { timeInMillis = now }.millisOn(selectedDay),
                isToday = today == selectedDay,
            ) { showPlanetaryHoursDialog = false }
        }

    var showMonthPrayers by rememberSaveable { mutableStateOf(false) }
    if (showMonthPrayers)
        MonthPrayerTimes(
            selectedMonth,
            close = { showMonthPrayers = false },
        ) {
            showMonthPrayers = false
            bringDay(it, true, false)
        }

    ThreeDotsDropdownMenu(grouped = true) { closeMenu ->
        CalendarMenuItems(
            close = closeMenu,
            selectDate = { showDatePickerDialog = true },
            shiftWork = { showShiftWorkDialog = true },
            monthPrayers = if (coordinates == null) null else ({ showMonthPrayers = true }),
            planetaryHours =
                if (coordinates != null && astronomy.enabled) {
                    { showPlanetaryHoursDialog = true }
                } else {
                    null
                },
            showSwipeIcons = !isTalkBackEnabled,
            swipeUp =
                swipeUpActions.filterKeys { it != SwipeUpAction.None }.map { [item, action] ->
                    CalendarSwipe(
                        title = item.titleRes,
                        preferred = item == swipes.up,
                        onToggle = {
                            val value = if (swipes.up == item) SwipeUpAction.None else item
                            context.preferences.edit { putString(PREF_SWIPE_UP_ACTION, value.name) }
                        },
                        onClick = action,
                    )
                },
            swipeDown =
                swipeDownActions.filterKeys { it != SwipeDownAction.None }.map { [item, action] ->
                    CalendarSwipe(
                        title = item.titleRes,
                        preferred = item == swipes.down,
                        onToggle = {
                            val value = if (swipes.down == item) SwipeDownAction.None else item
                            context.preferences.edit { putString(PREF_SWIPE_DOWN_ACTION, value.name) }
                        },
                        onClick = action,
                    )
                },
            weekNumbers = weekPreferences.showWeekNumbers,
            calendars = if (isTalkBackEnabled) emptyList() else enabledCalendars,
            secondaryCalendar = secondaryCalendar,
            onWeekNumbersChange = {
                context.preferences.edit { putBoolean(PREF_SHOW_WEEK_OF_YEAR_NUMBER, it) }
            },
            onSecondaryCalendarChange = { calendar ->
                context.preferences.saveSecondaryCalendar(calendar, enabledCalendars)
            },
        )
    }
}
