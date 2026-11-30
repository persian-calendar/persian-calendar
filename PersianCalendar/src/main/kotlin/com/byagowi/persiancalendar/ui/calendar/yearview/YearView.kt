package com.byagowi.persiancalendar.ui.calendar.yearview

import androidx.compose.animation.core.animate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.style.TextAlign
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
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.select_month
import com.byagowi.persiancalendar.shared.generated.resources.select_year
import com.byagowi.persiancalendar.ui.calendar.DeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.calendar.calendarpager.DayPainter
import com.byagowi.persiancalendar.ui.calendar.calendarpager.renderMonthWidget
import com.byagowi.persiancalendar.ui.calendar.detectHorizontalSwipe
import com.byagowi.persiancalendar.ui.calendar.detectZoom
import com.byagowi.persiancalendar.ui.theme.appMonthColors
import com.byagowi.persiancalendar.ui.theme.resolveFontFile
import com.byagowi.persiancalendar.ui.utils.LargeShapeCornerSize
import com.byagowi.persiancalendar.ui.utils.enabledCalendarsWithDefault
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.monthName
import com.byagowi.persiancalendar.utils.otherCalendarFormat
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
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
    val todayDate = today on calendar

    val isLandscape = isLandscape()

    val horizontalDivisions = if (isLandscape) 4 else 3

    val width = floor(maxWidth.value / horizontalDivisions * scale.floatValue).coerceAtLeast(1f).dp
    val height = ((maxHeight - bottomPadding) / if (isLandscape) 3 else 4) * scale.floatValue
    val shape =
        MaterialTheme.shapes.large.copy(CornerSize(LargeShapeCornerSize.dp * scale.floatValue))

    val titleHeight = with(LocalDensity.current) {
        (height / 10).coerceAtLeast(20.dp).toSp() / 1.6f
    }
    val titleLineHeight = titleHeight * 1.6f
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

    val coroutineScope = rememberCoroutineScope()
    val emptyDeviceEvents = remember { DeviceCalendarEventsStore.empty() }

    val detectZoom = Modifier.detectZoom {
        scale.floatValue = (scale.floatValue * it).coerceIn(
            yearSelectionModeScale,
            horizontalDivisions.toFloat(),
        )
    }
    val selectedDayMonth = calendar.getMonthStartFromMonthsDistance(
        baseJdn = selectedDay,
        monthsDistance = 0,
    )

    LazyColumn(
        state = lazyListState,
        modifier = modifier
            .then(detectZoom)
            .detectHorizontalSwipe(calendar) {
                { isLeft ->
                    val calendars = enabledCalendarsWithDefault
                    val index = calendars.indexOf(calendar) + if (isLeft xor isRtl) 1 else -1
                    onYearViewCalendarChange(calendars[index.mod(calendars.size)])
                }
            },
    ) {
        items(halfPages * 2) {
            val yearOffset = it - halfPages

            Column(Modifier.fillMaxWidth()) {
                if (scale.floatValue != yearSelectionModeScale) {
                    val yearStartJdn = Jdn(
                        calendar.createDate(
                            (today on calendar).year + yearOffset, 1, 1,
                        ),
                    )
                    val yearDeviceEventDays = deviceCalendarEventsCache.getDaysWithDeviceEvents(
                        yearStartJdn,
                        days = 366,
                    ).data
                    FlowRow(
                        horizontalArrangement = Arrangement.SpaceAround,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        repeat(if (isLandscape) 3 else 4) { row ->
                            repeat(if (isLandscape) 4 else 3) { column ->
                                val month = 1 + column + row * if (isLandscape) 4 else 3
                                val offset = yearOffset * 12 + month - todayDate.month
                                val monthDate = calendar.getMonthStartFromMonthsDistance(
                                    baseJdn = today,
                                    monthsDistance = offset,
                                )
                                val title = language.my.format(
                                    monthDate.monthName,
                                    numeral.format(yearOffset + todayDate.year),
                                )
                                Column(
                                    Modifier
                                        .size(width, height)
                                        .padding(padding)
                                        .clip(shape)
                                        .then(detectZoom)
                                        .clickable(onClickLabel = stringResource(Res.string.select_month)) {
                                            closeYearView()
                                            selectMonth(calendar, offset)
                                        }
                                        .background(LocalContentColor.current.copy(alpha = .1f))
                                        .then(
                                            if (offset != selectedMonthOffset) Modifier else Modifier.border(
                                                width = 2.dp,
                                                color = LocalContentColor.current.copy(alpha = .15f),
                                                shape = shape,
                                            ),
                                        ),
                                ) {
                                    Text(
                                        title,
                                        Modifier.fillMaxWidth(),
                                        fontSize = titleHeight,
                                        textAlign = TextAlign.Center,
                                        lineHeight = titleLineHeight,
                                    )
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
                        }
                    }
                }
                val space = bottomPadding * scale.floatValue.coerceIn(.4f, 1f)
                val alpha = (.15f * (1 - scale.floatValue)).coerceIn(0f, .15f)
                Spacer(Modifier.height(space))
                if (yearOffset != halfPages - 1) Box(Modifier.align(Alignment.CenterHorizontally)) {
                    val yearViewYear = yearOffset + todayDate.year + 1

                    @Suppress("SimplifiableCallChain") val tooltip =
                        enabledCalendars.let { if (it.size > 1) it - calendar else it }
                            .map { otherCalendar ->
                                otherCalendarFormat(
                                    yearViewYear,
                                    calendar,
                                    otherCalendar,
                                ) + " " + stringResource(otherCalendar.title)
                            }.joinToString("\n")
                    @OptIn(ExperimentalMaterial3Api::class) TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Above,
                        ),
                        tooltip = { PlainTooltip { Text(tooltip, textAlign = TextAlign.Center) } },
                        state = rememberTooltipState(),
                    ) {
                        Text(
                            numeral.format(yearViewYear),
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.medium)
                                .background(LocalContentColor.current.copy(alpha = alpha))
                                .padding((32 * alpha).dp)
                                .then(detectZoom)
                                .clickable(onClickLabel = stringResource(Res.string.select_year)) {
                                    coroutineScope.launch {
                                        if (scale.floatValue == yearSelectionModeScale) {
                                            scale.floatValue = 1f
                                        }
                                        lazyListState.animateScrollToItem(halfPages + yearOffset + 1)
                                    }
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun yearViewLazyListState(
    today: Jdn,
    selectedMonthOffset: Int,
    yearViewCalendar: Calendar?,
): LazyListState {
    return rememberLazyListState(
        remember {
            val calendar = yearViewCalendar ?: mainCalendar
            val yearOffsetInMonths = calendar.getMonthStartFromMonthsDistance(
                baseJdn = today,
                monthsDistance = selectedMonthOffset,
            ).year - (today on calendar).year
            halfPages + yearOffsetInMonths
        },
    )
}

sealed interface YearViewCommand {
    object NextMonth : YearViewCommand
    object PreviousMonth : YearViewCommand
    object TodayMonth : YearViewCommand
    object ToggleYearSelection : YearViewCommand

    suspend fun execute(
        yearViewLazyListState: LazyListState?,
        yearViewScale: MutableFloatState?,
    ) {
        val lazyListState = yearViewLazyListState ?: return
        val scale = yearViewScale ?: return
        when (this) {
            ToggleYearSelection -> scale.floatValue = if (scale.floatValue > .5f) 0.01f else 1f

            PreviousMonth -> {
                lazyListState.animateScrollToItem(
                    (lazyListState.firstVisibleItemIndex - 1).coerceAtLeast(0),
                )
            }

            NextMonth -> {
                lazyListState.animateScrollToItem(lazyListState.firstVisibleItemIndex + 1)
            }

            TodayMonth -> {
                animate(scale.floatValue, targetValue = 1f) { value, _ ->
                    scale.floatValue = value
                }
                if (abs(lazyListState.firstVisibleItemIndex - halfPages) > 2) {
                    lazyListState.scrollToItem(halfPages)
                } else lazyListState.animateScrollToItem(halfPages)
            }
        }
    }
}

@Composable
fun yearViewOffset(lazyListState: LazyListState?): Int {
    lazyListState ?: return 0
    return remember {
        derivedStateOf { lazyListState.firstVisibleItemIndex - halfPages }
    }.value
}

fun yearViewIsInYearSelection(
    yearViewScale: MutableFloatState?,
): Boolean = yearViewScale?.floatValue == yearSelectionModeScale

private const val yearSelectionModeScale = .2f
private const val halfPages = 200
