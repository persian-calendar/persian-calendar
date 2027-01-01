package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_DAYS_SCREEN_ICON
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_DAYS_SCREEN_SURFACE_CONTENT
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.add_event
import com.byagowi.persiancalendar.shared.generated.resources.search_in_events
import com.byagowi.persiancalendar.ui.common.AppFloatingActionButton
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.addIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.searchIcon
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.noTransitionSpec
import com.byagowi.persiancalendar.ui.utils.appBoundsTransform
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun AddEventButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isGradient: Boolean = true,
    visible: Boolean = true,
) {
    AnimatedVisibility(visible, modifier, enter = scaleIn(), exit = scaleOut()) {
        AppFloatingActionButton(onClick, isGradient = isGradient) {
            Icon(addIcon, stringResource(Res.string.add_event))
        }
    }
}

@Composable
fun CalendarHeading(
    title: String?,
    subtitle: String,
    subtitleContent: @Composable (String) -> Unit = {
        Text(it, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    },
) {
    if (title != null)
        Crossfade(title) {
            Text(it, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    AnimatedVisibility(subtitle.isNotEmpty()) {
        Crossfade(subtitle) { subtitleContent(it) }
    }
}

@Composable
fun CalendarPanes(
    wide: Boolean,
    pagerSize: DpSize,
    availableHeight: Dp,
    grid: @Composable (Modifier) -> Unit,
    details: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    gridVisible: Boolean = true,
) {
    if (wide)
        Row(modifier) {
            grid(Modifier.size(pagerSize))
            details(Modifier.weight(1f).fillMaxHeight())
        }
    else
        Column(modifier) {
            val density = LocalDensity.current
            var gridHeight by remember { mutableStateOf(pagerSize.height / 7 * 6) }
            AnimatedVisibility(gridVisible) {
                grid(
                    Modifier
                        .onSizeChanged { gridHeight = with(density) { it.height.toDp() } }
                        .animateContentSize(appContentSizeAnimationSpec),
                )
            }
            details(Modifier.defaultMinSize(minHeight = (availableHeight - gridHeight).coerceAtLeast(0.dp)))
        }
}

fun Modifier.calendarEdgeSwipe(scroll: ScrollState, swipe: (Boolean) -> Unit): Modifier =
    detectSwipe {
        val atTop = scroll.value == 0
        val atEnd = scroll.value == scroll.maxValue
        { up: Boolean -> if ((up && atEnd) || (!up && atTop)) swipe(up) }
    }

@Composable
fun CalendarAgenda(
    tabs: List<DetailsTab>,
    selected: DetailsTab?,
    onSelect: (DetailsTab?) -> Unit,
    day: Jdn,
    today: Jdn,
    numeral: Numeral,
    workTitle: (Jdn) -> String?,
    bottomPadding: Dp,
    headerScroll: ScrollState? = null,
    onSwipe: (Boolean) -> Unit,
    content: @Composable ColumnScope.(DetailsTab) -> Unit,
) {
    val current by rememberUpdatedState(selected)
    val swipe by rememberUpdatedState(onSwipe)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    fun gestures(scroll: ScrollState): Modifier {
        val vertical = Modifier.calendarEdgeSwipe(scroll) { swipe(it) }
        if (headerScroll == null || tabs.size < 2) return vertical
        return vertical.detectHorizontalSwipe(key1 = tabs) {
            { left ->
                onSelect(current?.let { tabs[(tabs.indexOf(it) + if (left xor rtl) 1 else -1).mod(tabs.size)] })
            }
        }
    }
    if (headerScroll == null) {
        CalendarDetailPager(tabs, selected, onSelect, ::gestures) { tab ->
            if (tab == DetailsTab.Events) {
                Spacer(Modifier.height(16.dp))
                ShiftSummary(today, day, numeral, workTitle)
            }
            content(tab)
            if (tab == DetailsTab.Events) Spacer(Modifier.height(bottomPadding))
        }
    } else {
        val modifier = gestures(headerScroll)
        CalendarDetails(tabs, selected, onSelect, modifier, modifier) { tab ->
            if (tab == DetailsTab.Events) ShiftSummary(today, day, numeral, workTitle)
            if (tab != null) content(tab)
        }
    }
}

@Composable
fun CalendarDetails(
    tabs: List<DetailsTab>,
    selectedTab: DetailsTab?,
    onSelectedTabChange: (DetailsTab?) -> Unit,
    modifier: Modifier = Modifier,
    tabsModifier: Modifier = Modifier,
    content: @Composable ColumnScope.(DetailsTab?) -> Unit,
) {
    if (tabs.isNotEmpty())
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CalendarDetailTabs(tabs, selectedTab, onSelectedTabChange, tabsModifier)
            }
        }
    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            (fadeIn() + expandVertically()).togetherWith(fadeOut() + shrinkVertically())
        },
        modifier = modifier.fillMaxWidth(),
    ) { tab ->
        Column(Modifier.padding(top = (if (tab == DetailsTab.Events) 0 else 6).dp)) {
            content(tab)
        }
    }
}

@Composable
fun CalendarDetailPager(
    tabs: List<DetailsTab>,
    selectedTab: DetailsTab?,
    onSelectedTabChange: (DetailsTab) -> Unit,
    scrollModifier: (ScrollState) -> Modifier = { Modifier },
    content: @Composable ColumnScope.(DetailsTab) -> Unit,
) {
    if (tabs.isEmpty()) return
    Column {
        val pagerState =
            key(tabs) {
                rememberPagerState(
                    initialPage = tabs.indexOf(selectedTab).coerceAtLeast(0),
                ) { tabs.size }
            }
        val coroutineScope = rememberCoroutineScope()
        if (tabs.size > 1)
            PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                divider = {},
                containerColor = Color.Transparent,
                indicator = {
                    val offset = pagerState.currentPage
                    val tabIndicatorColor by animateColor(MaterialTheme.colorScheme.primary)
                    TabRowDefaults.PrimaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(selectedTabIndex = offset),
                        color = tabIndicatorColor,
                    )
                },
            ) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        text = { Text(stringResource(tab.title)) },
                        modifier = Modifier.clip(MaterialTheme.shapes.large),
                        selected = pagerState.currentPage == index,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                    )
                }
            }

        LaunchedEffect(pagerState.currentPage, tabs) {
            tabs.getOrNull(pagerState.currentPage)?.let {
                if (selectedTab != it) onSelectedTabChange(it)
            }
        }
        LaunchedEffect(selectedTab) {
            val page = tabs.indexOf(selectedTab)
            if (page >= 0 && page != pagerState.currentPage && !pagerState.isScrollInProgress) {
                pagerState.scrollToPage(page)
            }
        }
        HorizontalPager(state = pagerState, verticalAlignment = Alignment.Top) { index ->
            val pageTab = tabs.getOrNull(index) ?: return@HorizontalPager
            Box {
                val scrollState = rememberScrollState()
                Column(
                    Modifier
                        .verticalScroll(scrollState)
                        .then(scrollModifier(scrollState)),
                ) {
                    content(pageTab)
                }
                ScrollShadow(scrollState)
            }
        }
    }
}

@Composable
fun SharedTransitionScope.WeekModeTransition(
    week: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (week: Boolean, toggle: Modifier, days: Modifier) -> Unit,
) {
    AnimatedContent(week, modifier, transitionSpec = noTransitionSpec) { showWeek ->
        @Composable
        fun bounds(key: String) =
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key),
                animatedVisibilityScope = this@AnimatedContent,
                boundsTransform = appBoundsTransform,
            )
        content(showWeek, bounds(SHARED_CONTENT_KEY_DAYS_SCREEN_ICON), bounds(SHARED_CONTENT_KEY_DAYS_SCREEN_SURFACE_CONTENT))
    }
}

@Composable
fun CalendarSearchBar(searching: Boolean, content: @Composable (Boolean) -> Unit) {
    Crossfade(searching, content = content)
}

@Composable
fun RowScope.CalendarActions(
    showToday: Boolean,
    today: () -> Unit,
    search: () -> Unit,
    visible: Boolean = true,
    todayShortcut: String? = null,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(visible) {
        TodayActionButton(showToday, shortcut = todayShortcut, onClick = today)
    }
    AnimatedVisibility(visible) {
        AppIconButton(searchIcon, stringResource(Res.string.search_in_events), shortcut = "Ctrl+F", onClick = search)
    }
    AnimatedVisibility(visible) { content() }
}
