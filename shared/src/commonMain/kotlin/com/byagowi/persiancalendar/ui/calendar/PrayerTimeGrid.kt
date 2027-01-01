package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.entities.hourOf
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.shared.generated.resources.prayer_athan
import com.byagowi.persiancalendar.shared.generated.resources.set_location
import com.byagowi.persiancalendar.shared.generated.resources.settings
import com.byagowi.persiancalendar.ui.common.ExpandArrow
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.ui.utils.ItemWidth
import com.byagowi.persiancalendar.utils.nextPrayerToday
import io.github.persiancalendar.praytimes.PrayTimes
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrayerTimesPanel(
    expanded: Boolean,
    city: String?,
    methodLabel: String?,
    toggle: () -> Unit,
    openSettings: () -> Unit,
    overview: @Composable () -> Unit,
    times: @Composable () -> Unit,
) {
    val more = stringResource(Res.string.more)
    Column(
        Modifier.fillMaxWidth().clickable(onClickLabel = more, onClick = toggle).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        overview()
        Spacer(Modifier.height(4.dp))
        times()
        Spacer(Modifier.height(4.dp))
        fun Modifier.locationActions(label: String) = combinedClickable(
            indication = null,
            interactionSource = null,
            onClickLabel = more,
            onClick = toggle,
            onLongClickLabel = label,
            onLongClick = openSettings,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (city != null) Text(
                text = city,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.locationActions(stringResource(Res.string.set_location)),
            )
            ExpandArrow(
                modifier = Modifier.size(with(LocalDensity.current) { 20.sp.toDp() }),
                isExpanded = expanded,
                tint = animateColor(MaterialTheme.colorScheme.primary).value,
            )
        }
        if (methodLabel != null) Text(
            text = methodLabel,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.alpha(AppBlendAlpha).locationActions(stringResource(Res.string.settings)),
        )
    }
}

@Composable
fun PrayerTimeGrid(
    expanded: Boolean,
    times: PrayTimes,
    isJafari: Boolean,
    currentHour: Double?,
    landscape: Boolean,
    showAthan: Boolean,
    nextColor: Color,
    format: @Composable (Double) -> String,
    modifier: Modifier = Modifier,
    itemModifier: @Composable AnimatedContentScope.(PrayTime) -> Modifier = { Modifier },
) {
    AnimatedContent(targetState = expanded, modifier = modifier) { showAll ->
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            maxItemsInEachRow = if (landscape) Int.MAX_VALUE else 3,
        ) {
            val visible = PrayTime.allTimes(isJafari).filter { showAll || it.isAlwaysShown(isJafari) }
            val next = currentHour?.let { times.nextPrayerToday(visible, it) }
            val highlight by animateColor(nextColor)
            visible.forEach { prayer ->
                Column(
                    modifier = Modifier.padding(horizontal = 2.dp).defaultMinSize(minWidth = ItemWidth.dp)
                        .then(itemModifier(this@AnimatedContent, prayer)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val color by animateColor(if (prayer == next) highlight else LocalContentColor.current)
                    val name = stringResource(prayer.stringRes)
                    val label = if (showAthan && prayer.isAthan) stringResource(Res.string.prayer_athan, name) else name
                    AnimatedContent(label, transitionSpec = appCrossfadeSpec) { Text(it, color = color) }
                    AnimatedContent(format(times.hourOf(prayer)), transitionSpec = appCrossfadeSpec) {
                        Text(it, color = color.copy(alpha = AppBlendAlpha))
                    }
                }
            }
        }
    }
}
