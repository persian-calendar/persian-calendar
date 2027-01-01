package com.byagowi.persiancalendar.ui.calendar.calendarpager

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp

fun homeCalendarPagerSize(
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
    } else {
        DpSize(
            maxWidth,
            (maxHeight / 2f).coerceIn(280.dp, 440.dp).let { if (twoRows) it / 7 * 2 else it },
        )
    }
}
