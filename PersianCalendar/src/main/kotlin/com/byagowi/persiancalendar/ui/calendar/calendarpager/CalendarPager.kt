package com.byagowi.persiancalendar.ui.calendar.calendarpager

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.calendar.DeviceCalendarEventsCache
import com.byagowi.persiancalendar.utils.AddEventData

@Composable
fun CalendarPager(
    eventsRepository: EventsRepository,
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
    val calendarSettings = LocalCalendars.current
    val mainCalendar = calendarSettings.mainCalendar
    val secondaryCalendar = calendarSettings.secondaryCalendar
    val daysTable =
        daysTable(
            eventsRepository = eventsRepository,
            suggestedPagerSize = suggestedPagerSize,
            addEvent = addEvent,
            today = today,
            setSelectedDay = changeSelectedDay,
            onWeekClick = navigateToWeek,
            arrowAction = calendarPagerState.monthArrows(),
            secondaryCalendar = yearViewCalendar.takeIf { it != mainCalendar } ?: secondaryCalendar,
        )

    CalendarMonthPager(calendarPagerState, mainCalendar, today, modifier) { monthStartDate, monthStartJdn ->
        val monthDeviceEvents =
            deviceCalendarEventsCache
                .getDeviceEventsOfDays(
                    monthStartJdn, days = 32, limit = 750,
                ).data
        daysTable(monthStartDate, monthStartJdn, monthDeviceEvents, null, isHighlighted, selectedDay)
    }
}
