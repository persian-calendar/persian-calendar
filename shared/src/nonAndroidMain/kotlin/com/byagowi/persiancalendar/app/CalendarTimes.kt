package com.byagowi.persiancalendar.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.Jdn.Companion.dayMillis
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.am
import com.byagowi.persiancalendar.shared.generated.resources.hours
import com.byagowi.persiancalendar.shared.generated.resources.length_of_day
import com.byagowi.persiancalendar.shared.generated.resources.midday_sun_view
import com.byagowi.persiancalendar.shared.generated.resources.minutes
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.shared.generated.resources.n_hours_minutes
import com.byagowi.persiancalendar.shared.generated.resources.pm
import com.byagowi.persiancalendar.shared.generated.resources.remaining_daylight
import com.byagowi.persiancalendar.shared.generated.resources.set_location
import com.byagowi.persiancalendar.shared.generated.resources.settings
import com.byagowi.persiancalendar.shared.generated.resources.sunrise_sun_view
import com.byagowi.persiancalendar.shared.generated.resources.sunset_sun_view
import com.byagowi.persiancalendar.ui.RailDestination
import com.byagowi.persiancalendar.ui.astronomy.AstronomyMode
import com.byagowi.persiancalendar.ui.astronomy.CalendarMoon
import com.byagowi.persiancalendar.ui.astronomy.rememberMoonRenderer
import com.byagowi.persiancalendar.ui.calendar.DaylightGraph
import com.byagowi.persiancalendar.ui.calendar.PrayerTimeGrid
import com.byagowi.persiancalendar.ui.calendar.daylightProgress
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.ExpandArrow
import com.byagowi.persiancalendar.ui.icons.material.filled.settingsIcon
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.sunPosition
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.PrayTimes
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.sqrt

@Composable
internal fun CalendarTimes(state: CalendarState) {
    var expanded by remember { mutableStateOf(getItem("expandedTimes") == "true") }
    fun toggle() {
        expanded = !expanded
        setItem("expandedTimes", expanded.toString())
    }
    fun settings() {
        state.locationSettings = true
        state.navigate(RailDestination.Settings)
    }
    val city = state.cityName
    val times = state.timesAt(state.selected)
    val now = state.now
    val hour = (now / 3_600_000.0 + state.location[2]).mod(24.0)
    val today = state.selected == state.current
    val jafari = state.method.isJafari
    val window = LocalWindowInfo.current.containerDpSize
    val more = stringResource(Res.string.more)
    Box {
        Column(
            Modifier.fillMaxWidth().clickable(onClickLabel = more, onClick = ::toggle).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val time = remember(now, state.selected) {
                Time.fromMillisecondsSince1970(now + (state.selected - state.current) * dayMillis)
            }
            if (today && hour.isFinite() && times.sunrise in 0.0..24.0 && times.sunset in 0.0..24.0 &&
                times.sunrise < times.sunset
            ) {
                Daylight(times, hour, time, state.dark)
            } else CalendarMoon(time, state.location[0] < 0, Modifier.padding(vertical = 15.dp).size(70.dp)
                .clickable { state.navigate(RailDestination.Astronomy) })
            PrayerTimeGrid(
                expanded = expanded,
                times = times,
                isJafari = jafari,
                currentHour = if (today) hour else null,
                landscape = window.width > window.height,
                showAthan = expanded && state.language == "fa",
                nextColor = MaterialTheme.colorScheme.primary,
                format = { prayerTime(it) },
                modifier = Modifier.padding(vertical = 4.dp),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (city != null) Text(city, Modifier.combinedClickable(
                    onClickLabel = more, onClick = ::toggle,
                    onLongClickLabel = stringResource(Res.string.set_location), onLongClick = ::settings,
                ))
                ExpandArrow(expanded, Modifier.size(20.dp), MaterialTheme.colorScheme.primary)
            }
            if (state.method != CalculationMethod.Tehran) {
                Text(
                    stringResource(state.method.titleStringRes),
                    Modifier.combinedClickable(onClick = ::toggle, onLongClick = ::settings),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalContentColor.current.copy(alpha = AppBlendAlpha),
                )
            }
        }
        if (expanded) AppIconButton(settingsIcon, stringResource(Res.string.settings), onClick = ::settings)
    }
}

@Composable
private fun prayerTime(hour: Double): String {
    if (!hour.isFinite()) return "–"
    val total = (hour * 60).toInt().mod(1440)
    val h = total / 60
    val suffix = stringResource(if (h < 12) Res.string.am else Res.string.pm)
    return "${(h + 11) % 12 + 1}:${(total % 60).toString().padStart(2, '0')} $suffix".num()
}

@Composable
private fun durationLabel(duration: Double): String {
    val total = (duration * 60).toInt()
    val h = total / 60
    val m = total % 60
    return when {
        h == 0 -> pluralStringResource(Res.plurals.minutes, m, m.num())
        m == 0 -> pluralStringResource(Res.plurals.hours, h, h.num())
        else -> stringResource(Res.string.n_hours_minutes, h.num(), m.num())
    }
}

@Composable
private fun Daylight(times: PrayTimes, hour: Double, time: Time, dark: Boolean) {
    val sunrise = times.sunrise
    val sunset = times.sunset
    val progress = daylightProgress(hour, sunrise, sunset)
    val rise = stringResource(Res.string.sunrise_sun_view)
    val noon = stringResource(Res.string.midday_sun_view)
    val set = stringResource(Res.string.sunset_sun_view)
    val length = stringResource(Res.string.length_of_day) + ": " + durationLabel(sunset - sunrise)
    val remaining = if (hour in sunrise..sunset) {
        stringResource(Res.string.remaining_daylight) + ": " + durationLabel(sunset - hour)
    } else ""
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp)
    val secondary = LocalContentColor.current.copy(alpha = AppBlendAlpha)
    val line = MaterialTheme.colorScheme.outlineVariant
    val night = if (dark) darkColors.onPrimary else lightColors.onPrimaryContainer
    val day = if (dark) lightColors.primary else Color(0xff96abdf)
    val midday = if (dark) Color(0xff647baf) else lightColors.primaryContainer
    val sun = painterResource(AstronomyMode.SUN.icon)
    val moon = rememberMoonRenderer()
    val phase = remember(time) { eclipticGeoMoon(time).lon - sunPosition(time).elon }
    val fraction = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fraction.animateTo(1f, spring(stiffness = Spring.StiffnessVeryLow, visibilityThreshold = .00001f))
    }
    Spacer(Modifier.fillMaxWidth().height(100.dp).semantics {
        contentDescription = "$length\n$remaining".trim()
    }.drawWithCache {
        val width = size.width
        val height = size.height
        val rtl = layoutDirection == LayoutDirection.Rtl
        fun x(value: Float) = width * if (rtl) 1f - value else value
        val graph = DaylightGraph(width, height, day, midday, night, line)
        val radius = sqrt(width * height * .002f)
        onDrawBehind {
            val value = fraction.value * progress
            val center = graph.draw(this, value)
            if (value in .17f..0.83f) {
                val tint = lerp(Color(0xfffff9c4), Color(0xffff9100), value)
                rotate(fraction.value * if (rtl) -900f else 900f, center) {
                    translate(center.x - radius, center.y - radius) {
                        with(sun) { draw(Size(radius * 2, radius * 2), colorFilter = ColorFilter.tint(tint)) }
                    }
                }
            } else moon.draw(this, phase, center, radius)

            fun label(text: String, at: Float, baseline: Float, color: Color) {
                val layout = measurer.measure(text, style)
                drawText(layout, color = color, topLeft = Offset(x(at) - layout.size.width / 2f, height * baseline - layout.firstBaseline))
            }
            label(rise, .17f, .2f, Color(0xffff9800))
            label(set, .83f, .2f, Color(0xfff22424))
            label(noon, .5f, .94f, Color(0xffffc107))
            label(length, .3f, .94f, secondary)
            if (remaining.isNotEmpty()) label(remaining, .7f, .94f, secondary)
        }
    })
}
