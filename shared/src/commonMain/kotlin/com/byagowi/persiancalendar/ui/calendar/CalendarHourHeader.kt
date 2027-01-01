package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.ui.common.ExpandArrow
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import org.jetbrains.compose.resources.stringResource

@Composable
fun <E> CalendarHourHeader(
    events: List<List<E>>,
    eventsWithoutTime: List<List<E>>,
    scrollState: ScrollState,
    initialScroll: Int,
    cellWidth: Dp,
    bottomPadding: Dp,
    hasWeekPager: Boolean,
    isTalkBackEnabled: Boolean,
    personal: (E) -> Boolean,
    dismissSelection: (() -> Unit)? = null,
    dayEventsList: @Composable (List<E>, Modifier) -> Unit,
    weekEvents: @Composable (Dp, List<List<E>>) -> Unit,
    content: (@Composable ColumnScope.(List<E>, ScrollState, (Boolean) -> Unit) -> Unit)? = null,
) {
    val days = events.size
    val maxDayAllDayEvents = eventsWithoutTime.maxOf { it.size }
    var hasContent by remember { mutableStateOf(true) }
    val needsHeader =
        maxDayAllDayEvents != 0 || (days != 1 && !hasWeekPager) || (content != null && hasContent)
    val hasHeader by remember(needsHeader, scrollState, initialScroll) {
        derivedStateOf { needsHeader && scrollState.value <= initialScroll }
    }
    // Header
    AnimatedVisibility(
        visible = hasHeader,
        modifier =
            Modifier.windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
            ),
    ) {
        if (days == 1) {
            var isExpanded by rememberSaveable { mutableStateOf(false) }
            val clickToExpandModifier =
                Modifier.clickable(
                    onClickLabel = stringResource(Res.string.more),
                    interactionSource = null,
                    indication = null,
                ) { isExpanded = !isExpanded }
            val headerScrollState = rememberScrollState()
            val headerHasFilled = headerScrollState.maxValue != 0
            val dayEvents =
                (when {
                    headerHasFilled || isExpanded || isTalkBackEnabled -> events
                    else -> eventsWithoutTime
                })[0].filter { content == null || personal(it) }
            Box(if (dayEvents.size > 3) clickToExpandModifier else Modifier) {
                Box {
                    Column(
                        Modifier
                            .verticalScroll(headerScrollState)
                            .fillMaxWidth()
                            .then(
                                if (dismissSelection != null)
                                    Modifier.clickable(
                                        indication = null,
                                        interactionSource = null,
                                    ) { dismissSelection() }
                                else
                                    Modifier,
                            ),
                    ) {
                        val shownEvents = dayEvents.let { if (isExpanded) it else it.take(3) }
                        Spacer(Modifier.height(10.dp))
                        AnimatedVisibility(shownEvents.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                        }
                        dayEventsList(
                            shownEvents,
                            Modifier
                                .animateContentSize(appContentSizeAnimationSpec)
                                .padding(horizontal = 24.dp),
                        )
                        val appointments = eventsWithoutTime[0].filter { !personal(it) }
                        if (dayEvents.size > 3) {
                            Spacer(Modifier.height(4.dp))
                            ExpandArrow(
                                isExpanded = isExpanded,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        if (content != null) {
                            if (dayEvents.size <= 3) {
                                AnimatedVisibility(shownEvents.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                }
                            }
                            content(appointments, headerScrollState) { hasContent = it }
                        }
                        if (dayEvents.size > 3) {
                            Spacer(Modifier.height(if (isExpanded && headerHasFilled) bottomPadding else 0.dp))
                        }
                        if (content == null && dayEvents.size <= 3) {
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
                ScrollShadow(headerScrollState)
            }
        } else if (maxDayAllDayEvents != 0)
            weekEvents(cellWidth, eventsWithoutTime)
    }
}
