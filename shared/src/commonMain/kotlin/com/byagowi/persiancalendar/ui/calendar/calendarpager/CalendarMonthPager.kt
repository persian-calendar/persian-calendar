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
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import io.github.persiancalendar.calendar.AbstractDate
import kotlinx.coroutines.launch

@Composable
fun CalendarMonthPager(
    state: CalendarPagerState,
    calendar: Calendar,
    today: Jdn,
    modifier: Modifier = Modifier,
    content: @Composable (AbstractDate, Jdn) -> Unit,
) {
    Box(modifier) {
        HorizontalPager(
            state = state,
            modifier = Modifier.skipZeroWidthPager(),
            verticalAlignment = Alignment.Top,
        ) { page ->
            val start = calendar.getMonthStartFromMonthsDistance(today, -applyOffset(page))
            content(start, Jdn(start))
        }
    }
}

@Composable
fun CalendarPagerState.monthArrows(): PageArrowAction {
    val scope = rememberCoroutineScope()
    return { previous, year ->
        scope.launch {
            val page = clampPageNumber(currentPage + (if (year) 12 else 1) * if (previous) -1 else 1)
            if (year) scrollToPage(page) else animateScrollToPage(page)
        }
    }
}

// With zero width and no spacing, PagerMeasure can compose every remaining page
// because each measured page advances the viewport offset by zero.
fun Modifier.skipZeroWidthPager() =
    layout { measurable, constraints ->
        if (constraints.maxWidth == 0) {
            layout(0, constraints.minHeight) {}
        } else {
            val pager = measurable.measure(constraints)
            layout(pager.width, pager.height) { pager.place(0, 0) }
        }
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

fun pageForMonthsDistance(monthsDistance: Int) = clampPageNumber(applyOffset(monthsDistance))
