package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.shared.generated.resources.schedule
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import io.github.persiancalendar.calendar.AbstractDate
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

@Composable
fun <T> ScheduleScreenContent(
    initiallySelectedDay: Jdn,
    today: Jdn,
    calendar: Calendar,
    numeral: Numeral,
    monthName: (AbstractDate) -> String,
    newYearTitle: (AbstractDate) -> String,
    dayDescription: (Jdn) -> String?,
    select: (Jdn) -> Unit,
    eventsFor: @Composable (Jdn) -> List<T>?,
    eventCards: @Composable (Jdn, List<T>, Modifier) -> Unit,
    navigationIcon: @Composable () -> Unit,
    menu: @Composable (@Composable ColumnScope.(() -> Unit) -> Unit) -> Unit,
    datePicker: @Composable (Jdn, () -> Unit, (Jdn) -> Unit) -> Unit,
    printItem: @Composable (Jdn, () -> Unit) -> Unit,
    surface: @Composable (Modifier, @Composable BoxScope.() -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    topBarModifier: Modifier = Modifier,
    circleTextStyle: TextStyle = MaterialTheme.typography.titleLarge,
    preload: @Composable (Jdn, Int) -> Unit = { _, _ -> },
) {
    var baseJdn by remember { mutableStateOf(initiallySelectedDay) }
    val listState = rememberLazyListState(ITEMS_COUNT / 2, 0)
    var isFirstTime by remember { mutableStateOf(true) }
    val firstVisibleItemJdn by remember {
        derivedStateOf { indexToJdn(baseJdn, listState.firstVisibleItemIndex) }
    }
    val preloadRange by remember {
        derivedStateOf {
            val first = (listState.firstVisibleItemIndex - PRELOAD_DAYS).coerceAtLeast(0)
            val lastVisible =
                listState.layoutInfo.visibleItemsInfo
                    .lastOrNull()
                    ?.index
                    ?: listState.firstVisibleItemIndex
            val last = (lastVisible + PRELOAD_DAYS).coerceAtMost(ITEMS_COUNT - 1)
            indexToJdn(baseJdn, first) to (last - first + 1)
        }
    }
    LaunchedEffect(today) {
        if (isFirstTime) {
            isFirstTime = false
        } else if (firstVisibleItemJdn == today - 1) {
            baseJdn = today
            listState.animateScrollToItem(ITEMS_COUNT / 2)
        }
    }
    val coroutineScope = rememberCoroutineScope()
    var showDatePickerDialog by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                modifier = topBarModifier,
                title = {
                    val date = firstVisibleItemJdn on calendar
                    val screenTitle = stringResource(Res.string.schedule)
                    Column(Modifier.semantics { this.contentDescription = screenTitle }.clickable { showDatePickerDialog = true }) {
                        Crossfade(targetState = monthName(date)) { state ->
                            Text(state, style = MaterialTheme.typography.titleLarge)
                        }
                        Crossfade(targetState = numeral.format(date.year)) { state ->
                            Text(state, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                },
                navigationIcon = navigationIcon,
                actions = {
                    TodayActionButton(today != firstVisibleItemJdn) {
                        baseJdn = today
                        coroutineScope.launch {
                            val destination = ITEMS_COUNT / 2
                            if (abs(listState.firstVisibleItemIndex - destination) < 30) {
                                listState.animateScrollToItem(ITEMS_COUNT / 2)
                            } else {
                                listState.scrollToItem(ITEMS_COUNT / 2)
                            }
                        }
                    }

                    if (showDatePickerDialog) {
                        datePicker(firstVisibleItemJdn, { showDatePickerDialog = false }) { jdn ->
                            if (abs(firstVisibleItemJdn - jdn) > 30 || abs(baseJdn - jdn) > 30) {
                                baseJdn = jdn
                            }
                            coroutineScope.launch {
                                listState.animateScrollToItem(jdn - baseJdn + ITEMS_COUNT / 2)
                            }
                        }
                    }

                    menu { closeMenu ->
                        AppDropdownMenuItem({ Text(stringResource(Res.string.select_date)) }) {
                            showDatePickerDialog = true
                            closeMenu()
                        }

                        printItem(firstVisibleItemJdn, closeMenu)
                    }
                },
            )
        },
    ) { paddingValues ->
        surface(Modifier.padding(top = paddingValues.calculateTopPadding())) {
            preload(preloadRange.first, preloadRange.second)
            LazyColumn(
                state = listState,
                contentPadding =
                    WindowInsets.safeDrawing
                        .only(
                            sides = WindowInsetsSides.Horizontal,
                        ).asPaddingValues(),
            ) {
                items(ITEMS_COUNT) { index ->
                    val jdn = indexToJdn(baseJdn, index)
                    if (index == 0 || index == ITEMS_COUNT - 1)
                        return@items MoreButton(
                            title = stringResource(Res.string.more),
                            modifier =
                                Modifier.padding(
                                    top = if (index == 0) 20.dp else 16.dp,
                                    bottom = if (index == 0) 8.dp else paddingValues.calculateBottomPadding(),
                                    start = 24.dp,
                                ),
                        ) {
                            baseJdn = jdn
                            coroutineScope.launch { listState.scrollToItem(ITEMS_COUNT / 2) }
                        }
                    val events = eventsFor(jdn)
                    Column {
                        // Give pending days a size so LazyColumn does not enqueue hundreds of
                        // zero-height rows before the first asynchronous result arrives.
                        if (events == null) {
                            Spacer(Modifier.height(64.dp))
                        }
                        val date = jdn on calendar
                        if (!events.isNullOrEmpty())
                            Row(
                                Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp),
                            ) {
                                Box(
                                    Modifier
                                        .clickable(
                                            interactionSource = null,
                                            indication = ripple(bounded = false),
                                        ) {
                                            select(jdn)
                                        }.size(32.dp)
                                        .background(
                                            when {
                                                jdn < today -> {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(
                                                        alpha = .6f,
                                                    )
                                                }

                                                jdn > today -> {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                }
                                                else -> {
                                                    MaterialTheme.colorScheme.primary
                                                }
                                            },
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = numeral.format(date.dayOfMonth),
                                        style = circleTextStyle,
                                        color =
                                            if (jdn == today)
                                                MaterialTheme.colorScheme.onPrimary
                                            else
                                                MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier =
                                            Modifier.semantics {
                                                dayDescription(jdn)?.let { contentDescription = it }
                                            },
                                    )
                                }
                                eventCards(jdn, events, Modifier.padding(start = 8.dp))
                            }
                        if (date.dayOfMonth == calendar.getMonthLength(date.year, date.month)) {
                            val next = jdn + 1
                            val nextMonth = next on calendar
                            Text(
                                if (nextMonth.month == 1) newYearTitle(nextMonth) else monthName(nextMonth),
                                fontSize = 24.sp,
                                modifier =
                                    Modifier
                                        .padding(start = 24.dp, end = 24.dp, top = 24.dp)
                                        .clickable(interactionSource = null, indication = ripple(bounded = false)) {
                                            select(next)
                                        },
                            )
                        }
                    }
                }
            }
            ScrollShadow(listState)
        }
    }
}

private const val ITEMS_COUNT = 365 * 2
private const val PRELOAD_DAYS = 12

private fun indexToJdn(baseJdn: Jdn, index: Int) = baseJdn + index - ITEMS_COUNT / 2
