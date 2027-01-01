package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.entities.hourOf
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.prayer_athan
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.ui.utils.ItemWidth
import com.byagowi.persiancalendar.utils.nextPrayerToday
import io.github.persiancalendar.praytimes.PrayTimes
import org.jetbrains.compose.resources.stringResource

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
