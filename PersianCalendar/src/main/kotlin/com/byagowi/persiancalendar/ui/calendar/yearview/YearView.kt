package com.byagowi.persiancalendar.ui.calendar.yearview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.core.util.lruCache
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.enabledCalendars
import com.byagowi.persiancalendar.global.isBoldFont
import com.byagowi.persiancalendar.global.isShowWeekOfYearEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.secondaryCalendar
import com.byagowi.persiancalendar.ui.calendar.DeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.calendar.calendarpager.DayPainter
import com.byagowi.persiancalendar.ui.calendar.calendarpager.renderMonthWidget
import com.byagowi.persiancalendar.ui.theme.appMonthColors
import com.byagowi.persiancalendar.ui.theme.resolveFontFile
import com.byagowi.persiancalendar.ui.utils.enabledCalendarsWithDefault
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.monthName
import kotlin.math.floor

@Composable
fun YearView(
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
    if (yearViewCalendar == null) onYearViewCalendarChange(mainCalendar)
    val calendar = yearViewCalendar ?: mainCalendar

    val isLandscape = isLandscape()

    val horizontalDivisions = if (isLandscape) 4 else 3

    val width = floor(maxWidth.value / horizontalDivisions * scale.floatValue).coerceAtLeast(1f).dp
    val padding = 4.dp
    val widthInPx = with(LocalDensity.current) { width.toPx() }
    val paddingInPx = with(LocalDensity.current) { padding.toPx() }

    val resources = LocalResources.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val monthColors = appMonthColors()
    val fontFile = resolveFontFile()
    val isBoldFont = isBoldFont
    val context = LocalContext.current
    val dayPainter = remember(monthColors, widthInPx, fontFile, isBoldFont, secondaryCalendar) {
        lruCache(
            4,
            create = { height: Float ->
                DayPainter(
                    context = context,
                    secondaryCalendar = secondaryCalendar,
                    resources = resources,
                    width = (widthInPx - paddingInPx * 2f) / if (isShowWeekOfYearEnabled) 8 else 7,
                    height = height / 7, /* rows count*/
                    isRtl = isRtl,
                    colors = monthColors,
                    fontFile = fontFile,
                    isYearView = true,
                    holidayCircleColor = monthColors.holidaysFill.toArgb(),
                    isBoldFont = isBoldFont,
                )
            },
        )
    }

    val emptyDeviceEvents = remember { DeviceCalendarEventsStore.empty() }
    val selectedDayMonth = calendar.getMonthStartFromMonthsDistance(
        baseJdn = selectedDay,
        monthsDistance = 0,
    )

    YearScreenContent(
        calendar, enabledCalendarsWithDefault, enabledCalendars, onYearViewCalendarChange,
        today, selectedMonthOffset, lazyListState, scale, maxWidth, maxHeight, bottomPadding,
        isLandscape, numeral,
        monthTitle = { language.my.format(it.monthName, numeral.format(it.year)) },
        selectMonth = {
            closeYearView()
            selectMonth(calendar, it)
        },
        yearEvents = { deviceCalendarEventsCache.getDaysWithDeviceEvents(it, days = 366).data },
        modifier = modifier,
    ) { monthDate, yearDeviceEventDays ->
        Canvas(
            Modifier
                .fillMaxSize()
                .then(
                    if (monthDate == selectedDayMonth) Modifier.graphicsLayer(
                        compositingStrategy = CompositingStrategy.Offscreen,
                    ) else Modifier,
                ),
        ) {
            drawIntoCanvas { canvas ->
                val painter = dayPainter[this.size.height]
                    ?: return@drawIntoCanvas
                renderMonthWidget(
                    dayPainter = painter,
                    width = size.width,
                    canvas = canvas.nativeCanvas,
                    today = today,
                    baseDate = monthDate,
                    deviceEvents = emptyDeviceEvents,
                    deviceEventDays = yearDeviceEventDays,
                    isRtl = isRtl,
                    isShowWeekOfYearEnabled = isShowWeekOfYearEnabled,
                    selectedDay = selectedDay,
                    calendar = calendar,
                )
            }
        }
    }
}
