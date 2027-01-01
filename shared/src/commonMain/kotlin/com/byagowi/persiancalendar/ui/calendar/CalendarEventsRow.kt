package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.ui.calendar.calendarpager.pagerArrowSizeAndPadding
import com.byagowi.persiancalendar.ui.common.ExpandArrow
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import org.jetbrains.compose.resources.stringResource

@Composable
fun <E> CalendarEventsRow(
    events: List<List<E>>,
    numeral: Numeral,
    eventTitle: (E) -> String,
    eventColor: @Composable (E) -> Color,
    onEventClick: (column: Int, event: E) -> Unit,
    defaultWidthReduction: Dp,
    horizontalPadding: Dp,
    itemsTextStyle: TextStyle,
    defaultItems: Int,
    itemHeight: Dp,
    shape: Shape,
    modifier: Modifier = Modifier,
    header: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.(i: Int, content: @Composable () -> Unit) -> Unit = { _, content -> content() },
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val clickToExpandModifier =
        Modifier.clickable(
            onClickLabel = stringResource(Res.string.more),
            interactionSource = null,
            indication = null,
        ) { isExpanded = !isExpanded }
    val maxEventsCount = events.maxOf { it.size }
    Box {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier =
                modifier.then(
                    if (maxEventsCount > defaultItems) clickToExpandModifier else Modifier,
                ),
        ) {
            Row(
                Modifier
                    .animateContentSize(appContentSizeAnimationSpec)
                    .padding(horizontal = horizontalPadding),
            ) {
                header()
                events.forEachIndexed { column, dayEvents ->
                    Column(modifier = Modifier.weight(1f)) {
                        content(column) {
                            dayEvents.forEachIndexed { i, event ->
                                if (isExpanded || dayEvents.size <= defaultItems || i < defaultItems - 1) {
                                    val color = eventColor(event)
                                    Box(
                                        Modifier
                                            .requiredHeight(height = itemHeight)
                                            .fillMaxSize()
                                            .padding(
                                                top = if (i == 0) 2.dp else 0.dp,
                                                bottom = 2.dp,
                                                start = defaultWidthReduction / 2,
                                                end = defaultWidthReduction / 2,
                                            ).clip(shape)
                                            .background(color)
                                            .clickable { onEventClick(column, event) },
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text(
                                            " " + eventTitle(event),
                                            maxLines = 1,
                                            style = itemsTextStyle,
                                            color = eventTextColor(color),
                                        )
                                    }
                                } else if (i == defaultItems - 1)
                                    Text(
                                        " +" + numeral.format(dayEvents.size - defaultItems + 1),
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 4.dp),
                                        maxLines = 1,
                                        style = itemsTextStyle,
                                    )
                            }
                        }
                    }
                }
            }
        }
        Box(
            Modifier
                .width(pagerArrowSizeAndPadding.dp)
                .padding(bottom = 2.dp)
                .align(Alignment.BottomStart),
            contentAlignment = Alignment.BottomCenter,
        ) { if (maxEventsCount > defaultItems) ExpandArrow(isExpanded = isExpanded) }
    }
}
