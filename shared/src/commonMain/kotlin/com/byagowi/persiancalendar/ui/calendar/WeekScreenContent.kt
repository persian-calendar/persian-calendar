package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.shared.generated.resources.day_view
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.week
import com.byagowi.persiancalendar.shared.generated.resources.week_view
import com.byagowi.persiancalendar.ui.calendar.calendarpager.PageArrowAction
import com.byagowi.persiancalendar.ui.calendar.calendarpager.calendarPagerSize
import com.byagowi.persiancalendar.ui.calendar.calendarpager.skipZeroWidthPager
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.AppTooltip
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.calendarViewDayIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.calendarViewWeekIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowLeftIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowRightIcon
import com.byagowi.persiancalendar.ui.theme.appTopAppBarColors
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

class WeekPage(
    val start: Jdn,
    val selected: Jdn,
    val select: (Jdn) -> Unit,
    val days: Int,
    val hasWeekPager: Boolean,
    val width: Dp,
    val bottomPadding: Dp,
    val scroll: ScrollState,
    val scale: MutableFloatState,
    val initialScroll: Int,
    val cellHeight: Dp,
    val editing: Boolean,
    val setEditing: (Boolean) -> Unit,
    val setAddAction: (() -> Unit) -> Unit,
)

@Composable
fun SharedTransitionScope.WeekScreenContent(
    initiallySelectedDay: Jdn,
    today: Jdn,
    weekStart: WeekDay,
    commandBringDay: (Jdn) -> Unit,
    navigateUp: () -> Unit,
    snackbarHostState: SnackbarHostState,
    isGradient: Boolean,
    swipeDownCloses: Boolean,
    windowHeightPx: Int?,
    heading: @Composable (Jdn, Boolean) -> Unit,
    navigation: @Composable (Boolean, () -> Unit) -> Unit,
    surface: @Composable (Boolean, @Composable () -> Unit) -> Unit,
    weekHeader: @Composable (DpSize, Jdn, Jdn, Boolean, (Jdn) -> Unit, PageArrowAction, Modifier) -> Unit,
    modifier: Modifier = Modifier,
    showCompactArrows: Boolean = false,
    content: @Composable (WeekPage, Modifier) -> Unit,
) {
    var selectedDay by rememberSaveable { mutableStateOf(initiallySelectedDay) }
    var isHighlighted by rememberSaveable { mutableStateOf(selectedDay != today) }
    commandBringDay(selectedDay)
    val coroutineScope = rememberCoroutineScope()
    // Restored page indices must keep referring to the same dates after midnight.
    val anchor = rememberSaveable { today }
    val pages = remember(anchor, weekStart) { WeekPagerDates(anchor, weekStart) }
    val weekPagerState = rememberPagerState(initialPage = pages.weekPage(selectedDay)) { weeksLimit }
    val dayPagerState = rememberPagerState(initialPage = pages.dayPage(selectedDay)) { daysLimit }
    var isWeekView by rememberSaveable { mutableStateOf(true) }
    val setSelectedDayInWeekPager = { jdn: Jdn ->
        selectedDay = jdn
        isHighlighted = true
        if (!isWeekView)
            coroutineScope.launch {
                val destination = pages.dayPage(jdn)
                if (abs(destination - dayPagerState.currentPage) > 1) {
                    dayPagerState.scrollToPage(destination)
                } else {
                    dayPagerState.animateScrollToPage(destination)
                }
            }
    }

    val density = LocalDensity.current
    val hasWeeksPager =
        LocalWindowInfo.current.containerSize.height > with(density) { 600.dp.toPx() }
    var isAddEventBoxEnabled by remember { mutableStateOf(false) }

    val todayButtonAction = {
        isAddEventBoxEnabled = false
        selectedDay = today
        isHighlighted = false

        coroutineScope.launch {
            val destination = pages.weekPage(today)
            if (abs(weekPagerState.currentPage - destination) == 1) {
                weekPagerState.animateScrollToPage(destination)
            } else {
                weekPagerState.scrollToPage(destination)
            }
        }

        if (!isWeekView)
            coroutineScope.launch {
                val destination = pages.dayPage(today)
                if (abs(dayPagerState.currentPage - destination) == 1) {
                    dayPagerState.animateScrollToPage(destination)
                } else {
                    dayPagerState.scrollToPage(destination)
                }
            }
    }

    var previousToday by rememberSaveable { mutableStateOf(today) }
    LaunchedEffect(today) {
        if (today != previousToday && selectedDay == previousToday && !isHighlighted) {
            todayButtonAction()
        }
        previousToday = today
    }

    var addAction by remember { mutableStateOf({}) }

    fun onSwipeDown(isUp: Boolean) {
        if (!isUp && swipeDownCloses) navigateUp()
    }

    var fabPlaceholderHeight by remember { mutableStateOf<Dp?>(null) }
    WeekModeTransition(isWeekView, modifier) { isWeekViewState, toggleModifier, daysModifier ->
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                AddEventButton(
                    isGradient = isGradient,
                    onClick = addAction,
                    modifier =
                        Modifier
                            .renderInSharedTransitionScopeOverlay()
                            .onGloballyPositioned {
                                if (windowHeightPx != null)
                                    fabPlaceholderHeight = with(density) {
                                        (windowHeightPx - it.positionInWindow().y).toDp()
                                    } + 4.dp
                            }.padding(end = 8.dp),
                )
            },
            topBar = {
                @OptIn(ExperimentalMaterial3Api::class) TopAppBar(
                    modifier = Modifier.detectSwipe { ::onSwipeDown },
                    title = {
                        Column(
                            Modifier.clickable(
                                interactionSource = null,
                                indication = ripple(bounded = false),
                                onClickLabel =
                                    stringResource(
                                        if (!isWeekView) Res.string.week_view else Res.string.calendar,
                                    ),
                            ) { if (!isWeekView) isWeekView = true else navigateUp() },
                        ) {
                            heading(selectedDay, hasWeeksPager)
                        }
                    },
                    colors = appTopAppBarColors(),
                    navigationIcon = {
                        navigation(isAddEventBoxEnabled) {
                            if (isAddEventBoxEnabled) isAddEventBoxEnabled = false else navigateUp()
                        }
                    },
                    actions = {
                        TodayActionButton(isHighlighted || isAddEventBoxEnabled) {
                            todayButtonAction()
                        }
                        if (!hasWeeksPager && showCompactArrows) {
                            val unit = stringResource(if (isWeekViewState) Res.string.week else Res.string.day)
                            val pager = if (isWeekViewState) weekPagerState else dayPagerState

                            fun move(delta: Int) {
                                coroutineScope.launch {
                                    pager.animateScrollToPage((pager.currentPage + delta).coerceIn(0, pager.pageCount - 1))
                                }
                            }
                            AppIconButton(keyboardArrowLeftIcon, stringResource(Res.string.previous_x, unit)) { move(-1) }
                            AppIconButton(keyboardArrowRightIcon, stringResource(Res.string.next_x, unit)) { move(1) }
                        }
                        IconButton(
                            onClick = {
                                isWeekView = !isWeekView
                                if (!isWeekView)
                                    coroutineScope.launch {
                                        dayPagerState.scrollToPage(pages.dayPage(selectedDay))
                                    }
                            },
                            modifier = toggleModifier,
                        ) {
                            val title =
                                if (isWeekView)
                                    stringResource(Res.string.day_view)
                                else
                                    stringResource(Res.string.week_view)
                            AppTooltip(title) {
                                if (isWeekViewState)
                                    Icon(calendarViewDayIcon, title)
                                else
                                    Icon(calendarViewWeekIcon, title)
                            }
                        }
                    },
                )
            },
        ) { paddingValues ->
            val bottomPadding = paddingValues.calculateBottomPadding().coerceAtLeast(16.dp)
            BoxWithConstraints(Modifier.padding(top = paddingValues.calculateTopPadding())) {
                val screenWidth =
                    this.maxWidth -
                        WindowInsets.safeDrawing.asPaddingValues().let {
                            val direction = LocalLayoutDirection.current
                            it.calculateStartPadding(direction) + it.calculateEndPadding(direction)
                        }
                val pagerSize =
                    calendarPagerSize(false, this.maxWidth, this.maxHeight, bottomPadding, true)
                // Don't show weeks pager if there isn't enough space
                Column {
                    val arrows: PageArrowAction = { previous, _ ->
                        coroutineScope.launch {
                            val target = weekPagerState.currentPage + if (previous) -1 else 1
                            weekPagerState.animateScrollToPage(target.coerceIn(0, weeksLimit - 1))
                        }
                    }
                    val scale = remember { mutableFloatStateOf(1f) }
                    val cellHeight = (defaultCellHeight * scale.floatValue).dp
                    val initialScroll =
                        with(density) { (cellHeight * initialHour * scale.floatValue - 16.dp).roundToPx() }
                    val scrollState = rememberScrollState(initialScroll)

                    @Composable
                    fun PageContent(start: Jdn, days: Int, current: Boolean, pageModifier: Modifier) {
                        content(
                            WeekPage(
                                start, selectedDay,
                                if (days == 7) {
                                    setSelectedDayInWeekPager
                                } else {
                                    {
                                        selectedDay = it
                                        isHighlighted = true
                                    }
                                },
                                days, hasWeeksPager,
                                screenWidth, fabPlaceholderHeight ?: 0.dp, scrollState, scale, initialScroll,
                                cellHeight, isAddEventBoxEnabled, { isAddEventBoxEnabled = it },
                                { if (current) addAction = it },
                            ),
                            pageModifier,
                        )
                    }

                    HorizontalPager(
                        state = weekPagerState,
                        verticalAlignment = Alignment.Top,
                        pageSpacing = 2.dp,
                    ) { page ->
                        Column {
                            val pageWeekStart = pages.weekStartDate(page)
                            val isCurrentPage = weekPagerState.currentPage == page
                            LaunchedEffect(isCurrentPage) {
                                if (isCurrentPage && selectedDay - pageWeekStart !in 0..<7) {
                                    val pageDay = pageWeekStart.dayInWeek(selectedDay.weekDay)
                                    setSelectedDayInWeekPager(pageDay)
                                    isHighlighted = today != pageDay
                                }
                            }

                            if (hasWeeksPager)
                                weekHeader(
                                    pagerSize, pageWeekStart, selectedDay, isHighlighted, setSelectedDayInWeekPager,
                                    arrows, Modifier.detectSwipe { ::onSwipeDown },
                                )
                            if (isWeekViewState)
                                surface(initiallySelectedDay - pageWeekStart !in 0..<7) {
                                    PageContent(pageWeekStart, 7, isCurrentPage, if (isCurrentPage) daysModifier else Modifier)
                                }
                        }
                    }

                    if (!isWeekViewState)
                        surface(false) {
                            HorizontalPager(
                                modifier = daysModifier.skipZeroWidthPager(),
                                state = dayPagerState,
                                verticalAlignment = Alignment.Top,
                            ) { page ->
                                val isCurrentPage = dayPagerState.currentPage == page
                                val pageDay = pages.day(page)

                                LaunchedEffect(isCurrentPage) {
                                    if (isCurrentPage) {
                                        selectedDay = pageDay
                                        if (today != pageDay) isHighlighted = true
                                        val destination = pages.weekPage(pageDay)
                                        if (abs(destination - weekPagerState.currentPage) > 1) {
                                            weekPagerState.scrollToPage(destination)
                                        } else {
                                            weekPagerState.animateScrollToPage(destination)
                                        }
                                    }
                                }

                                PageContent(pageDay, 1, isCurrentPage, Modifier)
                            }
                        }
                }
            }
        }
    }
}

fun Jdn.dayInWeek(weekday: WeekDay) = this + (weekday - weekDay)

class WeekPagerDates(private val anchor: Jdn, private val firstDay: WeekDay) {
    private val first = anchor - (anchor.weekDay - firstDay)

    fun weekPage(day: Jdn) = (day - (day.weekDay - firstDay) - first) / 7 + weeksLimit / 2

    fun weekStartDate(page: Int) = first + (page - weeksLimit / 2) * 7

    fun dayPage(day: Jdn) = day - anchor + daysLimit / 2

    fun day(page: Int) = anchor + (page - daysLimit / 2)
}

private const val weeksLimit = 25000 // this should be an even number
private const val daysLimit = 175000 // this should be an even number
