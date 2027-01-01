package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.constellation
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.zodiac_sign
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.NumberEdit
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.doneIcon
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

data class Entry(
    val startClock: String,
    val startDate: String,
    val endClock: String,
    val endDate: String,
    val upcoming: Boolean,
)

private const val yearPages = 5000

private enum class HeaderAction { DialogIcon, Reset, Confirm }

@Composable
fun ScorpioDialog(
    currentYear: Int,
    numeral: Numeral,
    spacedComma: String,
    entryLabel: String,
    exitLabel: String,
    loadEntries: (Int, List<Double>, Boolean) -> List<Entry>,
    modifier: Modifier = Modifier,
    symbolFont: FontFamily? = null,
    feedback: () -> Unit = {},
    onDismissRequest: () -> Unit,
) {
    val types =
        listOf(
            stringResource(Res.string.zodiac_sign) to Zodiac.SCORPIO.tropicalRange,
            stringResource(Res.string.constellation) to Zodiac.SCORPIO.iauRange,
        )
    val yearPagerState = rememberPagerState(initialPage = yearPages / 2, pageCount = { yearPages })
    val pendingConfirms = remember { mutableStateListOf<() -> Unit>() }
    if (remember { derivedStateOf { yearPagerState.currentPageOffsetFraction != 0f } }.value) {
        pendingConfirms.forEach { it() }
    }
    val coroutineScope = rememberCoroutineScope()
    AppDialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Crossfade(
                    targetState =
                        when {
                            pendingConfirms.isNotEmpty() -> HeaderAction.Confirm
                            yearPagerState.currentPage != yearPages / 2 -> HeaderAction.Reset
                            else -> HeaderAction.DialogIcon
                        },
                ) { action ->
                    when (action) {
                        HeaderAction.Confirm -> {
                            AppIconButton(
                                icon = doneIcon,
                                title = stringResource(Res.string.accept),
                                onClick = { pendingConfirms.forEach { it() } },
                            )
                        }

                        HeaderAction.Reset -> {
                            TodayActionButton {
                                coroutineScope.launch { yearPagerState.animateScrollToPage(yearPages / 2) }
                            }
                        }

                        HeaderAction.DialogIcon -> {
                            Text(
                                Zodiac.SCORPIO.symbol,
                                fontFamily = symbolFont,
                                fontSize = 20.sp,
                            )
                        }
                    }
                }
                HorizontalPager(yearPagerState) { page ->
                    val year = page - yearPages / 2 + currentYear
                    var showTextEdit by remember { mutableStateOf(false) }
                    Crossfade(targetState = showTextEdit) { state ->
                        Box(contentAlignment = Alignment.Center) {
                            if (state)
                                NumberEdit(
                                    numeral = numeral,
                                    dismissNumberEdit = { showTextEdit = false },
                                    pendingConfirms = pendingConfirms,
                                    modifier = Modifier.fillMaxWidth(),
                                    isValid = {
                                        it in (currentYear - yearPages / 2..<currentYear + yearPages / 2)
                                    },
                                    initialValue = year,
                                ) {
                                    coroutineScope.launch {
                                        val targetPage = it + yearPages / 2 - currentYear
                                        if (abs(targetPage - yearPagerState.currentPage) > 5) {
                                            yearPagerState.requestScrollToPage(targetPage)
                                        } else {
                                            yearPagerState.animateScrollToPage(targetPage)
                                        }
                                    }
                                }
                            Text(
                                stringResource(Res.string.moon_in_scorpio) + spacedComma +
                                    numeral.format(
                                        year,
                                    ),
                                maxLines = 1,
                                modifier =
                                    Modifier
                                        .alpha(if (state) 0f else 1f)
                                        .fillMaxWidth()
                                        .clickable { showTextEdit = true },
                                textAlign = TextAlign.Center,
                                autoSize =
                                    TextAutoSize.StepBased(
                                        minFontSize = 9.sp,
                                        maxFontSize = LocalTextStyle.current.fontSize,
                                    ),
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
    ) {
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { types.size })
        PrimaryTabRow(
            selectedTabIndex = pagerState.currentPage,
            divider = {},
            containerColor = Color.Transparent,
            indicator = {
                TabRowDefaults.PrimaryIndicator(Modifier.tabIndicatorOffset(pagerState.currentPage))
            },
        ) {
            types.forEachIndexed { i, [title, _] ->
                Tab(
                    text = { Text(title) },
                    modifier = Modifier.clip(MaterialTheme.shapes.large),
                    selected = i == pagerState.currentPage,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        feedback()
                        coroutineScope.launch { pagerState.scrollToPage(i) }
                    },
                )
            }
        }
        HorizontalPager(state = pagerState, modifier = Modifier.animateContentSize()) { page ->
            val year = yearPagerState.currentPage - yearPages / 2 + currentYear
            val entries =
                remember(currentYear, year) {
                    loadEntries(year, types[page].second, year == currentYear)
                }
            SelectionContainer {
                Column {
                    @Composable
                    fun Cell(text: String, weight: Float) {
                        Text(
                            text = text,
                            maxLines = 1,
                            autoSize =
                                TextAutoSize.StepBased(
                                    minFontSize = 5.sp,
                                    maxFontSize = LocalTextStyle.current.fontSize,
                                ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(weight),
                        )
                    }
                    Row(Modifier.padding(top = 4.dp)) {
                        Cell(entryLabel, 1f)
                        Cell(exitLabel, 1f)
                    }
                    val outlineColor = MaterialTheme.colorScheme.outlineVariant
                    Column(
                        Modifier.drawWithContent {
                            drawContent()
                            drawLine(
                                color = outlineColor,
                                strokeWidth = 1.dp.toPx(),
                                start = Offset(size.width / 2, 0f),
                                end = Offset(size.width / 2, size.height),
                            )
                        },
                    ) {
                        entries.forEach { entry ->
                            HorizontalDivider()
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                        .then(
                                            if (entry.upcoming)
                                                Modifier.background(
                                                    MaterialTheme.colorScheme.surfaceContainerLowest,
                                                    MaterialTheme.shapes.medium,
                                                )
                                            else
                                                Modifier,
                                        ).padding(vertical = 2.dp, horizontal = 4.dp),
                            ) {
                                Cell(entry.startClock, 1f)
                                Cell(entry.startDate, 2f)
                                Cell(entry.endClock, 1f)
                                Cell(entry.endDate, 2f)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun scorpioEntries(
    year: Int,
    range: List<Double>,
    markUpcoming: Boolean,
    today: Jdn,
    mainCalendar: Calendar,
    longitude: (Jdn) -> Double,
    crossing: (Jdn, Double) -> String?,
    date: (Jdn) -> String,
): List<Entry> {
    val yearStart = Jdn(mainCalendar.createDate(year, 1, 1))
    val yearEnd = Jdn(mainCalendar.createDate(year + 1, 1, 1)) - 1
    val [rangeStart, rangeEnd] = range
    val inRange = rangeStart..rangeEnd
    var firstComing = markUpcoming
    return sequence {
        var day = yearStart
        while (longitude(day) in inRange) day -= 1
        while (day <= yearEnd) {
            val startClock = crossing(day, rangeStart)
            if (startClock != null) {
                val startDay = day
                var endDay = day
                var endClock = crossing(endDay, rangeEnd)
                while (endClock == null) {
                    endDay += 1
                    endClock = crossing(endDay, rangeEnd)
                }
                val upcoming = firstComing && today <= startDay
                if (upcoming) firstComing = false
                yield(
                    Entry(
                        startClock = startClock,
                        startDate = date(startDay),
                        endClock = endClock,
                        endDate = date(endDay),
                        upcoming = upcoming,
                    ),
                )
                day = endDay
            }
            day += 1
        }
    }.toList()
}
