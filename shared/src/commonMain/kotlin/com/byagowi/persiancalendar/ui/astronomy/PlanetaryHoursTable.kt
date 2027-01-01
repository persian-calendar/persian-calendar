package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.ui.icons.material.filled.brightness7Icon
import com.byagowi.persiancalendar.ui.icons.material.filled.nightlightRoundIcon
import com.byagowi.persiancalendar.utils.symbol
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.cosinekitty.astronomy.Body
import io.github.persiancalendar.praytimes.PrayTimes
import org.jetbrains.compose.resources.stringResource

private fun chaldeanIndexFromJdn(jdn: Jdn): Int {
    // Just note how similar they are…
    val ruledBy =
        when (jdn.weekDay) {
            WeekDay.SATURDAY -> Body.Saturn
            WeekDay.SUNDAY -> Body.Sun
            WeekDay.MONDAY -> Body.Moon
            WeekDay.TUESDAY -> Body.Mars
            WeekDay.WEDNESDAY -> Body.Mercury
            WeekDay.THURSDAY -> Body.Jupiter
            WeekDay.FRIDAY -> Body.Venus
        }
    return chaldeanOrder.indexOfFirst { it.body == ruledBy }
}

data class PlanetaryHourRow(
    val planet: Planet,
    val isDay: Boolean,
    val from: Double,
    val to: Double,
    val upcoming: Boolean,
)

fun planetaryHours(
    day: Jdn,
    hour: Double,
    isToday: Boolean,
    times: (Jdn) -> PrayTimes,
): List<PlanetaryHourRow> {
    val today = times(day)
    val beforeSunrise = hour < today.sunrise
    val startDay = if (beforeSunrise) day - 1 else day
    val start = if (beforeSunrise) times(startDay) else today
    val end = if (beforeSunrise) today else times(day + 1)
    val bounds = listOf(start.sunrise, start.sunset, end.sunrise + 24)
    if (bounds.any { !it.isFinite() }) return emptyList()
    val index = chaldeanIndexFromJdn(startDay)
    val now = if (beforeSunrise) hour + 24 else hour
    return List(24) { i ->
        val half = i / 12
        val step = (bounds[half + 1] - bounds[half]) / 12
        val from = bounds[half] + step * (i % 12)
        val to = if (i % 12 == 11) bounds[half + 1] else bounds[half] + step * (i % 12 + 1)
        PlanetaryHourRow(
            chaldeanOrder[(index + i) % chaldeanOrder.size], i < 12,
            from.mod(24.0), to.mod(24.0), isToday && now >= from && now < to,
        )
    }
}

@Composable
fun PlanetaryHoursTable(rows: List<PlanetaryHourRow>, format: (Double) -> String) {
    rows.forEach { row ->
        HorizontalDivider()
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .then(
                    if (row.upcoming)
                        Modifier.background(
                            MaterialTheme.colorScheme.surfaceContainerLowest,
                            MaterialTheme.shapes.medium,
                        )
                    else
                        Modifier,
                ).padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            AutoSizedText(
                text = format(row.from) + " - " + format(row.to),
                modifier = Modifier.weight(2f),
            )
            Icon(
                imageVector = if (row.isDay) brightness7Icon else nightlightRoundIcon,
                contentDescription = null,
            )
            AutoSizedText(
                text = stringResource(row.planet.body.titleStringRes) + " " + row.planet.body.symbol,
                modifier = Modifier.weight(1f),
            )
            AutoSizedText(
                text = stringResource(row.planet.stringRes),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AutoSizedText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        SelectionContainer {
            Text(
                text = text,
                style = LocalTextStyle.current,
                maxLines = 1,
                softWrap = false,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = 9.sp,
                        maxFontSize = MaterialTheme.typography.bodyMedium.fontSize,
                    ),
            )
        }
    }
}
