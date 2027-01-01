package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.days_distance
import com.byagowi.persiancalendar.shared.generated.resources.end_of_year_diff
import com.byagowi.persiancalendar.shared.generated.resources.month
import com.byagowi.persiancalendar.shared.generated.resources.sacred_month
import com.byagowi.persiancalendar.shared.generated.resources.season
import com.byagowi.persiancalendar.shared.generated.resources.start_of_year_diff
import com.byagowi.persiancalendar.shared.generated.resources.week
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.utils.ItemWidth
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import com.byagowi.persiancalendar.utils.HistoricalPersianDate
import com.byagowi.persiancalendar.utils.formatAsSeleucidAndYazdegerdDate
import com.byagowi.persiancalendar.utils.isOldEra
import com.byagowi.persiancalendar.utils.persianDelimiter
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.calendar.IslamicDate
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun AutoSizedBodyText(
    text: String,
    topPadding: Dp = 4.dp,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    contentDescriptionOverride: String? = null,
) {
    Box(
        modifier =
            Modifier
                .padding(top = topPadding, start = 24.dp, end = 24.dp)
                .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        SelectionContainer {
            Text(
                text = text,
                style = textStyle,
                modifier =
                    Modifier
                        .animateContentSize(appContentSizeAnimationSpec)
                        .semantics {
                            if (contentDescriptionOverride != null) {
                                this.contentDescription = contentDescriptionOverride
                            }
                        },
                maxLines = 1,
                softWrap = false,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = MaterialTheme.typography.labelSmall.fontSize,
                        maxFontSize = textStyle.fontSize,
                    ),
            )
        }
    }
}

@Composable
fun CalendarWeekday(
    weekday: String,
    showMoon: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        AnimatedVisibility(showMoon) { content() }
        AnimatedContent(weekday, transitionSpec = appCrossfadeSpec) {
            SelectionContainer { Text(it, color = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
fun CalendarsFlow(
    calendarsToShow: List<Calendar>,
    jdn: Jdn,
    highlightSacredMonths: Boolean,
    numeral: Numeral,
    monthName: (AbstractDate) -> String,
    linearDate: (AbstractDate) -> String,
    formatDate: (AbstractDate) -> String,
    copyDate: (String) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        calendarsToShow.forEach { calendar ->
            val date = jdn on calendar
            Column(
                modifier = Modifier.defaultMinSize(minWidth = ItemWidth.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                        Modifier
                            .clickable(
                                interactionSource = null,
                                indication = ripple(bounded = false),
                            ) {
                                copyDate(formatDate(date))
                            }.semantics { this.contentDescription = formatDate(date) },
                ) {
                    Text(
                        numeral.format(date.dayOfMonth),
                        style = MaterialTheme.typography.displayMedium,
                        modifier =
                            Modifier
                                .animateContentSize(appContentSizeAnimationSpec)
                                .semantics { this.hideFromAccessibility() },
                    )
                    HandleSacredMonth(highlightSacredMonths, date) {
                        Text(
                            monthName(date),
                            modifier =
                                Modifier
                                    .animateContentSize(appContentSizeAnimationSpec)
                                    .semantics { this.hideFromAccessibility() },
                        )
                    }
                }
                SelectionContainer(Modifier.semantics { this.hideFromAccessibility() }) {
                    Text(
                        linearDate(date),
                        modifier = Modifier.animateContentSize(appContentSizeAnimationSpec),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HandleSacredMonth(
    isExpanded: Boolean,
    date: AbstractDate,
    content: @Composable () -> Unit,
) {
    val displaySacredness =
        isExpanded && date is IslamicDate && date.isSacredMonths
    val backgroundColor by animateColor(
        if (displaySacredness)
            MaterialTheme.colorScheme.error.copy(alpha = .1f)
        else
            Color.Transparent,
    )
    val tooltipState = rememberTooltipState()
    val coroutine = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(stringResource(Res.string.sacred_month)) } },
        state = tooltipState,
        enableUserInput = false,
        modifier =
            Modifier
                .background(color = backgroundColor, shape = MaterialTheme.shapes.small)
                .then(
                    if (displaySacredness) {
                        Modifier
                            .clip(shape = MaterialTheme.shapes.small)
                            .clickable { coroutine.launch { tooltipState.show() } }
                    } else {
                        Modifier
                    },
                ).padding(horizontal = 4.dp),
        content = content,
    )
}

// https://en.wikipedia.org/wiki/Sacred_months
private val IslamicDate.isSacredMonths
    get() =
        when (this.month) {
            1, 7, 11, 12 -> true
            else -> false
        }

@Composable
fun ColumnScope.CalendarProgress(
    jdn: Jdn,
    selectedCalendar: Calendar,
    weekStart: WeekDay,
    numeral: Numeral,
    spacedColon: String,
    isExpanded: Boolean,
) {
    val date = jdn on selectedCalendar
    val startOfYearJdn = Jdn(selectedCalendar, date.year, 1, 1)
    val endOfYearJdn = Jdn(selectedCalendar, date.year + 1, 1, 1) - 1
    val currentWeek = jdn.getWeekOfYear(startOfYearJdn, weekStart)
    val weeksCount = endOfYearJdn.getWeekOfYear(startOfYearJdn, weekStart)
    val progresses =
        remember(jdn, selectedCalendar, weekStart) {
            val [passedDaysInSeason, totalSeasonDays] = jdn.getPositionInSeason()
            val monthLength = selectedCalendar.getMonthLength(date.year, date.month)
            listOf(
                Triple(Res.string.week, jdn.weekDay - weekStart + 1, 7),
                Triple(Res.string.month, date.dayOfMonth, monthLength),
                Triple(Res.string.season, passedDaysInSeason, totalSeasonDays),
                Triple(Res.string.year, jdn - startOfYearJdn, endOfYearJdn - startOfYearJdn),
            )
        }

    var amplitude by remember(isExpanded) { mutableFloatStateOf(1f) }
    if (isExpanded)
        LaunchedEffect(jdn) {
            val animationSpec = tween<Float>(1_000)
            animate(.75f, 0f, animationSpec = animationSpec) { value, _ ->
                amplitude = value
            }
        }

    AnimatedVisibility(isExpanded) {
        Row(
            horizontalArrangement = Arrangement.Center,
            modifier =
                Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth(),
        ) {
            val indicatorColor = animateColor(ProgressIndicatorDefaults.circularColor).value
            val indicatorTrackColor =
                animateColor(ProgressIndicatorDefaults.circularDeterminateTrackColor).value
            progresses.forEach { [stringId, current, max] ->
                val title = stringResource(stringId)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                        Modifier
                            .focusable(true)
                            .semantics {
                                this.contentDescription = "$title$spacedColon$current / $max"
                            }.padding(all = 8.dp),
                ) {
                    val progress by animateFloatAsState(
                        targetValue = current.toFloat() / max,
                        animationSpec =
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow,
                            ),
                    )
                    CircularWavyProgressIndicator(
                        modifier = Modifier.semantics { this.hideFromAccessibility() },
                        progress = { progress },
                        amplitude = { amplitude },
                        waveSpeed = if (amplitude == 0f) 0.dp else 15.dp,
                        color = indicatorColor,
                        trackColor = indicatorTrackColor,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(title, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    AnimatedVisibility(isExpanded) {
        AutoSizedBodyText(
            stringResource(
                Res.string.start_of_year_diff,
                numeral.format(jdn - startOfYearJdn + 1),
                numeral.format(currentWeek),
                numeral.format(date.month),
            ),
        )
    }
    AnimatedVisibility(isExpanded) {
        AutoSizedBodyText(
            stringResource(
                Res.string.end_of_year_diff,
                numeral.format(endOfYearJdn - jdn),
                numeral.format(weeksCount - currentWeek),
                numeral.format(12 - date.month),
            ),
            topPadding = 0.dp,
        )
    }
}

@Composable
fun CalendarOverview(
    jdn: Jdn,
    today: Jdn,
    selectedCalendar: Calendar,
    shownCalendars: List<Calendar>,
    weekStart: WeekDay,
    numeral: Numeral,
    spacedColon: String,
    weekday: String,
    isExpanded: Boolean,
    alwaysShowMoon: Boolean,
    astronomicalExtras: Boolean,
    persian: Boolean,
    ancientEvents: Boolean,
    monthName: (AbstractDate) -> String,
    linearDate: (AbstractDate) -> String,
    formatDate: (AbstractDate) -> String,
    copyDate: (String) -> Unit,
    distance: @Composable () -> String,
    modifier: Modifier = Modifier,
    moon: @Composable () -> Unit,
    edit: @Composable BoxScope.() -> Unit = {},
    lunar: @Composable ColumnScope.() -> Unit = {},
    extras: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier) {
        Box(Modifier.fillMaxWidth()) {
            CalendarWeekday(
                weekday, isExpanded || alwaysShowMoon,
                Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp), moon,
            )
            edit()
        }
        val showExtras = isExpanded && astronomicalExtras
        CalendarsFlow(shownCalendars, jdn, showExtras, numeral, monthName, linearDate, formatDate, copyDate)
        Spacer(Modifier.height(4.dp))
        AnimatedVisibility(jdn != today) {
            AutoSizedBodyText(stringResource(Res.string.days_distance) + spacedColon + distance())
        }
        extras()
        if (persian) {
            val date = jdn.toPersianDate()
            val historical = ancientEvents || showExtras
            AnimatedVisibility(historical || date.isOldEra) {
                val old = HistoricalPersianDate(date, numeral)
                AutoSizedBodyText(old.jalaliName + persianDelimiter + old.fasliDayName)
            }
            AnimatedVisibility(historical) {
                AutoSizedBodyText(formatAsSeleucidAndYazdegerdDate(jdn, numeral))
            }
        }
        lunar()
        CalendarProgress(jdn, selectedCalendar, weekStart, numeral, spacedColon, isExpanded)
        Spacer(Modifier.height(8.dp))
        ExpandArrow(
            modifier = Modifier.size(with(LocalDensity.current) { 20.sp.toDp() }).align(Alignment.CenterHorizontally),
            isExpanded = isExpanded,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
