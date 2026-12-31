package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec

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
    if (wide) Row(modifier) {
        grid(Modifier.size(pagerSize))
        details(Modifier.weight(1f).fillMaxHeight())
    } else Column(modifier) {
        val density = LocalDensity.current
        var gridHeight by remember { mutableStateOf(pagerSize.height / 7 * 6) }
        AnimatedVisibility(gridVisible) {
            grid(
                Modifier.onSizeChanged { gridHeight = with(density) { it.height.toDp() } }
                    .animateContentSize(appContentSizeAnimationSpec),
            )
        }
        details(Modifier.defaultMinSize(minHeight = (availableHeight - gridHeight).coerceAtLeast(0.dp)))
    }
}

@Composable
fun CalendarDetails(
    tabs: List<DetailsTab>,
    selectedTab: DetailsTab?,
    onSelectedTabChange: (DetailsTab?) -> Unit,
    tabsModifier: Modifier,
    contentModifier: Modifier = Modifier,
    content: @Composable ColumnScope.(DetailsTab?) -> Unit,
) {
    if (tabs.isNotEmpty()) CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        CalendarDetailTabs(tabs, selectedTab, onSelectedTabChange, tabsModifier)
    }
    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            (fadeIn() + expandVertically()).togetherWith(fadeOut() + shrinkVertically())
        },
        modifier = contentModifier.fillMaxWidth(),
    ) { tab ->
        Column(Modifier.padding(top = (if (tab == DetailsTab.Events) 0 else 6).dp)) {
            content(tab)
        }
    }
}
