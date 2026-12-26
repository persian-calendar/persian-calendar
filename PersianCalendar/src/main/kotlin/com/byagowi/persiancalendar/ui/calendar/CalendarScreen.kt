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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.byagowi.persiancalendar.LAST_CHOSEN_TAB_KEY
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_BATTERY_OPTIMIZATION_IGNORED_COUNT
import com.byagowi.persiancalendar.PREF_DISMISSED_TIMES
import com.byagowi.persiancalendar.PREF_EXACT_ALARM_IGNORED_COUNT
import com.byagowi.persiancalendar.PREF_LAST_APP_VISIT_VERSION
import com.byagowi.persiancalendar.PREF_NOTIFY_DATE
import com.byagowi.persiancalendar.PREF_NOTIFY_IGNORED
import com.byagowi.persiancalendar.PREF_OTHER_CALENDARS_KEY
import com.byagowi.persiancalendar.PREF_OUTDATED_SHOWN
import com.byagowi.persiancalendar.PREF_SECONDARY_CALENDAR_IN_TABLE
import com.byagowi.persiancalendar.PREF_SHOW_DEVICE_CALENDAR_EVENTS
import com.byagowi.persiancalendar.PREF_SHOW_WEEK_OF_YEAR_NUMBER
import com.byagowi.persiancalendar.PREF_SWIPE_DOWN_ACTION
import com.byagowi.persiancalendar.PREF_SWIPE_UP_ACTION
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.global.enabledCalendars
import com.byagowi.persiancalendar.global.eventsRepository
import com.byagowi.persiancalendar.global.isAstronomicalExtraFeaturesEnabled
import com.byagowi.persiancalendar.global.isNotifyDate
import com.byagowi.persiancalendar.global.isShowDeviceCalendarEvents
import com.byagowi.persiancalendar.global.isShowWeekOfYearEnabled
import com.byagowi.persiancalendar.global.isTalkBackEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.preferredSwipeDownAction
import com.byagowi.persiancalendar.global.preferredSwipeUpAction
import com.byagowi.persiancalendar.global.secondaryCalendar
import com.byagowi.persiancalendar.global.shiftWorkSettings
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.add_event
import com.byagowi.persiancalendar.shared.generated.resources.ask_calendar_permission
import com.byagowi.persiancalendar.shared.generated.resources.ask_user_to_set_location
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.day_view
import com.byagowi.persiancalendar.shared.generated.resources.enable_exact_alarm_permission
import com.byagowi.persiancalendar.shared.generated.resources.enable_notification
import com.byagowi.persiancalendar.shared.generated.resources.events
import com.byagowi.persiancalendar.shared.generated.resources.exempt_from_battery_optimizations
import com.byagowi.persiancalendar.shared.generated.resources.month_pray_times
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.none
import com.byagowi.persiancalendar.shared.generated.resources.planetary_hours
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.search_in_events
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.select_year
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_settings
import com.byagowi.persiancalendar.shared.generated.resources.show_secondary_calendar
import com.byagowi.persiancalendar.shared.generated.resources.times
import com.byagowi.persiancalendar.shared.generated.resources.week_number
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.shared.generated.resources.year_view
import com.byagowi.persiancalendar.shared.generated.resources.yes
import com.byagowi.persiancalendar.ui.astronomy.PlanetaryHoursDialog
import com.byagowi.persiancalendar.ui.calendar.calendarpager.CalendarPager
import com.byagowi.persiancalendar.ui.calendar.calendarpager.applyOffset
import com.byagowi.persiancalendar.ui.calendar.calendarpager.calendarPagerState
import com.byagowi.persiancalendar.ui.calendar.calendarpager.homeCalendarPagerSize
import com.byagowi.persiancalendar.ui.calendar.calendarpager.pageForMonthsDistance
import com.byagowi.persiancalendar.ui.calendar.reports.prayTimeHtmlReport
import com.byagowi.persiancalendar.ui.calendar.shiftwork.ShiftWorkDialog
import com.byagowi.persiancalendar.ui.calendar.times.TimesTab
import com.byagowi.persiancalendar.ui.calendar.yearview.YearView
import com.byagowi.persiancalendar.ui.calendar.yearview.YearViewCommand
import com.byagowi.persiancalendar.ui.calendar.yearview.yearViewIsInYearSelection
import com.byagowi.persiancalendar.ui.calendar.yearview.yearViewLazyListState
import com.byagowi.persiancalendar.ui.calendar.yearview.yearViewOffset
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuCheckableItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuExpandableItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuRadioItem
import com.byagowi.persiancalendar.ui.common.AppFloatingActionButton
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.AppModesDropDown
import com.byagowi.persiancalendar.ui.common.AskForCalendarPermissionDialog
import com.byagowi.persiancalendar.ui.common.CalendarsOverview
import com.byagowi.persiancalendar.ui.common.DatePickerDialog
import com.byagowi.persiancalendar.ui.common.NavigationMenuArrow
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.common.ThreeDotsDropdownMenu
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.addIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.closeIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.editIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowDownIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowUpIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.searchIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.swipeDownOutlinedIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.swipeUpOutlinedIcon
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.theme.appTopAppBarColors
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.ui.utils.FoldPanes
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import com.byagowi.persiancalendar.ui.utils.enabledCalendarsWithDefault
import com.byagowi.persiancalendar.ui.utils.expandedSearchTopGradient
import com.byagowi.persiancalendar.ui.utils.materialCornerExtraLargeNoBottomEnd
import com.byagowi.persiancalendar.ui.utils.materialCornerExtraLargeTop
import com.byagowi.persiancalendar.ui.utils.performLongPress
import com.byagowi.persiancalendar.ui.utils.rememberSeparatingFold
import com.byagowi.persiancalendar.ui.utils.useCalendarPanes
import com.byagowi.persiancalendar.utils.AddEventData
import com.byagowi.persiancalendar.utils.addEvent
import com.byagowi.persiancalendar.utils.calendar
import com.byagowi.persiancalendar.utils.createSearchRegex
import com.byagowi.persiancalendar.utils.getEnabledAlarms
import com.byagowi.persiancalendar.utils.hasAnyWidgetUpdateRecently
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.millisOn
import com.byagowi.persiancalendar.utils.monthFormatForSecondaryCalendar
import com.byagowi.persiancalendar.utils.monthName
import com.byagowi.persiancalendar.utils.otherCalendarFormat
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.requestExactAlarmAccess
import com.byagowi.persiancalendar.utils.viewEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import java.util.GregorianCalendar

@Composable
fun SharedTransitionScope.CalendarScreen(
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
        if (calendarPagerState.currentPage != page) coroutineScope.launch {
            if (immediate) calendarPagerState.scrollToPage(page)
            else calendarPagerState.animateScrollToPage(page)
        }
    }
    bringDayCommand?.let { bringDay(it, it != today, true); clearBringDayCommand() }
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

    val swipeUpActions = remember {
        mapOf(
            SwipeUpAction.Schedule to { navigateToSchedule(selectedDay) },
            SwipeUpAction.WeekView to { navigateToWeek(selectedDay) },
            SwipeUpAction.None to { bringDay(selectedDay - 7, true, false) },
        )
    }

    var isInSearch by rememberSaveable { mutableStateOf(false) }
    var searchInputBounds by remember { mutableStateOf<Rect?>(null) }
    var screenCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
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
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        ) { value, _ -> backButtonFraction.floatValue = value }
    }
    val yearViewLazyListState = if (isYearView) yearViewLazyListState(
        today,
        selectedMonthOffset,
        yearViewCalendar,
    ) else null
    val yearViewScale = if (isYearView) rememberSaveable { mutableFloatStateOf(1f) } else null

    val swipeDownActions = remember {
        mapOf(
            SwipeDownAction.MonthView to { navigateToMonthView(selectedDay) },
            SwipeDownAction.YearView to {
                isInSearch = false
                isYearView = true
            },
            SwipeDownAction.None to { bringDay(selectedDay + 7, true, false) },
        )
    }

    var removeThirdTab by remember { mutableStateOf(false) }
    val isTablet = LocalResources.current.getBoolean(R.bool.is_tablet)
    val tabs = listOfNotNull(
        (DetailsTab.Calendar to @Composable { _: List<CalendarEvent<*>>, _: Boolean ->
            CalendarsTab(
                selectedDay = selectedDay,
                today = today,
                navigateToAstronomy = navigateToAstronomy,
                navigateToCalendarsPrioritySettings = navigateToCalendarsPrioritySettings,
                topPadding = (if (isShowDeviceCalendarEvents && isTablet) 0 else 8).dp,
            )
        }).takeIf { enabledCalendars.size > 1 },
        (DetailsTab.Events to @Composable { appointments: List<CalendarEvent<*>>, isLoading: Boolean ->
            Column {
                SelectedDayEvents(
                    jdn = selectedDay,
                    events = appointments,
                    isLoading = isLoading,
                    navigateToHolidaysSettings = navigateToHolidaysSettings,
                    viewEvent = viewEvent,
                )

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
                if (!isShowDeviceCalendarEvents) {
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
            val coordinates = coordinates
            if (coordinates != null) TimesTab(
                navigateToSettingsLocationTab = navigateToSettingsLocationTab,
                navigateToAstronomy = navigateToAstronomy,
                coordinates = coordinates,
                selectedDay = selectedDay,
                now = now,
                today = today,
            ) else Column {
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
        }).takeIf { !removeThirdTab && enableTimesTab() },
    ).toMap()
    val isButtonsMode = isShowDeviceCalendarEvents || tabs.isEmpty() || isTablet
    var preferredTab by rememberSaveable {
        val lastChosenIndex = context.preferences.getInt(LAST_CHOSEN_TAB_KEY, 0)
        mutableStateOf(DetailsTab.entries.getOrNull(lastChosenIndex))
    }
    val selectedTab = preferredTab?.takeIf { it in tabs } ?: run {
        if (isButtonsMode) null else tabs.keys.firstOrNull()
    }

    val calendarModifier = modifier
        .onGloballyPositioned { screenCoordinates = it }
        .pointerInput(isInSearch) {
            if (isInSearch) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(
                    pass = PointerEventPass.Initial,
                )
                val bounds = searchInputBounds ?: return@awaitEachGesture
                val coordinates =
                    screenCoordinates?.takeIf { it.isAttached } ?: return@awaitEachGesture
                if (coordinates.localToWindow(down.position) in bounds) return@awaitEachGesture
                var isTap = true
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (event.changes.size != 1 || change == null || change.isConsumed) {
                        return@awaitEachGesture
                    }
                    // A cancellation is already consumed on Initial; child clicks consume on Main.
                    val released = change.changedToUp()
                    awaitPointerEvent(PointerEventPass.Final)
                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        isTap = false
                    }
                    if (released) {
                        if (isTap && isInSearch && change.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis && coordinates.isAttached && searchInputBounds?.contains(
                                coordinates.localToWindow(change.position),
                            ) == false
                        ) {
                            isInSearch = false
                        }
                        return@awaitEachGesture
                    }
                } while (change.pressed)
            }
        }

    val keyboardFocus = remember { FocusRequester() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var keyboardSearch by remember { mutableStateOf(false) }
    if (!isYearView && !isInSearch && !isAddEventBoxEnabled && isCalendarPagerVisible) {
        CalendarShortcuts(rtl)
        LaunchedEffect(Unit) { keyboardFocus.requestFocus() }
    }
    Scaffold(
        modifier = calendarModifier.onKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || event.nativeKeyEvent.repeatCount > 0 || isYearView || isAddEventBoxEnabled ||
                event.isAltPressed || event.isMetaPressed || event.isShiftPressed
            ) return@onKeyEvent false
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

                    Key.N -> addEvent(AddEventData.fromJdn(selectedDay))
                    else -> return@onKeyEvent false
                }
            } else when (event.key) {
                Key.W -> navigateToWeek(selectedDay)
                Key.M -> navigateToMonthView(selectedDay)
                Key.Y -> isYearView = true
                Key.A -> navigateToSchedule(selectedDay)
                else -> return@onKeyEvent false
            }
            true
        },
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            var toolbarHeight by remember { mutableStateOf(0.dp) }
            Crossfade(targetState = isInSearch) { isInSearchValue ->
                Box(
                    modifier = (if (isInSearchValue || isYearView) {
                        if (toolbarHeight > 0.dp) {
                            Modifier.requiredHeight(toolbarHeight)
                        } else Modifier
                    } else Modifier.onSizeChanged {
                        toolbarHeight = with(density) { it.height.toDp() }
                    }).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isInSearchValue) Search(
                        requestFocus = keyboardSearch,
                        coroutineScope = coroutineScope,
                        closeSearch = { isInSearch = false },
                        today = today,
                        deviceCalendarEventsCache = deviceCalendarEventsCache,
                    ) { event ->
                        val date = event.date
                        val calendar = date.calendar
                        val jdn = Jdn(
                            calendar = calendar,
                            year = date.year.takeIf { it != -1 } ?: run {
                                val selectedMonth = calendar.getMonthStartFromMonthsDistance(
                                    baseJdn = today,
                                    monthsDistance = selectedMonthOffset,
                                )
                                selectedMonth.year + if (date.month < selectedMonth.month) 1 else 0
                            },
                            month = date.month,
                            day = date.dayOfMonth,
                        )
                        bringDay(jdn, true, true)
                    } else Toolbar(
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
            val windowHeightPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                LocalActivity.current?.windowManager?.currentWindowMetrics?.bounds?.height()
            } else null

            val isCurrentDestination = run {
                val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
                lifecycle.isAtLeast(Lifecycle.State.RESUMED)
            }
            AnimatedVisibility(
                visible = !isYearView && (selectedTab == DetailsTab.Events || isButtonsMode) && when (selectedTab) {
                    DetailsTab.Events, null -> true
                    else -> false
                },
                modifier = Modifier
                    .padding(end = 8.dp)
                    .onGloballyPositioned {
                        if (windowHeightPx != null) fabPlaceholderHeight = with(density) {
                            (windowHeightPx - it.positionInWindow().y).toDp()
                        } + 4.dp
                    }
                    .renderInSharedTransitionScopeOverlay(
                        renderInOverlay = { isCurrentDestination && isTransitionActive },
                    ),
                enter = scaleIn(),
                exit = scaleOut(),
            ) {
                AppFloatingActionButton(
                    onClick = {
                        if (!isButtonsMode || ((isTalkBackEnabled || !isShowDeviceCalendarEvents) && !isAddEventBoxEnabled)) {
                            addEvent(AddEventData.fromJdn(selectedDay))
                        } else addAction()
                    },
                ) { Icon(addIcon, stringResource(Res.string.add_event)) }
            }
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
                    if (usePanes) Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Start),
                    ) else Modifier,
                ),
        ) {
            val maxWidth = this.maxWidth
            val maxHeight = this.maxHeight
            val pagerSize = homeCalendarPagerSize(usePanes, maxWidth, maxHeight, bottomPadding)

            AnimatedContent(
                targetState = isYearView,
                transitionSpec = {
                    val direction =
                        if (targetState) AnimatedContentTransitionScope.SlideDirection.Down
                        else AnimatedContentTransitionScope.SlideDirection.Up
                    slideIntoContainer(
                        towards = direction,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    ).togetherWith(slideOutOfContainer(direction))
                },
            ) { isYearViewState ->
                if (isYearViewState && yearViewLazyListState != null && yearViewScale != null) YearView(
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
                    bottomPadding = bottomPadding
                        // For screens without navigation bar, at least make sure it has some bottom padding
                        .coerceAtLeast(24.dp),
                    today = today,
                    modifier = Modifier.graphicsLayer {
                        alpha = backButtonFraction.floatValue.coerceIn(0f, 1f)
                    },
                ) { calendar, monthsDistance ->
                    if (mainCalendar == calendar) coroutineScope.launch {
                        calendarPagerState.scrollToPage(
                            pageForMonthsDistance(-monthsDistance),
                        )
                    } else {
                        val date = calendar.getMonthStartFromMonthsDistance(
                            baseJdn = today,
                            monthsDistance = monthsDistance,
                        )
                        bringDay(Jdn(date), true, true)
                    }
                }

                if (!isYearViewState) {
                    @Composable
                    fun Details(detailsModifier: Modifier) = Details(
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
                        swipeUpActions = swipeUpActions,
                        swipeDownActions = swipeDownActions,
                        modifier = detailsModifier,
                        isButtonsMode = isButtonsMode,
                        tabs = tabs,
                    )

                    @Composable
                    fun CalendarPager(pagerModifier: Modifier, size: DpSize = pagerSize) =
                        CalendarPager(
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
                            modifier = pagerModifier
                                .focusRequester(keyboardFocus)
                                .onKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown || !event.nativeKeyEvent.hasNoModifiers() || isInSearch || isAddEventBoxEnabled) return@onKeyEvent false
                                    val anchor =
                                        if (selectedDay.pagerMonthsDistance() == -selectedMonthOffset) {
                                            selectedDay
                                        } else Jdn(
                                            mainCalendar.getMonthStartFromMonthsDistance(
                                                today,
                                                selectedMonthOffset,
                                            ),
                                        )
                                    val target = keyboardDay(event.key, rtl, anchor, mainCalendar)
                                        ?: return@onKeyEvent false
                                    if (applyOffset(target.pagerMonthsDistance()) in 0..<calendarPagerState.pageCount) {
                                        bringDay(target, true, false)
                                    }
                                    true
                                }
                                .focusable()
                                .detectSwipe {
                                    { isUp: Boolean ->
                                        when {
                                            isUp -> swipeUpActions[preferredSwipeUpAction]
                                            !isUp -> swipeDownActions[preferredSwipeDownAction]
                                            else -> null
                                        }?.invoke()
                                    }
                                },
                        )

                    if (fold != null) FoldPanes(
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
                    ) else if (usePanes) Row {
                        CalendarPager(pagerModifier = Modifier.size(pagerSize))
                        ScreenSurface(
                            shape = materialCornerExtraLargeNoBottomEnd(),
                            drawBehindSurface = false,
                        ) {
                            Details(
                                detailsModifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(
                                        WindowInsets.safeDrawing.only(
                                            WindowInsetsSides.End,
                                        ),
                                    ),
                            )
                        }
                    } else Column(Modifier.clip(materialCornerExtraLargeTop())) {
                        var calendarHeight by remember { mutableStateOf(pagerSize.height / 7 * 6) }
                        AnimatedVisibility(isCalendarPagerVisible) {
                            CalendarPager(
                                pagerModifier = Modifier
                                    .onSizeChanged {
                                        calendarHeight = with(density) { it.height.toDp() }
                                    }
                                    .animateContentSize(appContentSizeAnimationSpec),
                            )
                        }
                        val detailsMinHeight = maxHeight - calendarHeight
                        ScreenSurface(
                            workaroundClipBug = true,
                            mayNeedDragHandleToDivide = true,
                        ) { Details(detailsModifier = Modifier.defaultMinSize(minHeight = detailsMinHeight)) }
                    }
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
private fun enableTimesTab(): Boolean {
    if (coordinates != null) return true
    // The placeholder isn't translated to other languages
    if (!language.isPersianOrDari) return false
    val context = LocalContext.current
    val preferences = remember { context.preferences }
    // The user is already dismissed the third tab
    return !preferences.getBoolean(PREF_DISMISSED_TIMES, false) &&
            // Try to not show the placeholder to established users
            PREF_APP_LANGUAGE !in preferences
}

@Composable
private fun Details(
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
    swipeUpActions: Map<SwipeUpAction, () -> Unit>,
    swipeDownActions: Map<SwipeDownAction, () -> Unit>,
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
            }
            .detectSwipe {
                { isUp: Boolean ->
                    when {
                        isUp -> swipeUpActions[preferredSwipeUpAction]
                        !isUp -> swipeDownActions[preferredSwipeDownAction]
                        else -> null
                    }?.invoke()
                }
            },
    ) {
        val detailsWidth = this.maxWidth

        val dayDeviceEventsState = deviceCalendarEventsCache.getDeviceEventsOfDay(selectedDay)
        val dayDeviceEvents = dayDeviceEventsState.data
        val isDayEventsLoading = dayDeviceEventsState.status == CalendarProviderStatus.Loading &&
                !dayDeviceEventsState.hasResult
        val scale = remember {
            mutableFloatStateOf(
                if (isTablet) .75f else (maxHeight.value / (25f * defaultCellHeight)).coerceIn(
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

        val selectedTab by rememberUpdatedState(selectedTab)

        val horizontalSwipeModifier = Modifier.detectHorizontalSwipe {
            { isLeft ->
                onSelectedTabChange(
                    selectedTab?.let {
                        tabs.keys.toList().getOrNull(
                            (tabs.keys.indexOf(it) + if (isLeft xor isRtl) 1 else -1).mod(tabs.size),
                        )
                    },
                )
            }
        }

        fun Modifier.verticalSwipeModifier(scrollState: ScrollState): Modifier {
            return this.detectSwipe {
                val wasAtTop = scrollState.value == 0
                val wasAtEnd = scrollState.value == scrollState.maxValue
                { isUp: Boolean ->
                    when {
                        isUp && wasAtEnd -> swipeUpActions[preferredSwipeUpAction]
                        !isUp && wasAtTop -> swipeDownActions[preferredSwipeDownAction]
                        else -> null
                    }?.invoke()
                }
            }
        }

        if (!isButtonsMode) Column {
            val tabsList = tabs.keys.toList()
            val pagerState = key(tabsList) {
                rememberPagerState(
                    initialPage = tabsList.indexOf(selectedTab).coerceAtLeast(0),
                ) { tabsList.size }
            }
            val coroutineScope = rememberCoroutineScope()
            if (tabs.size > 1) PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                divider = {},
                containerColor = Color.Transparent,
                indicator = {
                    val offset = pagerState.currentPage
                    val tabIndicatorColor by animateColor(MaterialTheme.colorScheme.primary)
                    TabRowDefaults.PrimaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(selectedTabIndex = offset),
                        color = tabIndicatorColor,
                    )
                },
            ) {
                tabsList.forEachIndexed { index, tab ->
                    Tab(
                        text = { Text(stringResource(tab.title)) },
                        modifier = Modifier.clip(MaterialTheme.shapes.large),
                        selected = pagerState.currentPage == index,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                    )
                }
            }

            LaunchedEffect(pagerState.currentPage, tabsList) {
                tabsList.getOrNull(pagerState.currentPage)?.let {
                    if (selectedTab != it) onSelectedTabChange(it)
                }
            }
            HorizontalPager(state = pagerState, verticalAlignment = Alignment.Top) { index ->
                val selectedTab = tabsList.getOrNull(index) ?: return@HorizontalPager
                Box {
                    val scrollState = rememberScrollState()
                    Column(
                        Modifier
                            .verticalScroll(scrollState)
                            .verticalSwipeModifier(scrollState)
                            .then(if (tabs.size > 1) Modifier else horizontalSwipeModifier),
                    ) {
                        if (selectedTab == DetailsTab.Events) {
                            Spacer(Modifier.height(16.dp))
                            val shiftWorkTitle = shiftWorkSettings.workTitle(selectedDay)
                            AnimatedVisibility(visible = shiftWorkTitle != null) {
                                Spacer(Modifier.height(4.dp))
                            }
                            ShiftWorkView(shiftWorkTitle, today, selectedDay)
                            AnimatedVisibility(visible = shiftWorkTitle != null) {
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                        (tabs[selectedTab] ?: return@Column)(
                            readEventsWithEquinox(
                                jdn = selectedDay,
                                deviceEvents = dayDeviceEvents,
                            ),
                            isDayEventsLoading,
                        )
                        if (selectedTab == DetailsTab.Events) {
                            Spacer(Modifier.height(fabPlaceholderHeight ?: 0.dp))
                        }
                    }
                    ScrollShadow(scrollState)
                }
            }
        } else DaysView(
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
            scrollableModifier = Modifier.detectSwipe {
                val wasAtTop = scrollState.value == 0
                val wasAtEnd = scrollState.value == scrollState.maxValue
                { isUp: Boolean ->
                    when {
                        isUp && wasAtEnd -> swipeUpActions[preferredSwipeUpAction]
                        !isUp && wasAtTop -> swipeDownActions[preferredSwipeDownAction]
                        else -> null
                    }?.invoke()
                }
            },
            numeral = numeral,
        ) { appointments, headerScrollState, onHasContentChange ->
            val shiftWorkTitle = shiftWorkSettings.workTitle(selectedDay)
            onHasContentChange(tabs.isNotEmpty() || !shiftWorkTitle.isNullOrEmpty())

            if (tabs.isNotEmpty()) CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides 0.dp,
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .verticalSwipeModifier(headerScrollState)
                        .then(horizontalSwipeModifier)
                        .align(Alignment.CenterHorizontally),
                ) {
                    val defaultColors = SegmentedButtonDefaults.colors()
                    val colors = defaultColors.copy(
                        inactiveContainerColor = animateColor(MaterialTheme.colorScheme.surfaceContainer).value,
                        inactiveContentColor = animateColor(defaultColors.inactiveContentColor).value,
                        activeContainerColor = animateColor(defaultColors.activeContainerColor).value,
                        activeContentColor = animateColor(defaultColors.activeContentColor).value,
                    )
                    tabs.entries.forEachIndexed { index, [button, _] ->
                        SegmentedButton(
                            modifier = Modifier.defaultMinSize(minHeight = 38.dp),
                            onClick = {
                                onSelectedTabChange(if (selectedTab == button) null else button)
                            },
                            contentPadding = PaddingValues.Zero,
                            colors = colors,
                            border = BorderStroke(
                                width = 1.dp,
                                color = animateColor(MaterialTheme.colorScheme.outlineVariant).value,
                            ),
                            selected = selectedTab == button,
                            icon = {},
                            shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                            label = {
                                Text(
                                    text = stringResource(button.title),
                                    modifier = Modifier.alpha(AppBlendAlpha),
                                )
                            },
                        )
                    }
                }
            }
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn() + expandVertically()).togetherWith(fadeOut() + shrinkVertically())
                },
                modifier = Modifier
                    .verticalSwipeModifier(headerScrollState)
                    .then(horizontalSwipeModifier)
                    .fillMaxWidth(),
            ) {
                Column(Modifier.padding(top = (if (it == DetailsTab.Events) 0 else 6).dp)) {
                    if (it == DetailsTab.Events) {
                        AnimatedVisibility(visible = shiftWorkTitle != null) {
                            Spacer(Modifier.height(4.dp))
                        }
                        ShiftWorkView(shiftWorkTitle, today, selectedDay)
                        AnimatedVisibility(visible = shiftWorkTitle != null) {
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                    val content = tabs[it]
                    if (content != null) content(appointments, isDayEventsLoading)
                }
            }
        }
    }
}

@Composable
private fun ShiftWorkView(shiftWorkTitle: String?, today: Jdn, selectedDay: Jdn) {
    Column {
        AnimatedVisibility(visible = shiftWorkTitle != null) {
            AnimatedContent(
                targetState = shiftWorkTitle.orEmpty(),
                transitionSpec = appCrossfadeSpec,
            ) { state ->
                SelectionContainer {
                    Text(
                        text = state,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        val shiftWorkInDaysDistance =
            shiftWorkSettings.getShiftWorksInDaysDistance(today, selectedDay)
        AnimatedVisibility(visible = shiftWorkInDaysDistance != null) {
            AnimatedContent(
                targetState = shiftWorkInDaysDistance.orEmpty(),
                transitionSpec = appCrossfadeSpec,
            ) { state ->
                SelectionContainer {
                    Text(
                        text = state,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private enum class DetailsTab(val title: StringResource) {
    Calendar(Res.string.calendar), Events(Res.string.events), Times(Res.string.times),
}

@Composable
private fun SharedTransitionScope.CalendarsTab(
    selectedDay: Jdn,
    today: Jdn,
    navigateToCalendarsPrioritySettings: () -> Unit,
    navigateToAstronomy: (Jdn) -> Unit,
    topPadding: Dp,
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier
            .clickable(
                onClickLabel = stringResource(Res.string.more),
                onClick = { isExpanded = !isExpanded },
            )
            .padding(top = topPadding, bottom = 12.dp),
    ) {
        CalendarsOverview(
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
                val launcher = rememberLauncherForActivityResult(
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
        } else if (showEncourageToExemptFromBatteryOptimizations(needsExactAlarmAccess) &&
            (isNotifyDate || needsExactAlarmAccess)
        ) {
            fun ignore() {
                val preferences = context.preferences
                val ignoredCountKey = if (needsExactAlarmAccess) {
                    PREF_EXACT_ALARM_IGNORED_COUNT
                } else {
                    PREF_BATTERY_OPTIMIZATION_IGNORED_COUNT
                }
                preferences.edit {
                    val current = preferences.getInt(ignoredCountKey, 0)
                    putInt(ignoredCountKey, current + 1)
                }
            }

            fun requestExemption() {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }.onFailure(logException).onFailure { ignore() }
            }

            EncourageActionLayout(
                header = stringResource(
                    if (needsExactAlarmAccess) Res.string.enable_exact_alarm_permission
                    else Res.string.exempt_from_battery_optimizations,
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
private fun showEncourageToExemptFromBatteryOptimizations(needsExactAlarmAccess: Boolean): Boolean {
    val context = LocalContext.current
    val isAnyAthanSet = getEnabledAlarms(context).isNotEmpty()
    if (!isNotifyDate && !isAnyAthanSet && !hasAnyWidgetUpdateRecently()) return false
    val ignoredCountKey = if (needsExactAlarmAccess) {
        PREF_EXACT_ALARM_IGNORED_COUNT
    } else {
        PREF_BATTERY_OPTIMIZATION_IGNORED_COUNT
    }
    return context.preferences.getInt(
        ignoredCountKey,
        0,
    ) < 1 && (needsExactAlarmAccess || !isIgnoringBatteryOptimizations(context))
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
    coroutineScope: CoroutineScope,
    closeSearch: () -> Unit,
    today: Jdn,
    deviceCalendarEventsCache: DeviceCalendarEventsCache,
    bringEvent: (CalendarEvent<*>) -> Unit,
) {
    var alpha by rememberSaveable { mutableFloatStateOf(1f) }
    PredictiveBackHandler { flow ->
        runCatching {
            flow.collect { alpha = 1 - it.progress }
        }.onSuccess { closeSearch() }.onFailure { alpha = 1f }
    }
    val repository = eventsRepository
    val enabledEvents = remember(key1 = today) { repository.getEnabledEvents(today) }
    val textFieldState = rememberTextFieldState()
    val searchTerm = textFieldState.text.toString()
    val deviceResults = deviceCalendarEventsCache.rememberDeviceCalendarSearch(searchTerm, today)
    val items = remember(searchTerm, deviceResults, enabledEvents) {
        if (searchTerm.isBlank()) return@remember emptyList()
        val regex = createSearchRegex(searchTerm)
        deviceResults.data + enabledEvents.asSequence().filter {
            regex.containsMatchIn(it.title) || run {
                (it.metadata[EventsRepository.EVENT_ALIAS] as? String)?.let {
                    regex.containsMatchIn(it)
                } ?: false
            }
        }.take(50).toList()
    }

    val searchBarState = rememberSearchBarState()
    LaunchedEffect(textFieldState.text.isNotEmpty()) {
        if (textFieldState.text.isEmpty() && searchBarState.currentValue == SearchBarValue.Expanded) {
            searchBarState.animateToCollapsed()
        } else if (textFieldState.text.isNotEmpty() && searchBarState.currentValue == SearchBarValue.Collapsed) {
            searchBarState.animateToExpanded()
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(requestFocus) { if (requestFocus) focusRequester.requestFocus() }
    val inputField = @Composable {
        SearchBarDefaults.InputField(
            modifier = Modifier.focusRequester(focusRequester),
            onSearch = {},
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            placeholder = { Text(stringResource(Res.string.search_in_events)) },
            trailingIcon = {
                AppIconButton(
                    icon = closeIcon,
                    title = stringResource(Res.string.close),
                ) {
                    coroutineScope.launch {
                        searchBarState.animateToCollapsed()
                        closeSearch()
                    }
                }
            },
        )
    }

    SearchBar(
        state = searchBarState,
        inputField = inputField,
        modifier = Modifier
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .height(54.dp),
    )

    val gradientHeight = WindowInsets.safeDrawing.getTop(LocalDensity.current)
    ExpandedFullScreenSearchBar(state = searchBarState, inputField = { inputField() }) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Box(Modifier.expandedSearchTopGradient(gradientHeight = gradientHeight)) {
                val lazyListState = rememberLazyListState()
                LazyColumn(
                    state = lazyListState,
                    contentPadding = WindowInsets.safeDrawing.only(
                        sides = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ).asPaddingValues(),
                ) {
                    items(items) {
                        Box(
                            Modifier
                                .clickable {
                                    coroutineScope.launch { searchBarState.animateToCollapsed() }
                                    closeSearch()
                                    bringEvent(it)
                                }
                                .fillMaxWidth()
                                .padding(vertical = 20.dp, horizontal = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedContent(
                                targetState = it.title,
                                transitionSpec = appCrossfadeSpec,
                            ) { title ->
                                val titleDirection =
                                    title.directionality ?: LocalLayoutDirection.current
                                CompositionLocalProvider(LocalLayoutDirection provides titleDirection) {
                                    Text(
                                        title,
                                        modifier = Modifier.fillMaxWidth(),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }
                ScrollShadow(lazyListState)
            }
        }
    }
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
    val coroutineScope = rememberCoroutineScope()
    val selectedMonth = mainCalendar.getMonthStartFromMonthsDistance(
        baseJdn = today,
        monthsDistance = selectedMonthOffset,
    )
    val yearViewOffset = yearViewOffset(yearViewLazyListState)
    val yearViewIsInYearSelection = yearViewIsInYearSelection(yearViewScale)

    val onBackPressed = {
        when {
            isAddEventBoxEnabled -> onAddEventBoxEnabledChange(false)

            !isCalendarPagerVisible -> toggleCalendarPager()

            isYearView -> {
                onIsYearViewChange(false)
                onYearViewCalendarChange(null)
            }
        }
    }

    TopAppBar(
        title = {
            val title: String
            val subtitle: String
            run {
                val yearViewCalendar = yearViewCalendar
                val secondaryCalendar =
                    yearViewCalendar.takeIf { it != mainCalendar } ?: secondaryCalendar
                if (isYearView && yearViewCalendar != null) {
                    title = stringResource(
                        if (yearViewIsInYearSelection) Res.string.select_year
                        else Res.string.year_view,
                    )
                    subtitle = if (!isTalkBackEnabled && run {
                            yearViewOffset == 0 || yearViewIsInYearSelection
                        }) "" else {
                        val yearViewYear = (today on yearViewCalendar).year + yearViewOffset
                        val formattedYear = numeral.format(yearViewYear)
                        if (yearViewCalendar != mainCalendar) {
                            val mainCalendarTitle =
                                otherCalendarFormat(yearViewYear, yearViewCalendar, mainCalendar)
                            language.inParentheses.format(formattedYear, mainCalendarTitle)
                        } else if (secondaryCalendar == null) formattedYear else {
                            val secondaryTitle =
                                otherCalendarFormat(yearViewYear, mainCalendar, secondaryCalendar)
                            language.inParentheses.format(formattedYear, secondaryTitle)
                        }
                    }
                } else if (secondaryCalendar == null) {
                    val selectedDate = selectedDay on mainCalendar
                    title = if (isCalendarPagerVisible) selectedMonth.monthName else {
                        language.dm.format(
                            numeral.format(selectedDate.dayOfMonth),
                            selectedDate.monthName,
                        )
                    }
                    subtitle = numeral.format(selectedMonth.year)
                } else {
                    val selectedDate = selectedDay on mainCalendar
                    title = if (isCalendarPagerVisible) language.my.format(
                        selectedMonth.monthName, numeral.format(selectedMonth.year),
                    ) else language.dmy.format(
                        numeral.format(selectedDate.dayOfMonth),
                        selectedDate.monthName,
                        numeral.format(selectedDate.year),
                    )
                    val isCurrentMonth =
                        selectedDate.year == selectedMonth.year && selectedDate.month == selectedMonth.month
                    subtitle = if (!isCalendarPagerVisible) {
                        val selectedSecondaryDate = selectedDay on secondaryCalendar
                        language.dmy.format(
                            numeral.format(selectedSecondaryDate.dayOfMonth),
                            selectedSecondaryDate.monthName,
                            numeral.format(selectedSecondaryDate.year),
                        )
                    } else if (isHighlighted && isCurrentMonth) {
                        val selectedSecondaryDate = selectedDay on secondaryCalendar
                        language.my.format(
                            selectedSecondaryDate.monthName,
                            numeral.format(selectedSecondaryDate.year),
                        )
                    } else {
                        monthFormatForSecondaryCalendar(selectedMonth, secondaryCalendar)
                    }
                }
            }
            Column(
                Modifier
                    .clickable(
                        indication = null,
                        interactionSource = null,
                        onClickLabel = stringResource(
                            when {
                                canToggleCalendarPager -> Res.string.day_view
                                isYearView && !yearViewIsInYearSelection -> Res.string.select_year
                                else -> Res.string.year_view
                            },
                        ),
                    ) {
                        if (canToggleCalendarPager) {
                            toggleCalendarPager()
                        } else if (isYearView) coroutineScope.launch {
                            YearViewCommand.ToggleYearSelection.execute(
                                yearViewLazyListState,
                                yearViewScale,
                            )
                        } else {
                            onYearViewCalendarChange(mainCalendar)
                            onIsYearViewChange(true)
                        }
                    }
                    .then(
                        // Toolbar height might not exist if screen rotated while being in year view
                        if (isYearView && hasToolbarHeight) Modifier.fillMaxSize() else Modifier,
                    ),
                verticalArrangement = Arrangement.Center,
            ) {
                val density = LocalDensity.current
                if (isYearView) AppModesDropDown(
                    value = yearViewCalendar ?: mainCalendar,
                    onValueChange = onYearViewCalendarChange,
                    onHapticFeedback = LocalHapticFeedback.current::performLongPress,
                    items = enabledCalendarsWithDefault.associateWith {
                        stringResource(
                            if (language.isArabicScript && density.fontScale == 1f) {
                                it.title
                            } else it.shortTitle,
                        )
                    },
                    small = subtitle.isNotEmpty(),
                    modifier = Modifier.graphicsLayer {
                        alpha = backButtonFraction.floatValue.coerceIn(0f, 1f)
                    },
                ) else Crossfade(targetState = title) { title ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AnimatedVisibility(visible = subtitle.isNotEmpty()) {
                    Crossfade(targetState = subtitle) { subtitle ->
                        val fraction by animateFloatAsState(if (isYearView) 1f else 0f)
                        val subtitleStyle = lerp(
                            start = MaterialTheme.typography.titleMedium,
                            stop = MaterialTheme.typography.titleLarge,
                            fraction = fraction,
                        )
                        Text(
                            if (isTalkBackEnabled && isYearView) "$subtitle ${
                                stringResource(Res.string.year_view)
                            }"
                            else subtitle,
                            style = subtitleStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = if (isYearView) null else TextAutoSize.StepBased(
                                minFontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                maxFontSize = subtitleStyle.fontSize,
                            ),
                            modifier = if (isYearView) Modifier else when (yearViewCalendar) {
                                null, mainCalendar, secondaryCalendar -> Modifier
                                else -> Modifier
                                    .clip(MaterialTheme.shapes.extraLarge)
                                    .background(LocalContentColor.current.copy(alpha = .175f))
                                    .clickable(
                                        onClickLabel = buildString {
                                            append(stringResource(Res.string.cancel))
                                            append(" ")
                                            append(stringResource(Res.string.year_view))
                                        },
                                    ) { onYearViewCalendarChange(null) }
                                    .padding(horizontal = 8.dp)
                            },
                        )
                    }
                }
            }
        },
        colors = appTopAppBarColors(),
        navigationIcon = {
            if (isYearView || isAddEventBoxEnabled || !isCalendarPagerVisible) PredictiveBackHandler { flow ->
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
            AnimatedVisibility(visible = isYearView) {
                TodayActionButton(visible = yearViewOffset != 0 && !yearViewIsInYearSelection) {
                    onYearViewCalendarChange(mainCalendar)
                    coroutineScope.launch {
                        YearViewCommand.TodayMonth.execute(
                            yearViewLazyListState,
                            yearViewScale,
                        )
                    }
                }
            }
            AnimatedVisibility(visible = isYearView && !yearViewIsInYearSelection) {
                AppIconButton(
                    icon = keyboardArrowDownIcon,
                    title = stringResource(Res.string.next_x, stringResource(Res.string.year)),
                ) {
                    coroutineScope.launch {
                        YearViewCommand.NextMonth.execute(
                            yearViewLazyListState,
                            yearViewScale,
                        )
                    }
                }
            }
            AnimatedVisibility(isYearView && !yearViewIsInYearSelection) {
                AppIconButton(
                    icon = keyboardArrowUpIcon,
                    title = stringResource(Res.string.previous_x, stringResource(Res.string.year)),
                ) {
                    coroutineScope.launch {
                        YearViewCommand.PreviousMonth.execute(
                            yearViewLazyListState,
                            yearViewScale,
                        )
                    }
                }
            }

            AnimatedVisibility(!isYearView) {
                TodayActionButton(
                    visible = selectedMonthOffset != 0 || isHighlighted || isAddEventBoxEnabled,
                    shortcut = if (isAddEventBoxEnabled) null else "Ctrl+T",
                ) {
                    if (isAddEventBoxEnabled) onAddEventBoxEnabledChange(false) else {
                        onYearViewCalendarChange(null)
                        bringDay(today, false, false)
                    }
                }
            }
            AnimatedVisibility(!isYearView) {
                AppIconButton(
                    icon = searchIcon,
                    title = stringResource(Res.string.search_in_events),
                    shortcut = "Ctrl+F",
                    onClick = openSearch,
                )
            }
            AnimatedVisibility(!isYearView) {
                Menu(
                    selectedDay = selectedDay,
                    selectedMonthOffset = selectedMonthOffset,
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
    selectedMonthOffset: Int,
    isTalkBackEnabled: Boolean,
    today: Jdn,
    now: Long,
) {
    val context = LocalContext.current
    val resources = LocalResources.current

    var showDatePickerDialog by rememberSaveable { mutableStateOf(false) }
    if (showDatePickerDialog) DatePickerDialog(
        initialJdn = selectedDay,
        onDismissRequest = { showDatePickerDialog = false },
        today = today,
        onSuccess = { bringDay(it, true, false) },
    )

    var showShiftWorkDialog by rememberSaveable { mutableStateOf(false) }
    if (showShiftWorkDialog) ShiftWorkDialog(
        selectedJdn = selectedDay,
        onDismissRequest = { showShiftWorkDialog = false },
    )

    var showPlanetaryHoursDialog by rememberSaveable { mutableStateOf(false) }
    if (showPlanetaryHoursDialog) coordinates?.also {
        PlanetaryHoursDialog(
            coordinates = it,
            now = GregorianCalendar().apply { timeInMillis = now }.millisOn(selectedDay),
            isToday = today == selectedDay,
        ) { showPlanetaryHoursDialog = false }
    }

    val coroutineScope = rememberCoroutineScope()

    ThreeDotsDropdownMenu { closeMenu ->
        AppDropdownMenuItem({ Text(stringResource(Res.string.select_date)) }) {
            closeMenu()
            showDatePickerDialog = true
        }

        AppDropdownMenuItem({ Text(stringResource(Res.string.shift_work_settings)) }) {
            closeMenu()
            showShiftWorkDialog = true
        }

        val shareFacilitator = ShareFacilitator.create(stringResource(Res.string.calendar))
        if (coordinates != null) AppDropdownMenuItem(text = { Text(stringResource(Res.string.month_pray_times)) }) {
            closeMenu()
            val selectedMonth = mainCalendar.getMonthStartFromMonthsDistance(
                baseJdn = today,
                monthsDistance = selectedMonthOffset,
            )
            coroutineScope.launch {
                shareFacilitator.openHtmlInBrowser(prayTimeHtmlReport(resources, selectedMonth))
            }
        }
        if (coordinates != null && isAstronomicalExtraFeaturesEnabled) AppDropdownMenuItem(
            { Text(stringResource(Res.string.planetary_hours)) },
        ) {
            showPlanetaryHoursDialog = true
            closeMenu()
        }

        HorizontalDivider()

        @Composable
        fun <T> ActionItem(
            item: T,
            action: () -> Unit,
            prefKey: String,
            titleRes: StringResource,
            preferredAction: T,
            swipeIcon: ImageVector,
            valueToStoreOnClick: () -> String,
        ) {
            AppDropdownMenuItem(
                text = { Text(stringResource(titleRes)) },
                trailingIcon = {
                    if (!isTalkBackEnabled) Box(
                        Modifier.clickable(null, ripple(bounded = false)) {
                            context.preferences.edit { putString(prefKey, valueToStoreOnClick()) }
                        },
                    ) {
                        val alpha by animateFloatAsState(if (preferredAction == item) 1f else .2f)
                        val color = LocalContentColor.current.copy(alpha = alpha)
                        Icon(imageVector = swipeIcon, contentDescription = null, tint = color)
                    }
                },
            ) {
                closeMenu()
                action()
            }
        }

        swipeUpActions.forEach { [item, action] ->
            if (item != SwipeUpAction.None) ActionItem(
                item = item,
                action = action,
                prefKey = PREF_SWIPE_UP_ACTION,
                titleRes = item.titleRes,
                preferredAction = preferredSwipeUpAction,
                swipeIcon = swipeUpOutlinedIcon,
            ) { (if (preferredSwipeUpAction == item) SwipeUpAction.None else item).name }
        }

        swipeDownActions.forEach { [item, action] ->
            if (item != SwipeDownAction.None) ActionItem(
                item = item,
                action = action,
                prefKey = PREF_SWIPE_DOWN_ACTION,
                titleRes = item.titleRes,
                preferredAction = preferredSwipeDownAction,
                swipeIcon = swipeDownOutlinedIcon,
            ) { (if (preferredSwipeDownAction == item) SwipeDownAction.None else item).name }
        }

        HorizontalDivider()

        AppDropdownMenuCheckableItem(
            text = { Text(stringResource(Res.string.week_number)) },
            isChecked = isShowWeekOfYearEnabled,
            onValueChange = {
                context.preferences.edit { putBoolean(PREF_SHOW_WEEK_OF_YEAR_NUMBER, it) }
                closeMenu()
            },
        )

        // It doesn't have any effect in talkback ui, let's disable it there to avoid the confusion
        if (isTalkBackEnabled || enabledCalendars.size == 1) return@ThreeDotsDropdownMenu

        var showSecondaryCalendarSubMenu by rememberSaveable { mutableStateOf(false) }
        AppDropdownMenuExpandableItem(
            text = { Text(stringResource(Res.string.show_secondary_calendar)) },
            isExpanded = showSecondaryCalendarSubMenu,
            onClick = { showSecondaryCalendarSubMenu = !showSecondaryCalendarSubMenu },
        )

        (listOf(null) + enabledCalendars.drop(1)).forEach { calendar ->
            AnimatedVisibility(showSecondaryCalendarSubMenu) {
                AppDropdownMenuRadioItem(
                    text = { Text(stringResource(calendar?.title ?: Res.string.none)) },
                    isSelected = calendar == secondaryCalendar,
                ) {
                    context.preferences.edit {
                        if (calendar == null) remove(PREF_SECONDARY_CALENDAR_IN_TABLE) else {
                            putBoolean(PREF_SECONDARY_CALENDAR_IN_TABLE, true)
                            val newOtherCalendars =
                                listOf(calendar) + (enabledCalendars.drop(1) - calendar)
                            putString(
                                PREF_OTHER_CALENDARS_KEY,
                                // Put the chosen calendars at the first of calendars priorities
                                newOtherCalendars.joinToString(","),
                            )
                        }
                    }
                    closeMenu()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoxScope.TabEditButton(
    action: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    Row(
        modifier = modifier
            .padding(end = 12.dp)
            .align(Alignment.TopEnd)
            .height(48.dp),
    ) {
        AnimatedVisibility(visible = visible) {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
                tooltip = { PlainTooltip { Text(title) } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = action, modifier = Modifier.alpha(.5f)) {
                    Icon(
                        imageVector = editIcon,
                        contentDescription = title,
                    )
                }
            }
        }
    }
}
