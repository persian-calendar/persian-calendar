package com.byagowi.persiancalendar.ui.calendar.yearview

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.select_month
import com.byagowi.persiancalendar.shared.generated.resources.select_year
import com.byagowi.persiancalendar.ui.calendar.detectHorizontalSwipe
import com.byagowi.persiancalendar.ui.calendar.detectZoom
import com.byagowi.persiancalendar.ui.common.AppTooltip
import io.github.persiancalendar.calendar.AbstractDate
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.floor

@Composable
fun <T> YearScreenContent(
    calendar: Calendar,
    calendars: List<Calendar>,
    enabledCalendars: List<Calendar>,
    onYearViewCalendarChange: (Calendar) -> Unit,
    today: Jdn,
    selectedMonthOffset: Int,
    lazyListState: LazyListState,
    scale: MutableFloatState,
    maxWidth: Dp,
    maxHeight: Dp,
    bottomPadding: Dp,
    isLandscape: Boolean,
    numeral: Numeral,
    monthTitle: (AbstractDate) -> String,
    selectMonth: (Int) -> Unit,
    yearEvents: @Composable (Jdn) -> T,
    modifier: Modifier = Modifier,
    monthContent: @Composable (AbstractDate, T) -> Unit,
) {
    val todayDate = today on calendar
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val horizontalDivisions = if (isLandscape) 4 else 3

    val width = floor(maxWidth.value / horizontalDivisions * scale.floatValue).coerceAtLeast(1f).dp
    val height = ((maxHeight - bottomPadding) / if (isLandscape) 3 else 4) * scale.floatValue
    val shape =
        MaterialTheme.shapes.large.copy(CornerSize(16.dp * scale.floatValue))

    val titleHeight =
        with(LocalDensity.current) {
            (height / 10).coerceAtLeast(20.dp).toSp() / 1.6f
        }
    val titleLineHeight = titleHeight * 1.6f
    val padding = 4.dp

    val coroutineScope = rememberCoroutineScope()
    val detectZoom =
        Modifier.detectZoom {
            scale.floatValue =
                (scale.floatValue * it).coerceIn(
                    yearSelectionModeScale,
                    horizontalDivisions.toFloat(),
                )
        }
    LazyColumn(
        state = lazyListState,
        modifier =
            modifier
                .then(detectZoom)
                .detectHorizontalSwipe(calendar) {
                    { isLeft ->
                        val index = calendars.indexOf(calendar) + if (isLeft xor isRtl) 1 else -1
                        onYearViewCalendarChange(calendars[index.mod(calendars.size)])
                    }
                },
    ) {
        items(halfPages * 2) {
            val yearOffset = it - halfPages

            Column(Modifier.fillMaxWidth()) {
                if (scale.floatValue != yearSelectionModeScale) {
                    val yearStartJdn =
                        Jdn(
                            calendar.createDate(
                                (today on calendar).year + yearOffset, 1, 1,
                            ),
                        )
                    val events = yearEvents(yearStartJdn)
                    FlowRow(
                        horizontalArrangement = Arrangement.SpaceAround,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        repeat(12) { index ->
                            val offset = yearOffset * 12 + index + 1 - todayDate.month
                            val monthDate = calendar.getMonthStartFromMonthsDistance(today, offset)
                            Column(
                                Modifier
                                    .size(width, height)
                                    .padding(padding)
                                    .clip(shape)
                                    .then(detectZoom)
                                    .clickable(onClickLabel = stringResource(Res.string.select_month)) {
                                        selectMonth(offset)
                                    }.background(LocalContentColor.current.copy(alpha = .1f))
                                    .then(
                                        if (offset != selectedMonthOffset)
                                            Modifier
                                        else
                                            Modifier.border(
                                                width = 2.dp,
                                                color = LocalContentColor.current.copy(alpha = .15f),
                                                shape = shape,
                                            ),
                                    ),
                            ) {
                                Text(
                                    monthTitle(monthDate),
                                    Modifier.fillMaxWidth(),
                                    fontSize = titleHeight,
                                    textAlign = TextAlign.Center,
                                    lineHeight = titleLineHeight,
                                )
                                monthContent(monthDate, events)
                            }
                        }
                    }
                }
                val space = bottomPadding * scale.floatValue.coerceIn(.4f, 1f)
                val alpha = (.15f * (1 - scale.floatValue)).coerceIn(0f, .15f)
                Spacer(Modifier.height(space))
                if (yearOffset != halfPages - 1)
                    Box(Modifier.align(Alignment.CenterHorizontally)) {
                        val yearViewYear = yearOffset + todayDate.year + 1

                        @Suppress("SimplifiableCallChain") val tooltip =
                            enabledCalendars
                                .let { if (it.size > 1) it - calendar else it }
                                .map { otherCalendar ->
                                    otherCalendarFormat(
                                        yearViewYear,
                                        calendar,
                                        otherCalendar, numeral,
                                    ) + " " + stringResource(otherCalendar.title)
                                }.joinToString("\n")
                        AppTooltip(tooltip) {
                            Text(
                                numeral.format(yearViewYear),
                                style = MaterialTheme.typography.headlineMedium,
                                textAlign = TextAlign.Center,
                                modifier =
                                    Modifier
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

fun otherCalendarFormat(year: Int, calendar: Calendar, other: Calendar, numeral: Numeral): String {
    val start = Jdn(calendar, year, 1, 1)
    val end = Jdn(calendar, year + 1, 1, 1) - 1
    return numeral.format((start on other).year) + "–" + numeral.format((end on other).year)
}

@Composable
fun yearViewLazyListState(
    today: Jdn,
    selectedMonthOffset: Int,
    calendar: Calendar,
): LazyListState {
    return rememberLazyListState(
        remember {
            val yearOffsetInMonths =
                calendar
                    .getMonthStartFromMonthsDistance(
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
            ToggleYearSelection -> {
                scale.floatValue = if (scale.floatValue > .5f) yearSelectionModeScale else 1f
            }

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
                } else {
                    lazyListState.animateScrollToItem(halfPages)
                }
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
