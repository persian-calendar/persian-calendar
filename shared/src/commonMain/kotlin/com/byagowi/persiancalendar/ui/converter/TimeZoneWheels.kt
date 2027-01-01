package com.byagowi.persiancalendar.ui.converter

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.ui.common.NumberPicker
import com.byagowi.persiancalendar.ui.common.calendarPickerHeight
import kotlin.math.abs

@Composable
fun TextWithSlideAnimation(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.height(calendarPickerHeight() + 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Up,
                    animationSpec = tween(500),
                ) togetherWith
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Up,
                        animationSpec = tween(500),
                    )
            },
        ) {
            SelectionContainer {
                Text(it, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

fun timeZonesNeedReset(clock: Long, now: Long, zonesChanged: Boolean) =
    zonesChanged || abs(clock - now) > 60_000L

@Composable
fun TimeZonePanes(
    landscape: Boolean,
    difference: String,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    if (landscape)
        Column {
            Row(Modifier.padding(horizontal = 24.dp)) {
                first(Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                second(Modifier.weight(1f))
            }
            TextWithSlideAnimation(difference, modifier = Modifier.padding(top = 4.dp))
        }
    else
        Column(Modifier.padding(horizontal = 24.dp)) {
            first(Modifier)
            TextWithSlideAnimation(difference, modifier = Modifier.padding(vertical = 4.dp))
            second(Modifier)
        }
}

fun timeZoneLabel(id: String, offsetMinutes: Int): String {
    val name = id.substringAfterLast('/').replace('_', ' ')
    val sign = if (offsetMinutes < 0) "-" else "+"
    val minutes = abs(offsetMinutes)

    fun Int.pad() = toString().padStart(2, '0')
    return "$name ($sign${(minutes / 60).pad()}:${(minutes % 60).pad()})"
}

@Composable
fun TimeZoneWheels(
    numeral: Numeral,
    zoneCount: Int,
    selected: Int,
    zoneLabel: (Int) -> String,
    hour: Int,
    minute: Int,
    onZone: (Int) -> Unit,
    onHour: (Int) -> Unit,
    onMinute: (Int) -> Unit,
    pendingConfirms: SnapshotStateList<() -> Unit>,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
            NumberPicker(
                numeral, selected, 0..<zoneCount, pendingConfirms,
                Modifier.weight(3f), label = zoneLabel, disableEdit = true, onValueChange = onZone,
            )
            Spacer(Modifier.width(4.dp))
            NumberPicker(numeral, hour, 0..23, pendingConfirms, Modifier.weight(1f), onValueChange = onHour)
            Text(":")
            NumberPicker(numeral, minute, 0..59, pendingConfirms, Modifier.weight(1f), onValueChange = onMinute)
        }
    }
}
