package com.byagowi.persiancalendar.ui.calendar.calendarpager

import android.widget.Toast
import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.byagowi.persiancalendar.BuildConfig
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.shortTitle
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.global.eventsRepository
import com.byagowi.persiancalendar.global.isBoldFont
import com.byagowi.persiancalendar.global.isShowWeekOfYearEnabled
import com.byagowi.persiancalendar.global.isTalkBackEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.mainCalendarNumeral
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.shiftWorkSettings
import com.byagowi.persiancalendar.global.shiftWorkTitles
import com.byagowi.persiancalendar.global.showMoonInScorpio
import com.byagowi.persiancalendar.global.weekEnds
import com.byagowi.persiancalendar.global.weekStart
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.add_event
import com.byagowi.persiancalendar.shared.generated.resources.month
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.nth_week_of_year
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.select_day
import com.byagowi.persiancalendar.shared.generated.resources.select_month
import com.byagowi.persiancalendar.shared.generated.resources.week_days_name_column
import com.byagowi.persiancalendar.shared.generated.resources.week_view
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.ui.icons.MaterialIconDimension
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowLeftIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowRightIcon
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appMonthColors
import com.byagowi.persiancalendar.ui.theme.resolveFontFile
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.utils.AddEventData
import com.byagowi.persiancalendar.utils.getA11yDaySummary
import io.github.persiancalendar.calendar.AbstractDate
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ceil
import kotlin.math.min

// For performance reasons it has two phases, an initiation phase that should be called outside
// the pager which creates a callback that should be invoked inside the pager.
@Composable
fun daysTable(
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
    val density = LocalDensity.current
    val [width, suggestedHeight] = suggestedPagerSize
    val cellWidth = (width - (pagerArrowSizeAndPadding * 2).dp) / 7
    val cellWidthPx = with(density) { cellWidth.toPx() }
    val cellHeight = suggestedHeight / if (isWeekMode) 2 else 7
    val cellHeightPx = with(density) { cellHeight.toPx() }
    val cellRadius = min(cellWidthPx, cellHeightPx) / 2 - with(density) { .5f.dp.toPx() }
    val cellRippleBase = ripple(radius = min(cellHeight, cellWidth) / 2, bounded = false)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pagerArrowSizeAndPaddingPx = with(density) { pagerArrowSizeAndPadding.dp.toPx() }
    val fontFile = resolveFontFile()
    val monthColors = appMonthColors()

    val resources = LocalResources.current
    val diameter = min(cellWidth, cellHeight)
    val context = LocalContext.current
    val baseDayPainter = remember(
        cellWidthPx, suggestedHeight, monthColors, resources, fontFile, isBoldFont,
        secondaryCalendar, isRtl, language, mainCalendarNumeral, numeral, showMoonInScorpio,
    ) {
        DayPainter(
            context = context,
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
    val daysTextSize = diameter * when {
        mainCalendarNumeral.isTamil -> 16
        mainCalendarNumeral.isArabicIndicVariants && fontFile == null -> 25
        else -> 18
    } / 40
    val daysStyle = LocalTextStyle.current.copy(
        fontSize = with(density) { daysTextSize.toSp() },
    )
    val contentColor = LocalContentColor.current
    val cellsSizeModifier = Modifier.size(cellWidth, cellHeight)
    val todayIndicatorStroke = with(density) {
        Stroke(width = todayCircleWidth.toPx())
    }
    val indicatorFillColor by animateColor(monthColors.indicatorFill)
    val todayOutlineColor by animateColor(monthColors.todayOutline)
    val holidaysColor by animateColor(monthColors.holidays)
    val holidaysFillColor by animateColor(monthColors.holidaysFill)

    fun positionToOffset(row: Int, column: Int): Offset {
        return Offset(
            x = (.5f + if (isRtl) 6 - column else column) * cellWidthPx + pagerArrowSizeAndPaddingPx,
            // +1 for weekday names initials row, .5f for center of the circle
            y = cellHeightPx * (1.5f + row),
        )
    }

    return { monthStartDate, monthStartJdn, deviceEvents, onlyWeek, isHighlighted, selectedDay ->
        val previousMonthLength =
            if (onlyWeek == null) null else ((monthStartJdn - 1) on mainCalendar).dayOfMonth

        val startingWeekDay = monthStartJdn.weekDay - weekStart
        val monthLength = mainCalendar.getMonthLength(monthStartDate.year, monthStartDate.month)
        val startOfYearJdn = Jdn(mainCalendar, monthStartDate.year, 1, 1)
        val monthStartWeekOfYear = monthStartJdn.getWeekOfYear(startOfYearJdn, weekStart)
        val daysRowsCount = ceil((monthLength + startingWeekDay) / 7f).toInt()

        Box(
            modifier
                .height(
                    if (onlyWeek != null) suggestedHeight + 8.dp
                    else (cellHeight * (daysRowsCount + 1) + 12.dp),
                )
                .semantics { this.isTraversalGroup = true },
        ) {
            val highlightedDayOfMonth = selectedDay - monthStartJdn
            val indicatorCenter = if (isHighlighted && highlightedDayOfMonth in 0..<monthLength) {
                val cellIndex = highlightedDayOfMonth + startingWeekDay
                positionToOffset(
                    row = if (onlyWeek != null) 0 else cellIndex / 7,
                    column = cellIndex % 7,
                )
            } else null

            val animatedCenter = remember(key1 = width, key2 = suggestedHeight) {
                Animatable(indicatorCenter ?: Offset.Zero, Offset.VectorConverter)
            }
            val animatedRadius = remember { Animatable(if (indicatorCenter == null) 0f else 1f) }
            val needsOffscreenLayer by remember(animatedRadius) {
                derivedStateOf { animatedRadius.value != 0f }
            }
            val cellRipple = cellRippleBase.takeIf {
                !animatedCenter.isRunning && !animatedRadius.isRunning
            }

            fun normalizedDistanceWithIndicator(center: Offset): Float {
                val value = (center - animatedCenter.value).getDistance() / cellRadius / 2
                return value.coerceIn(1 - animatedRadius.value.coerceIn(0f, 1f), 1f)
            }

            // Handles circle radius change animation, initial selection reveal and hide
            LaunchedEffect(key1 = indicatorCenter != null) {
                if (indicatorCenter != null) {
                    // It's only the initial so the use here is valid.
                    // Maybe we could create a new animatable object though.
                    animatedCenter.snapTo(indicatorCenter)
                }
                val target = if (indicatorCenter != null) 1f else 0f
                if (animatedRadius.value != target || animatedRadius.isRunning) animatedRadius.animateTo(
                    targetValue = target,
                    animationSpec = spring(Spring.DampingRatioMediumBouncy, 150f),
                )
            }

            // Handles circle moves animation, change of the selected day
            val animatedCenterSpec = MaterialTheme.motionScheme.slowSpatialSpec<Offset>()
            LaunchedEffect(key1 = indicatorCenter) {
                if (indicatorCenter != null) animatedCenter.animateTo(
                    targetValue = indicatorCenter,
                    animationSpec = animatedCenterSpec,
                )
            }

            // a11y
            if (isTalkBackEnabled) LaunchedEffect(key1 = indicatorCenter) {
                if (indicatorCenter != null) Toast.makeText(
                    context,
                    getA11yDaySummary(
                        resources = resources,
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

            val arrowOffsetY =
                (cellHeight + (if (language.isArabicScript) 4 else 0).dp - MaterialIconDimension.dp) / 2
            PagerArrow(arrowOffsetY, arrowAction, width, true, onlyWeek)

            repeat(7) { column ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = cellsSizeModifier.offset(
                        x = pagerArrowSizeAndPadding.dp + cellWidth * column,
                    ),
                ) {
                    val weekDay = weekStart + column
                    val description = stringResource(
                        Res.string.week_days_name_column,
                        weekDay.title,
                    )
                    Text(
                        text = weekDay.shortTitle,
                        fontSize = with(density) { (diameter * .5f).toSp() },
                        modifier = Modifier
                            .alpha(AppBlendAlpha)
                            .semantics { this.contentDescription = description },
                    )
                }
            }

            val holidaysPositions = remember(
                eventsRepository,
                deviceEvents,
                monthStartJdn,
                weekEnds.toSet(),
                weekStart,
            ) {
                DayTablePositions()
            }
            val todayIndex = today - monthStartJdn + startingWeekDay
            val todayCenter = when {
                todayIndex !in 0..<daysRowsCount * 7 -> null
                onlyWeek == null -> if (todayIndex in startingWeekDay..<startingWeekDay + monthLength) {
                    positionToOffset(todayIndex / 7, todayIndex % 7)
                } else null
                onlyWeek == monthStartWeekOfYear + todayIndex / 7 -> positionToOffset(0, todayIndex % 7)
                else -> null
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (!needsOffscreenLayer) Modifier else {
                            Modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        },
                    )
                    .drawWithCache {
                        onDrawWithContent {
                            var holidayFraction = 1f
                            holidaysPositions.forEach { row, column ->
                                val center = positionToOffset(row, column)
                                val normalizedDistance = normalizedDistanceWithIndicator(center)
                                drawCircle(
                                    alpha = normalizedDistance,
                                    center = center,
                                    color = holidaysFillColor,
                                    radius = cellRadius,
                                )
                                holidayFraction = min(holidayFraction, normalizedDistance)
                            }
                            var todayAddition = 0f
                            todayCenter?.let { center ->
                                drawCircle(
                                    center = center,
                                    color = todayOutlineColor,
                                    radius = cellRadius,
                                    style = todayIndicatorStroke,
                                )
                                todayAddition =
                                    (1 - normalizedDistanceWithIndicator(center)) * 1.5f * todayIndicatorStroke.width
                            }
                            drawContent()
                            val radiusFraction = animatedRadius.value
                            if (radiusFraction > 0f) drawCircle(
                                blendMode = BlendMode.SrcOut,
                                center = animatedCenter.value,
                                color = lerp(
                                    start = holidaysColor,
                                    stop = indicatorFillColor,
                                    fraction = holidayFraction,
                                ),
                                radius = cellRadius * radiusFraction + todayAddition,
                            )
                        }
                    },
            ) {
                repeat(daysRowsCount * 7) { dayOffset ->
                    if (onlyWeek != null && monthStartWeekOfYear + dayOffset / 7 != onlyWeek) return@repeat
                    val row = if (onlyWeek == null) dayOffset / 7 else 0
                    val day = monthStartJdn + dayOffset - startingWeekDay
                    val isToday = day == today
                    val isBeforeMonth = dayOffset < startingWeekDay
                    val isAfterMonth = dayOffset + 1 > startingWeekDay + monthLength
                    val column = dayOffset % 7
                    val weekNumberAlphaSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                    Box(
                        Modifier
                            .offset(y = cellHeight * (row + 1))
                            .semantics { this.isTraversalGroup = true },
                    ) {
                        if (column == 0) AnimatedVisibility(
                            visible = isShowWeekOfYearEnabled,
                            modifier = Modifier
                                .offset(x = (16 - 4).dp)
                                .size((24 + 8).dp, cellHeight),
                        ) {
                            val weekNumber = onlyWeek ?: (monthStartWeekOfYear + row)
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (onWeekClick != null) Modifier.clickable(
                                            onClickLabel = stringResource(Res.string.week_view),
                                            indication = cellRipple,
                                            interactionSource = null,
                                        ) {
                                            onWeekClick(
                                                when {
                                                    selectedDay - day in 0..<7 -> selectedDay
                                                    onlyWeek != null -> day
                                                    row == 0 -> monthStartJdn
                                                    // Select first non weekend day of the week
                                                    else -> day + ((0..6).firstOrNull {
                                                        (day + it).weekDay !in weekEnds
                                                    } ?: 0)
                                                },
                                            )
                                        } else Modifier,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                val formattedWeekNumber = numeral.format(weekNumber)
                                val description =
                                    stringResource(Res.string.nth_week_of_year, formattedWeekNumber)
                                Text(
                                    formattedWeekNumber,
                                    fontSize = with(density) { (daysTextSize * .625f).toSp() },
                                    modifier = Modifier
                                        .alpha(AppBlendAlpha)
                                        .semantics { this.contentDescription = description },
                                )
                            }
                        }
                        if (previousMonthLength != null || (!isBeforeMonth && !isAfterMonth)) {
                            val cellModifier = cellsSizeModifier
                                .offset(x = pagerArrowSizeAndPadding.dp + cellWidth * column)
                                .combinedClickable(
                                    indication = cellRipple,
                                    interactionSource = null,
                                    onClick = { setSelectedDay(day) },
                                    onClickLabel = stringResource(Res.string.select_day),
                                    onLongClickLabel = stringResource(Res.string.add_event),
                                    onLongClick = {
                                        setSelectedDay(day)
                                        addEvent(AddEventData.fromJdn(day))
                                    },
                                )
                                .alpha(
                                    alpha = (if (isBeforeMonth || isAfterMonth) outOfMonthAlpha else 1f).let {
                                        if (onlyWeek != null) animateFloatAsState(
                                            targetValue = it,
                                            animationSpec = weekNumberAlphaSpec,
                                        ).value else it
                                    },
                                )
                            val events = remember(day, eventsRepository, deviceEvents) {
                                eventsRepository.getEvents(day, deviceEvents)
                            }
                            val isHoliday = events.any { it.isHoliday } || day.weekDay in weekEnds
                            if (isHoliday) holidaysPositions.add(row = row, column = column)
                            val dayPainter = remember(
                                baseDayPainter,
                                day,
                                events,
                                isHoliday,
                                secondaryCalendar,
                                shiftWorkSettings,
                                // titles is used inside the settings object
                                shiftWorkTitles,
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
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = cellModifier.drawBehind {
                                    drawIntoCanvas { dayPainter.drawDay(it.nativeCanvas) }
                                },
                            ) {
                                Text(
                                    text = mainCalendarNumeral.format(
                                        if (previousMonthLength != null && isBeforeMonth) {
                                            previousMonthLength - (startingWeekDay - dayOffset) + 1
                                        } else if (onlyWeek != null && isAfterMonth) {
                                            dayOffset + 1 - monthLength - startingWeekDay
                                        } else dayOffset + 1 - startingWeekDay,
                                    ),
                                    color = if (isHoliday) holidaysColor else contentColor,
                                    style = daysStyle,
                                    modifier = Modifier
                                        .padding(top = cellHeight / 15)
                                        .semantics {
                                            if (isTalkBackEnabled) {
                                                this.contentDescription = getA11yDaySummary(
                                                    resources = resources,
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
                        }
                    }
                }
            }

            PagerArrow(arrowOffsetY, arrowAction, width, false, onlyWeek)
        }
    }
}

val todayCircleWidth get() = (if (isBoldFont) 3 else 2).dp

// A bitset useful for a 7x7 table, seven days of seven weeks
@VisibleForTesting
internal class DayTablePositions {
    private var bits: Long = 0L
    fun add(row: Int, column: Int) {
        val index = row * 7 + column
        if (BuildConfig.DEVELOPMENT) assert(row < 7 && column < 7 && index in 0..63)
        bits = bits or (1L shl index)
    }

    inline fun forEach(crossinline action: (row: Int, column: Int) -> Unit) {
        var remaining = bits
        while (remaining != 0L) {
            val index = java.lang.Long.numberOfTrailingZeros(remaining)
            action(index / 7, index % 7)
            remaining = remaining and (remaining - 1)
        }
    }
}

typealias PageArrowAction = (isPrevious: Boolean, isLongClick: Boolean) -> Unit

private const val pagerArrowSize = MaterialIconDimension + 8 * 2
const val pagerArrowSizeAndPadding = pagerArrowSize + 4
const val outOfMonthAlpha = .5f

@Composable
private fun PagerArrow(
    arrowOffsetY: Dp,
    arrowAction: PageArrowAction,
    screenWidth: Dp,
    isPrevious: Boolean,
    week: Int?,
) {
    val stringRes = if (isPrevious) Res.string.previous_x else Res.string.next_x
    Icon(
        if (isPrevious) keyboardArrowLeftIcon else keyboardArrowRightIcon,
        contentDescription = if (week == null) {
            stringResource(stringRes, stringResource(Res.string.month))
        } else stringResource(Res.string.nth_week_of_year, week + if (isPrevious) -1 else 1),
        modifier = Modifier
            .offset(
                x = if (isPrevious) 16.dp else (screenWidth - pagerArrowSize.dp),
                y = arrowOffsetY,
            )
            .then(
                if (week == null) Modifier.combinedClickable(
                    indication = ripple(bounded = false),
                    interactionSource = null,
                    onClick = { arrowAction(isPrevious, false) },
                    onClickLabel = stringResource(Res.string.select_month),
                    onLongClick = { arrowAction(isPrevious, true) },
                    onLongClickLabel = stringResource(stringRes, stringResource(Res.string.year)),
                ) else Modifier.clickable(
                    indication = ripple(bounded = false),
                    interactionSource = null,
                ) { arrowAction(isPrevious, false) },
            )
            .alpha(.9f),
    )
}
