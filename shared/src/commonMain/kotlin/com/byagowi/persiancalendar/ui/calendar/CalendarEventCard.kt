package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.afghanistan
import com.byagowi.persiancalendar.shared.generated.resources.ancient_event_source
import com.byagowi.persiancalendar.shared.generated.resources.ancient_iran
import com.byagowi.persiancalendar.shared.generated.resources.international_source
import com.byagowi.persiancalendar.shared.generated.resources.iran_event_source
import com.byagowi.persiancalendar.shared.generated.resources.jalali
import com.byagowi.persiancalendar.shared.generated.resources.personal_calendar
import com.byagowi.persiancalendar.shared.generated.resources.tehran_university
import com.byagowi.persiancalendar.shared.generated.resources.view_source
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.theme.noTransitionSpec
import org.jetbrains.compose.resources.stringResource

@Composable
fun EventTransition(
    title: String,
    color: Color,
    animateTitle: Boolean = true,
    content: @Composable (String, Color) -> Unit,
) {
    val background by animateColor(color)
    AnimatedContent(title, transitionSpec = if (animateTitle) appCrossfadeSpec else noTransitionSpec) {
        content(it, background)
    }
}

@Composable
fun CalendarEventCard(
    title: String,
    backgroundColor: Color,
    compact: Boolean,
    onClick: () -> Unit,
    description: String = title,
    extra: @Composable (Color) -> Unit = {},
    trailing: @Composable RowScope.(Color, Shape) -> Unit,
) {
    val shape = if (compact) MaterialTheme.shapes.small else MaterialTheme.shapes.medium
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(backgroundColor)
            .clickable(onClickLabel = stringResource(Res.string.view_source), onClick = onClick)
            .focusable(true)
            .semantics {
                this.contentDescription = description
            }.padding(
                horizontal = (if (compact) 6 else 8).dp,
                vertical = (if (compact) 4 else 8).dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val contentColor by animateColor(eventTextColor(backgroundColor))
        Column(modifier = Modifier.weight(1f, fill = false)) {
            SelectionContainer(Modifier.semantics { this.hideFromAccessibility() }) {
                Text(
                    text = title,
                    color = contentColor,
                    style =
                        MaterialTheme.typography.bodyMedium.copy(
                            textDirection = TextDirection.Content,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            extra(contentColor)
        }
        trailing(contentColor, shape)
    }
}

@Composable
fun CalendarEventSource(
    source: EventSource?,
    holiday: Boolean,
    isPersonal: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val chipTextColor =
        when {
            isPersonal -> MaterialTheme.colorScheme.onSurface
            holiday -> MaterialTheme.colorScheme.onPrimaryFixed
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }.copy(alpha = .65f)
    val chipBackgroundColor =
        when {
            isPersonal -> MaterialTheme.colorScheme.surface
            holiday -> MaterialTheme.colorScheme.primaryFixed
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        }.copy(alpha = .65f)
    val parts =
        if (isPersonal) {
            listOf(stringResource(Res.string.personal_calendar))
        } else {
            when (source) {
                EventSource.Iran, EventSource.IranFormer -> listOf(stringResource(Res.string.tehran_university))
                EventSource.Afghanistan -> listOf(stringResource(Res.string.afghanistan))
                EventSource.International -> listOf(stringResource(Res.string.international_source))
                EventSource.AncientIran -> listOf(stringResource(Res.string.ancient_iran), stringResource(Res.string.jalali))
                EventSource.Nepal, null -> emptyList()
            }
        }
    Row(
        Modifier
            .padding(start = 8.dp)
            .clip(shape)
            .then(modifier),
    ) {
        parts.forEachIndexed { i, part ->
            val partModifier =
                Modifier
                    .padding(start = if (i != 0) 2.dp else 0.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .heightIn(min = 20.dp)
                    .background(animateColor(chipBackgroundColor).value)
                    .padding(
                        start = if (i == 0) 8.dp else 4.dp,
                        end = if (i == parts.lastIndex) 8.dp else 4.dp,
                    )
            val color by animateColor(chipTextColor)
            Text(
                text = part,
                color = color,
                style = MaterialTheme.typography.bodySmall,
                modifier = partModifier,
            )
        }
    }
}

@Composable
fun EventSource.description(title: String): String? =
    when (this) {
        EventSource.Afghanistan -> stringResource(Res.string.afghanistan)
        EventSource.International -> stringResource(Res.string.international_source)
        EventSource.AncientIran -> stringResource(Res.string.ancient_event_source)
        EventSource.Iran -> stringResource(Res.string.iran_event_source, title)
        else -> null
    }

fun eventTextColor(color: Color): Color = if (color.luminance() > .5) Color.Black else Color.White
