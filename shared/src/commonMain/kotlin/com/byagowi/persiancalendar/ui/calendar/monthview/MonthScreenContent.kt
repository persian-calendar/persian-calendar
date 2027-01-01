package com.byagowi.persiancalendar.ui.calendar.monthview

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.month_view
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.nth_week_of_year
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.week
import com.byagowi.persiancalendar.shared.generated.resources.week_days_name_column
import com.byagowi.persiancalendar.ui.calendar.CalendarEventsRow
import com.byagowi.persiancalendar.ui.calendar.calendarpager.MonthColors
import com.byagowi.persiancalendar.ui.calendar.calendarpager.calendarPagerSize
import com.byagowi.persiancalendar.ui.calendar.calendarpager.outOfMonthAlpha
import com.byagowi.persiancalendar.ui.calendar.calendarpager.pagerArrowSizeAndPadding
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowDownIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowUpIcon
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import io.github.persiancalendar.calendar.AbstractDate
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun <E> MonthScreenContent(
    initiallySelectedDay: Jdn,
    today: Jdn,
    mainCalendar: Calendar,
    numeral: Numeral,
    mainCalendarNumeral: Numeral,
    monthName: (AbstractDate) -> String,
    weekStart: WeekDay,
    weekEnds: Set<WeekDay>,
    weekTitle: @Composable (WeekDay) -> String,
    shortTitle: @Composable (WeekDay) -> String,
    isShowWeekOfYearEnabled: Boolean,
    monthColors: MonthColors,
    todayCircleWidth: Dp,
    isLandscape: Boolean,
    navigationIcon: @Composable () -> Unit,
    select: (Jdn) -> Unit,
    dayDescription: (Jdn) -> String?,
    weekEvents: @Composable (Jdn) -> List<List<E>>,
    eventTitle: (E) -> String,
    eventColor: @Composable (E) -> Color,
    holiday: (E) -> Boolean,
    onEventClick: (Jdn, E, SnackbarHostState) -> Unit,
    modifier: Modifier = Modifier,
    datePicker: (@Composable (Jdn, () -> Unit, (Jdn) -> Unit) -> Unit)? = null,
    preload: @Composable (Jdn) -> Unit = {},
    bottomSurface: @Composable (Modifier) -> Unit = {},
) {
    var picking by remember { mutableStateOf(false) }
    var origin by remember { mutableStateOf(initiallySelectedDay) }
    val initialItem = ITEMS_COUNT / 2
    val state = rememberLazyListState(initialItem, 0)
    val monthStart = Jdn(mainCalendar.getMonthStartFromMonthsDistance(origin, 0))
    val baseJdn = monthStart - (monthStart.weekDay - weekStart)
    val focusedJdn by remember(baseJdn, monthStart) {
        derivedStateOf {
            val index = state.firstVisibleItemIndex
            if (index == initialItem) monthStart else indexToJdn(baseJdn, index) + 3
        }
    }
    preload(focusedJdn)
    val focusedDate = focusedJdn on mainCalendar
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    if (picking)
        datePicker?.invoke(focusedJdn, { picking = false }) {
            origin = it
            coroutineScope.launch { state.scrollToItem(initialItem) }
        }
    Scaffold(
        modifier =
            modifier
                .background(MaterialTheme.colorScheme.surface.copy(alpha = .15f)),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                title = {
                    val date = focusedDate
                    val screenTitle = stringResource(Res.string.month_view)
                    val pick = if (datePicker == null) Modifier else Modifier.clickable { picking = true }
                    Column(pick.semantics { this.contentDescription = screenTitle }) {
                        Crossfade(targetState = monthName(date)) { state ->
                            Text(state, style = MaterialTheme.typography.titleLarge)
                        }
                        Crossfade(targetState = numeral.format(date.year)) { state ->
                            Text(state, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                },
                navigationIcon = navigationIcon,
                actions = {
                    TodayActionButton(
                        visible =
                            remember {
                                derivedStateOf { state.firstVisibleItemIndex != initialItem }
                            }.value,
                    ) { coroutineScope.launch { state.animateScrollToItem(index = initialItem) } }
                    AppIconButton(
                        icon = keyboardArrowDownIcon,
                        title = stringResource(Res.string.next_x, stringResource(Res.string.week)),
                    ) {
                        coroutineScope.launch {
                            state.animateScrollToItem(index = (state.firstVisibleItemIndex + 1).coerceAtMost(ITEMS_COUNT - 1))
                        }
                    }
                    AppIconButton(
                        icon = keyboardArrowUpIcon,
                        title =
                            stringResource(
                                Res.string.previous_x,
                                stringResource(Res.string.week),
                            ),
                    ) {
                        coroutineScope.launch {
                            state.animateScrollToItem(index = (state.firstVisibleItemIndex - 1).coerceAtLeast(0))
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val bottomPadding = paddingValues.calculateBottomPadding()
            val pagerSize = calendarPagerSize(isLandscape, maxWidth, maxHeight, bottomPadding)
            val [width, suggestedHeight] = pagerSize
            val cellWidth = (width - (pagerArrowSizeAndPadding * 2).dp) / 10
            val cellHeight = suggestedHeight / 7
            val density = LocalDensity.current
            val diameter = min(cellWidth, cellHeight)

            Column(
                modifier =
                    Modifier
                        .padding(top = paddingValues.calculateTopPadding())
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                val defaultWidthReduction = 2.dp
                val weekOfYearWeight = .625f
                Row {
                    if (isShowWeekOfYearEnabled) Spacer(Modifier.weight(weekOfYearWeight))
                    repeat(7) { column ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
                                    .size(diameter)
                                    .weight(1f),
                        ) {
                            val weekDay = weekStart + column
                            val description =
                                stringResource(
                                    Res.string.week_days_name_column,
                                    weekTitle(weekDay),
                                )
                            Text(
                                shortTitle(weekDay),
                                fontSize = with(density) { (diameter * .6f).toSp() },
                                modifier =
                                    Modifier
                                        .alpha(AppBlendAlpha)
                                        .semantics { this.contentDescription = description },
                            )
                        }
                    }
                }
                val indicatorFillColor by animateColor(monthColors.indicatorFill)
                val holidaysFillColor by animateColor(monthColors.holidaysFill)
                val todayOutlineColor by animateColor(monthColors.todayOutline)
                val holidaysColor by animateColor(monthColors.holidays)
                val itemHeight = with(density) { 20.sp.toDp() }
                LazyColumn(state = state) {
                    items(ITEMS_COUNT) { index ->
                        val weekJdn = indexToJdn(baseJdn, index)
                        val events = weekEvents(weekJdn)
                        CalendarEventsRow(
                            events = events,
                            numeral = numeral,
                            eventTitle = eventTitle,
                            eventColor = eventColor,
                            onEventClick = { column, event ->
                                onEventClick(weekJdn + column, event, snackbarHostState)
                            },
                            horizontalPadding = 0.dp,
                            defaultWidthReduction = defaultWidthReduction,
                            itemsTextStyle =
                                MaterialTheme.typography.labelSmall.copy(
                                    textDirection = TextDirection.Content,
                                ),
                            itemHeight = itemHeight,
                            defaultItems = 7,
                            shape = MaterialTheme.shapes.extraSmall,
                            header = {
                                if (isShowWeekOfYearEnabled) {
                                    val dayDate = weekJdn on mainCalendar
                                    val monthStartDate =
                                        mainCalendar.createDate(dayDate.year, dayDate.month, 1)
                                    val startOfYearJdn =
                                        Jdn(mainCalendar, monthStartDate.year, 1, 1)
                                    val formattedWeekNumber =
                                        numeral.format(
                                            weekJdn.getWeekOfYear(startOfYearJdn, weekStart),
                                        )
                                    val description =
                                        stringResource(
                                            Res.string.nth_week_of_year,
                                            formattedWeekNumber,
                                        )
                                    Box(
                                        modifier =
                                            Modifier
                                                .padding(top = 6.dp)
                                                .alpha(AppBlendAlpha)
                                                .semantics { this.contentDescription = description }
                                                .weight(weekOfYearWeight),
                                        contentAlignment = Alignment.TopCenter,
                                    ) {
                                        Text(
                                            text = formattedWeekNumber,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                    }
                                }
                            },
                        ) { column, content ->
                            val jdn = weekJdn + column
                            val dayDate = jdn on mainCalendar
                            val isHoliday =
                                events[column].any(holiday) || jdn.weekDay in weekEnds
                            val isToday = jdn == today
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier =
                                    Modifier
                                        .defaultMinSize(minHeight = 2.dp + itemHeight * 3 + diameter)
                                        .fillMaxSize()
                                        .clickable { select(jdn) },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier =
                                        Modifier
                                            .size(diameter)
                                            .aspectRatio(1f)
                                            .alpha(
                                                animateFloatAsState(
                                                    if (focusedDate.month == dayDate.month && focusedDate.year == dayDate.year)
                                                        1f
                                                    else
                                                        outOfMonthAlpha,
                                                ).value,
                                            ).then(
                                                if (isToday)
                                                    Modifier.border(
                                                        width = todayCircleWidth,
                                                        color = todayOutlineColor,
                                                        shape = CircleShape,
                                                    )
                                                else
                                                    Modifier,
                                            ).clip(CircleShape)
                                            .background(
                                                when {
                                                    isHoliday && initiallySelectedDay == jdn && !isToday -> holidaysColor
                                                    initiallySelectedDay == jdn && !isToday -> indicatorFillColor
                                                    isHoliday -> holidaysFillColor
                                                    else -> Color.Transparent
                                                },
                                            ),
                                ) {
                                    Text(
                                        mainCalendarNumeral.format(dayDate.dayOfMonth),
                                        color =
                                            when {
                                                initiallySelectedDay == jdn && !isToday -> MaterialTheme.colorScheme.background
                                                isHoliday -> holidaysColor
                                                else -> LocalContentColor.current
                                            },
                                        style = MaterialTheme.typography.titleLarge,
                                        modifier =
                                            Modifier.semantics {
                                                dayDescription(jdn)?.let { contentDescription = it }
                                            },
                                    )
                                }
                                content()
                            }
                        }
                    }
                }
            }
            bottomSurface(Modifier.align(Alignment.BottomCenter).height(0.dp))
        }
    }
}

private fun indexToJdn(baseJdn: Jdn, index: Int) = baseJdn + (index - ITEMS_COUNT / 2) * 7

private const val ITEMS_COUNT = 5000 * 2
