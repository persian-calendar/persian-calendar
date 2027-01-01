package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.days
import com.byagowi.persiancalendar.shared.generated.resources.days_distance
import com.byagowi.persiancalendar.shared.generated.resources.no_event
import com.byagowi.persiancalendar.shared.generated.resources.spaced_colon
import com.byagowi.persiancalendar.shared.generated.resources.spaced_comma
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

/** A new date never animates through an empty result or another date's event titles. */
@Composable
fun SelectedDayEvents(
    jdn: Jdn,
    empty: Boolean,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    // Retain only the layout measurement across dates, never the previous date's events.
    var contentHeight by remember { mutableIntStateOf(0) }
    val loadingHeight = with(LocalDensity.current) { contentHeight.toDp() }.coerceAtLeast(48.dp)
    var showProgress by remember(jdn, isLoading) { mutableStateOf(false) }
    LaunchedEffect(jdn, isLoading) {
        if (isLoading) {
            // Fast queries should not trade the empty-result flash for a flashing spinner.
            delay(150.milliseconds)
            showProgress = true
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = if (isLoading) loadingHeight else 0.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (isLoading) {
            if (showProgress)
                CircularProgressIndicator(
                    modifier =
                        Modifier
                            .padding(12.dp)
                            .size(24.dp),
                    strokeWidth = 2.dp,
                )
        } else {
            key(jdn) {
                val opacity = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    opacity.animateTo(1f, animationSpec = tween(durationMillis = 300))
                }
                // DayEvents animates title edits. A different day must start fresh, so its rows
                // cannot inherit the previous day's positional AnimatedContent/tooltip state.
                Box(
                    Modifier
                        .onSizeChanged { contentHeight = it.height }
                        .graphicsLayer { alpha = opacity.value },
                ) {
                    if (empty)
                        Text(
                            text = stringResource(Res.string.no_event),
                            textAlign = TextAlign.Center,
                            modifier =
                                Modifier
                                    .padding(vertical = 8.dp, horizontal = 24.dp)
                                    .fillMaxWidth(),
                        )
                    else
                        content(Modifier.padding(top = 6.dp, bottom = 8.dp, start = 24.dp, end = 24.dp))
                }
            }
        }
    }
}

@Composable
fun <T> DayEventList(
    events: List<T>,
    compact: Boolean,
    title: (T) -> String,
    color: @Composable (T) -> Color,
    modifier: Modifier = Modifier,
    animateTitle: (T) -> Boolean = { true },
    content: @Composable (T, String, Color) -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
        events.forEach { event ->
            EventTransition(title(event), color(event), animateTitle(event)) { label, background ->
                content(event, label, background)
            }
        }
    }
}

@Composable
fun ShiftSummary(today: Jdn, day: Jdn, numeral: Numeral, workTitle: (Jdn) -> String?) {
    val title = workTitle(day)
    Column {
        AnimatedVisibility(title != null) {
            AnimatedContent(title.orEmpty(), transitionSpec = appCrossfadeSpec) {
                SelectionContainer {
                    Text(
                        it, Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        }
        val distance = if (title != null) shiftDistance(today, day, numeral, workTitle) else null
        AnimatedVisibility(distance != null) {
            AnimatedContent(distance.orEmpty(), transitionSpec = appCrossfadeSpec) {
                SelectionContainer {
                    Text(
                        it, Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun shiftDistance(today: Jdn, jdn: Jdn, numeral: Numeral, workTitle: (Jdn) -> String?): String? {
    if ((jdn - today) !in 1..365) return null
    val shiftWorksInDaysDistance = (today + 1..jdn).groupBy(workTitle)
    if (shiftWorksInDaysDistance.size < 2 || null in shiftWorksInDaysDistance) return null
    val spacedColon = stringResource(Res.string.spaced_colon)
    val spacedComma = stringResource(Res.string.spaced_comma)
    return stringResource(Res.string.days_distance) + spacedColon +
        shiftWorksInDaysDistance.entries
            .map { [title, days] ->
                pluralStringResource(
                    Res.plurals.days, days.size, numeral.format(days.size),
                ) + " " + title
            }.joinToString(spacedComma)
}
