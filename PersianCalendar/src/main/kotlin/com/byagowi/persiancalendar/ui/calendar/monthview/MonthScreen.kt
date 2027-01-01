package com.byagowi.persiancalendar.ui.calendar.monthview

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.shortTitle
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.LocalWeekPreferences
import com.byagowi.persiancalendar.ui.calendar.DeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.calendar.SwipeDownAction
import com.byagowi.persiancalendar.ui.calendar.calendarpager.todayCircleWidth
import com.byagowi.persiancalendar.ui.calendar.detectSwipe
import com.byagowi.persiancalendar.ui.calendar.eventColor
import com.byagowi.persiancalendar.ui.calendar.rememberSwipePreferences
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.theme.appMonthColors
import com.byagowi.persiancalendar.ui.touchExplorationEnabled
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.getA11yDaySummary
import com.byagowi.persiancalendar.utils.monthName
import com.byagowi.persiancalendar.utils.viewEvent
import kotlinx.coroutines.launch

@Composable
fun SharedTransitionScope.MonthScreen(
    eventsRepository: EventsRepository,
    navigateUp: () -> Unit,
    initiallySelectedDay: Jdn,
    today: Jdn,
    deviceCalendarEventsCache: DeviceCalendarEventsCache,
    commandBringDay: (Jdn) -> Unit,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    val calendarSettings = LocalCalendars.current
    val mainCalendar = calendarSettings.mainCalendar
    val mainCalendarNumeral = calendarSettings.mainCalendarNumeral
    val weekPreferences = LocalWeekPreferences.current
    val isTalkBackEnabled = touchExplorationEnabled()
    val context = LocalContext.current
    val viewEvent = viewEvent(deviceCalendarEventsCache::refresh)
    val swipes by rememberSwipePreferences()
    val isLandscape = isLandscape()
    val scope = rememberCoroutineScope()
    MonthScreenContent(
        initiallySelectedDay = initiallySelectedDay,
        today = today,
        mainCalendar = mainCalendar,
        numeral = numeral,
        mainCalendarNumeral = mainCalendarNumeral,
        monthName = { it.monthName(calendarText) },
        weekStart = weekPreferences.start,
        weekEnds = weekPreferences.weekends,
        weekTitle = { it.title(calendarText) },
        shortTitle = { it.shortTitle(calendarText) },
        isShowWeekOfYearEnabled = weekPreferences.showWeekNumbers,
        monthColors = appMonthColors(),
        todayCircleWidth = todayCircleWidth,
        isLandscape = isLandscape,
        navigationIcon = { NavigationNavigateUpIcon(navigateUp) },
        select = {
            commandBringDay(it)
            navigateUp()
        },
        dayDescription = { jdn ->
            if (!isTalkBackEnabled)
                null
            else
                context.getA11yDaySummary(
                    jdn = jdn,
                    isToday = jdn == today,
                    deviceCalendarEvents = DeviceCalendarEventsStore.empty(),
                    withZodiac = jdn == today,
                    withOtherCalendars = false,
                    withTitle = true,
                    withWeekOfYear = false,
                )
        },
        weekEvents = { start ->
            val deviceEvents = deviceCalendarEventsCache.getDeviceEventsOfDays(start, days = 7).data
            List(7) { eventsRepository.getEvents(start + it, deviceEvents) }
        },
        eventTitle = { it.title },
        eventColor = { eventColor(it) },
        holiday = { it.isHoliday },
        onEventClick = { _, event, snackbar ->
            if (event is CalendarEvent.DeviceCalendarEvent)
                viewEvent(event)
            else
                scope.launch { snackbar.showSnackbar(event.title) }
        },
        modifier =
            modifier.detectSwipe {
                { isUp ->
                    if (!isLandscape && isUp && swipes.down == SwipeDownAction.MonthView) navigateUp()
                }
            },
        bottomSurface = { ScreenSurface(it) { Box(Modifier.fillMaxWidth()) } },
    )
}
