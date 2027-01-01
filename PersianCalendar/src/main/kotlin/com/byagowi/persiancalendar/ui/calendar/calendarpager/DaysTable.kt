package com.byagowi.persiancalendar.ui.calendar.calendarpager

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.shortTitle
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.ui.LocalAppearance
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.LocalWeekPreferences
import com.byagowi.persiancalendar.ui.theme.appMonthColors
import com.byagowi.persiancalendar.ui.theme.resolveFontFile
import com.byagowi.persiancalendar.ui.touchExplorationEnabled
import com.byagowi.persiancalendar.utils.AddEventData
import com.byagowi.persiancalendar.utils.getA11yDaySummary
import io.github.persiancalendar.calendar.AbstractDate

@Composable
fun daysTable(
    eventsRepository: EventsRepository,
    suggestedPagerSize: DpSize,
    addEvent: (AddEventData) -> Unit,
    today: Jdn,
    setSelectedDay: (Jdn) -> Unit,
    arrowAction: PageArrowAction,
    secondaryCalendar: Calendar?,
    modifier: Modifier = Modifier,
    onWeekClick: ((Jdn) -> Unit)? = null,
    isWeekMode: Boolean = false,
): @Composable (
    monthStartDate: AbstractDate, monthStartJdn: Jdn,
    deviceEvents: DeviceCalendarEventsStore, onlyWeek: Int?,
    isHighlighted: Boolean, selectedDay: Jdn,
) -> Unit {
    val calendarText = LocalCalendarText.current
    val [language, numeral] = calendarText
    val showMoonInScorpio = LocalContext.current.appSettings.astronomy.showMoonInScorpio
    val shiftWorkSettings = LocalContext.current.appSettings.shiftWork
    val calendarSettings = LocalCalendars.current
    val mainCalendar = calendarSettings.mainCalendar
    val mainCalendarNumeral = calendarSettings.mainCalendarNumeral
    val weekPreferences = LocalWeekPreferences.current
    val isBoldFont = LocalAppearance.current.isBoldFont
    val isTalkBackEnabled = touchExplorationEnabled()
    val density = LocalDensity.current
    val [width, suggestedHeight] = suggestedPagerSize
    val cellWidth = (width - (pagerArrowSizeAndPadding * 2).dp) / 7
    val cellWidthPx = with(density) { cellWidth.toPx() }
    val cellHeight = suggestedHeight / if (isWeekMode) 2 else 7
    val cellHeightPx = with(density) { cellHeight.toPx() }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fontFile = resolveFontFile()
    val monthColors = appMonthColors()

    val resources = LocalResources.current
    val context = LocalContext.current
    val baseDayPainter =
        remember(
            cellWidthPx, suggestedHeight, monthColors, resources, fontFile, isBoldFont,
            secondaryCalendar, isRtl, calendarText, mainCalendarNumeral, showMoonInScorpio,
        ) {
            DayPainter(
                context = context,
                calendarText = calendarText,
                mainCalendarNumeral = mainCalendarNumeral,
                showMoonInScorpio = showMoonInScorpio,
                resources = resources,
                width = cellWidthPx,
                height = cellHeightPx,
                isRtl = isRtl,
                colors = monthColors,
                fontFile = fontFile,
                isBoldFont = isBoldFont,
                secondaryCalendar = secondaryCalendar,
            )
        }
    return calendarDaysTable(
        mainCalendar = mainCalendar,
        mainCalendarNumeral = mainCalendarNumeral,
        numeral = numeral,
        weekStart = weekPreferences.start,
        weekEnds = weekPreferences.weekends,
        weekDayTitle = { it.title(calendarText) },
        shortTitle = { it.shortTitle(calendarText) },
        monthColors = monthColors,
        todayCircleWidth = todayCircleWidth,
        useLargeDigits = fontFile == null,
        isArabicScript = language.isArabicScript,
        isShowWeekOfYearEnabled = weekPreferences.showWeekNumbers,
        eventsKey = eventsRepository,
        suggestedPagerSize = suggestedPagerSize,
        addEvent = { addEvent(AddEventData.fromJdn(it, mainCalendar, calendarText)) },
        today = today,
        setSelectedDay = setSelectedDay,
        arrowAction = arrowAction,
        modifier = modifier,
        onWeekClick = onWeekClick,
        isWeekMode = isWeekMode,
        dayDecoration = { day, deviceEvents ->
            val events =
                remember(day, eventsRepository, deviceEvents) {
                    eventsRepository.getEvents(day, deviceEvents)
                }
            val isHoliday = events.any { it.isHoliday } || day.weekDay in weekPreferences.weekends
            val dayPainter =
                remember(
                    baseDayPainter,
                    day,
                    events,
                    isHoliday,
                    secondaryCalendar,
                    shiftWorkSettings,
                ) {
                    baseDayPainter.copy().setDayOfMonthItem(
                        isToday = false,
                        isSelected = false,
                        hasEvent = events.any { it !is CalendarEvent.DeviceCalendarEvent },
                        hasAppointment = events.any { it is CalendarEvent.DeviceCalendarEvent },
                        isHoliday = isHoliday,
                        jdn = day,
                        dayOfMonth = "",
                        header = shiftWorkSettings.workTitle(day, true),
                        secondaryCalendar = secondaryCalendar,
                    )
                }
            DayDecoration(isHoliday,
                Modifier.drawBehind {
                    drawIntoCanvas { dayPainter.drawDay(it.nativeCanvas) }
                }
            )
        },
        announceSelection =
            if (!isTalkBackEnabled) {
                null
            } else {
                { selectedDay ->
                    Toast
                        .makeText(
                            context,
                            context.getA11yDaySummary(
                                jdn = selectedDay,
                                isToday = false,
                                deviceCalendarEvents = DeviceCalendarEventsStore.empty(),
                                withZodiac = true,
                                withOtherCalendars = true,
                                withTitle = true,
                            ),
                            Toast.LENGTH_SHORT,
                        )?.show()
                }
            },
        dayDescription =
            if (!isTalkBackEnabled) {
                null
            } else {
                { day, isToday ->
                    context.getA11yDaySummary(
                        jdn = day,
                        isToday = isToday,
                        deviceCalendarEvents = DeviceCalendarEventsStore.empty(),
                        withZodiac = isToday,
                        withOtherCalendars = false,
                        withTitle = true,
                        withWeekOfYear = false,
                    )
                }
            },
    )
}

val todayCircleWidth: Dp
    @Composable @ReadOnlyComposable get() = (if (LocalAppearance.current.isBoldFont) 3 else 2).dp
