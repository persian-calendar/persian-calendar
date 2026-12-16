package com.byagowi.persiancalendar.ui.calendar.calendarpager

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.secondaryCalendar
import com.byagowi.persiancalendar.ui.calendar.DeviceCalendarEventsCache
import com.byagowi.persiancalendar.utils.AddEventData
import kotlinx.coroutines.launch

@Composable
fun CalendarPager(
    selectedDay: Jdn,
    isHighlighted: Boolean,
    deviceCalendarEventsCache: DeviceCalendarEventsCache,
    changeSelectedDay: (Jdn) -> Unit,
    calendarPagerState: CalendarPagerState,
    yearViewCalendar: Calendar?,
    addEvent: (AddEventData) -> Unit,
    today: Jdn,
    suggestedPagerSize: DpSize,
    navigateToWeek: (Jdn) -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val daysTable = daysTable(
        suggestedPagerSize = suggestedPagerSize,
        addEvent = addEvent,
        today = today,
        setSelectedDay = changeSelectedDay,
        onWeekClick = navigateToWeek,
        arrowAction = { isPrevious, isLongClick ->
            coroutineScope.launch {
                val page = clampPageNumber(
                    calendarPagerState.currentPage + (if (isLongClick) 12 else 1) * if (isPrevious) -1 else 1,
                )
                if (isLongClick) calendarPagerState.scrollToPage(page)
                else calendarPagerState.animateScrollToPage(page)
            }
        },
        secondaryCalendar = yearViewCalendar.takeIf { it != mainCalendar } ?: secondaryCalendar,
    )

    Box(modifier) {
        HorizontalPager(
            state = calendarPagerState,
            modifier = Modifier.skipZeroWidthPager(),
            verticalAlignment = Alignment.Top,
        ) { page ->
            val monthStartDate =
                mainCalendar.getMonthStartFromMonthsDistance(today, -applyOffset(page))
            val monthStartJdn = Jdn(monthStartDate)
            val monthDeviceEvents = deviceCalendarEventsCache.getDeviceEventsOfDays(
                monthStartJdn, days = 32, limit = 750,
            ).data
            daysTable(
                monthStartDate,
                monthStartJdn,
                monthDeviceEvents,
                null,
                isHighlighted,
                selectedDay,
            )
        }
    }
}

// With zero width and no spacing, PagerMeasure can compose every remaining page
// because each measured page advances the viewport offset by zero.
internal fun Modifier.skipZeroWidthPager() = layout { measurable, constraints ->
    if (constraints.maxWidth == 0) {
        layout(0, constraints.minHeight) {}
    } else {
        val pager = measurable.measure(constraints)
        layout(pager.width, pager.height) { pager.place(0, 0) }
    }
}

internal fun homeCalendarPagerSize(
    usePanes: Boolean,
    maxWidth: Dp,
    maxHeight: Dp,
    bottomPadding: Dp,
): DpSize {
    val availableHeight = (maxHeight - bottomPadding).coerceAtLeast(0.dp)
    if (usePanes) {
        val width = (maxWidth * .48f).coerceAtMost(560.dp)
        return DpSize(width, width.coerceAtMost(availableHeight))
    }
    // Leave space for the details tabs even in a short split-screen window.
    val size = calendarPagerSize(false, maxWidth, maxHeight, bottomPadding)
    return DpSize(maxWidth, size.height.coerceAtMost(availableHeight * .65f))
}

fun calendarPagerSize(
    isLandscape: Boolean,
    maxWidth: Dp,
    maxHeight: Dp,
    bottomPadding: Dp,
    twoRows: Boolean = false,
): DpSize {
    return if (isLandscape) {
        val width = (maxWidth * 45 / 100).coerceAtMost(400.dp)
        val height = 400.dp.coerceAtMost(maxHeight - bottomPadding).coerceAtLeast(10.dp)
        DpSize(width, height)
    } else DpSize(
        maxWidth,
        (maxHeight / 2f).coerceIn(280.dp, 440.dp).let { if (twoRows) it / 7 * 2 else it },
    )
}

typealias CalendarPagerState = PagerState

@Composable
fun calendarPagerState(initialMonthsDistance: Int): CalendarPagerState =
    rememberPagerState(
        initialPage = pageForMonthsDistance(initialMonthsDistance),
        pageCount = ::monthsLimit,
    )

private const val monthsLimit = 5000 // this should be an even number

fun clampPageNumber(pageNumber: Int) = pageNumber.coerceIn(0..<monthsLimit)

fun applyOffset(monthsDistance: Int) = monthsLimit / 2 - monthsDistance

internal fun pageForMonthsDistance(monthsDistance: Int) = clampPageNumber(applyOffset(monthsDistance))
