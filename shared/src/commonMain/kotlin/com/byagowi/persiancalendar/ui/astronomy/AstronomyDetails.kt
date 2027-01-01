package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_TIME_BAR
import com.byagowi.persiancalendar.entities.Season
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.moon
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.sun
import com.byagowi.persiancalendar.ui.common.screenElement
import com.byagowi.persiancalendar.utils.eclipseTypeTitleRes
import io.github.cosinekitty.astronomy.EclipseKind
import io.github.cosinekitty.astronomy.Time
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.PersianDate
import io.github.persiancalendar.equinox.Equinox
import org.jetbrains.compose.resources.stringResource

fun seasonInstants(persianYear: Int) =
    (1..4).map { quarter ->
        val year = CivilDate(PersianDate(persianYear, quarter * 3, 29)).year
        Equinox.entries[quarter % 4] of year
    }

@Composable
fun AstronomyDetails(
    astronomyState: AstronomyState,
    mode: AstronomyMode,
    isTropical: Boolean,
    eclipses: List<Triple<Boolean, EclipseKind, Time>>,
    formatEclipse: (Long) -> String,
    yearName: String,
    equinoxes: List<Pair<Long, String>?>,
    southernHemisphere: Boolean,
    spacedColon: String,
    spacedComma: String,
    onSeason: (Long) -> Unit,
    modifier: Modifier = Modifier,
    grayscale: Boolean = false,
) {
    val sunZodiac =
        if (isTropical)
            Zodiac.fromTropical(astronomyState.sun.elon)
        else
            Zodiac.fromIau(astronomyState.sun.elon)
    val moonZodiac =
        if (isTropical)
            Zodiac.fromTropical(astronomyState.moon.lon)
        else
            Zodiac.fromIau(astronomyState.moon.lon)

    Column(modifier) {
        eclipses.forEach { [isSolar, kind, peak] ->
            val type = stringResource(eclipseTypeTitleRes(isSolar, kind))
            AstronomyLine(stringResource(Res.string.next_x, type) + spacedColon + formatEclipse(peak.toMillisecondsSince1970()))
        }
        AstronomyLine(yearName)
        Seasons(equinoxes, southernHemisphere, spacedComma, grayscale, onSeason)
        AnimatedVisibility(visible = mode == AstronomyMode.EARTH) {
            Row(Modifier.padding(top = 8.dp)) {
                listOf(
                    // ☉☀️
                    Triple(sunZodiac, Res.string.sun, Color(0xcceaaa00)),
                    // ☽it.moonPhaseEmoji
                    Triple(moonZodiac, Res.string.moon, Color(0xcc606060)),
                ).forEach { [zodiac, titleRes, color] ->
                    Box(Modifier.weight(1f)) {
                        val title = stringResource(titleRes)
                        val value = stringResource(zodiac.titleRes)
                        AstronomyCell(
                            modifier =
                                Modifier
                                    .semantics(mergeDescendants = true) {
                                        this.contentDescription = title + spacedColon + value
                                    }.clearAndSetSemantics {}
                                    .align(Alignment.Center),
                            color = if (grayscale) Color(0xCC808080) else color,
                            title = title,
                            value = zodiac.symbol + " " + value,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Seasons(
    equinoxes: List<Pair<Long, String>?>,
    southernHemisphere: Boolean,
    spacedComma: String,
    grayscale: Boolean,
    onSeason: (Long) -> Unit,
) {
    val seasonsOrder =
        remember(southernHemisphere) {
            if (southernHemisphere) {
                listOf(Season.WINTER, Season.SPRING, Season.SUMMER, Season.AUTUMN)
            } else {
                listOf(Season.SUMMER, Season.AUTUMN, Season.WINTER, Season.SPRING)
            }
        }
    repeat(2) { row ->
        Row(Modifier.padding(top = 8.dp)) {
            repeat(2) { cell ->
                Box(Modifier.weight(1f)) {
                    val title = stringResource(seasonsOrder[cell + row * 2].nameStringRes)
                    val [time, formattedTime] = equinoxes[cell + row * 2] ?: return@Box
                    AstronomyCell(
                        modifier =
                            Modifier
                                .clip(MaterialTheme.shapes.small)
                                .semantics(true) {
                                    this.contentDescription = title + spacedComma + formattedTime
                                }.clickable(onClickLabel = stringResource(Res.string.select_date)) {
                                    onSeason(time)
                                }.clearAndSetSemantics {},
                        color = if (grayscale) Color(0xCC808080) else seasonsOrder[cell + row * 2].color,
                        title = title,
                        value = formattedTime,
                    )
                }
            }
        }
    }
}

@Composable
fun AstronomyTimeBar(
    time: MutableLongState,
    label: String,
    modifier: Modifier = Modifier,
    labelModifier: Modifier = Modifier,
    arrow: @Composable (previous: Boolean) -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            text = label,
            textAlign = TextAlign.Center,
            modifier = labelModifier.screenElement(SHARED_CONTENT_KEY_TIME_BAR),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            arrow(true)
            AstronomyTimeSlider(time)
            arrow(false)
        }
    }
}
