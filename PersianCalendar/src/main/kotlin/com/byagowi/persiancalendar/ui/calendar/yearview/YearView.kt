package com.byagowi.persiancalendar.ui.calendar.yearview

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.byagowi.persiancalendar.OTHER_CALENDARS_KEY
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.shortTitle
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.LocalWeekPreferences
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import com.byagowi.persiancalendar.ui.calendar.DeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.theme.appMonthColors
import com.byagowi.persiancalendar.ui.theme.resolveFontFile
import com.byagowi.persiancalendar.ui.utils.enabledCalendarsWithDefault
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.getSecondaryCalendarNumeral
import com.byagowi.persiancalendar.utils.isMoonInScorpio
import com.byagowi.persiancalendar.utils.monthName

@Composable
fun YearView(
    eventsRepository: EventsRepository,
    selectedDay: Jdn,
    selectedMonthOffset: Int,
    closeYearView: () -> Unit,
    yearViewCalendar: Calendar?,
    onYearViewCalendarChange: (Calendar) -> Unit,
    lazyListState: LazyListState,
    scale: MutableFloatState,
    maxWidth: Dp,
    maxHeight: Dp,
    deviceCalendarEventsCache: DeviceCalendarEventsCache,
    bottomPadding: Dp,
    today: Jdn,
    modifier: Modifier = Modifier,
    selectMonth: (calendar: Calendar, monthsDistance: Int) -> Unit,
) {
    val calendarText = LocalCalendarText.current
    val showMoonInScorpio = LocalContext.current.appSettings.astronomy.showMoonInScorpio
    val shiftWorkSettings = LocalContext.current.appSettings.shiftWork
    val calendarSettings = LocalCalendars.current
    val mainCalendar = calendarSettings.mainCalendar
    val enabledCalendars = calendarSettings.enabledCalendars
    val mainCalendarNumeral = calendarSettings.mainCalendarNumeral
    val secondaryCalendar = calendarSettings.secondaryCalendar
    val weekPreferences = LocalWeekPreferences.current
    val contents = LocalContext.current.appSettings.widgets.contents
    if (yearViewCalendar == null) onYearViewCalendarChange(mainCalendar)
    val calendar = yearViewCalendar ?: mainCalendar

    val isLandscape = isLandscape()

    val useLargeDigits = resolveFontFile() == null
    val secondary = secondaryCalendar?.takeIf { OTHER_CALENDARS_KEY in contents }
    val emptyDeviceEvents = remember { DeviceCalendarEventsStore.empty() }

    YearScreenContent(
        calendar, enabledCalendarsWithDefault, enabledCalendars, onYearViewCalendarChange,
        today, selectedMonthOffset, lazyListState, scale, maxWidth, maxHeight, bottomPadding,
        isLandscape, numeral,
        monthTitle = { language.my.format(it.monthName(calendarText), numeral.format(it.year)) },
        selectMonth = {
            closeYearView()
            selectMonth(calendar, it)
        },
        yearEvents = { deviceCalendarEventsCache.getDaysWithDeviceEvents(it, days = 366).data },
        modifier = modifier,
    ) { monthDate, yearDeviceEventDays ->
        YearMonth(
            calendar, monthDate, today, selectedDay, weekPreferences.start, weekPreferences.weekends, weekPreferences.showWeekNumbers,
            mainCalendarNumeral, appMonthColors(), weekday = { it.shortTitle(calendarText) },
            useLargeDigits = useLargeDigits,
        ) { day ->
            val events = eventsRepository.getEvents(day, emptyDeviceEvents)
            YearDay(
                holiday = day in yearDeviceEventDays.holidays || events.any { it.isHoliday },
                event = events.isNotEmpty(),
                appointment = day in yearDeviceEventDays.days,
                header =
                    listOfNotNull(
                        secondary?.let { calendarText.getSecondaryCalendarNumeral(it).format((day on it).dayOfMonth) },
                        shiftWorkSettings.workTitle(day, true),
                        Zodiac.SCORPIO.symbol.takeIf { showMoonInScorpio && isMoonInScorpio(day) },
                    ).joinToString(" "),
            )
        }
    }
}
