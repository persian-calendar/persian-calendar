package com.byagowi.persiancalendar.ui.calendar.times

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.calendar.PrayerTimeGrid
import com.byagowi.persiancalendar.ui.theme.nextTimeColor
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.getEnabledAlarms
import com.byagowi.persiancalendar.utils.toGregorianCalendar
import io.github.persiancalendar.praytimes.PrayTimes
import java.util.Date

@Composable
fun Times(
    isExpanded: Boolean,
    prayTimes: PrayTimes,
    now: Long,
    isToday: Boolean,
    isJafari: Boolean,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    val context = LocalContext.current
    val anyAthanEnabled = remember { getEnabledAlarms(context).isNotEmpty() }
    PrayerTimeGrid(
        expanded = isExpanded,
        times = prayTimes,
        isJafari = isJafari,
        currentHour = if (isToday) Clock(Date(now).toGregorianCalendar()).value else null,
        landscape = isLandscape(),
        showAthan = (anyAthanEnabled || isExpanded) && language.isPersian,
        nextColor = nextTimeColor(),
        format = { Clock(it).toFormattedString(calendarText) },
        modifier = modifier,
    )
}
