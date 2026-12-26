package com.byagowi.persiancalendar.web

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.generated.citiesStore
import com.byagowi.persiancalendar.shared.generated.resources.*
import com.byagowi.persiancalendar.ui.astronomy.*
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.OverflowMenu
import com.byagowi.persiancalendar.ui.icons.material.filled.*
import com.byagowi.persiancalendar.web.resources.abjad
import com.byagowi.persiancalendar.web.resources.entry
import com.byagowi.persiancalendar.web.resources.exit_time
import com.byagowi.persiancalendar.web.resources.no_sun
import io.github.cosinekitty.astronomy.*
import io.github.persiancalendar.calendar.PersianDate
import io.github.persiancalendar.praytimes.Coordinates
import org.jetbrains.compose.resources.stringResource
import kotlin.math.*
import com.byagowi.persiancalendar.web.resources.Res as WebRes

@Composable
fun AstronomyActions(state: CalendarState) {
    if (state.astronomyMode == AstronomyMode.EARTH) {
        Text(stringResource(Res.string.tropical), Modifier.padding(horizontal = 8.dp))
        Switch(state.tropical, { state.tropical = it })
    }
    OverflowMenu { close ->
        AstronomyMenuItems(state.savedLocation != null, spacedComma) { action ->
            close()
            when (action) {
                SkyAction.DatePicker -> state.picking = true
                SkyAction.Map -> state.openPage("map")
                else -> state.astronomyAction = action
            }
        }
    }
}

@Composable
fun CalendarZodiac(state: CalendarState) {
    val date = state.selected.toPersianDate()
    val sign = Zodiac.fromPersianCalendar(date)
    val inScorpio = remember(state.selected, state.location, state.scorpio) {
        val noon = (state.selected.value - epoch) * dayMillis + ((12 - state.location[2]) * 3600000).toLong()
        state.scorpio && eclipticGeoMoon(Time.fromMillisecondsSince1970(noon)).lon in Zodiac.scorpioRange
    }
    val isPersian = state.language == "fa"
    val animal = ChineseZodiac.fromPersianCalendar(date).format(false, isPersian, isPersian)
    Text(sign.symbol + " " + sign.shortTitle + spacedComma + animal)
    if (inScorpio) Text(stringResource(Res.string.moon_in_scorpio))
}

@Composable
fun SkyDialog(action: SkyAction, state: CalendarState, millis: Long, offset: Long, dismiss: () -> Unit) {
    val day = state.selected
    val time = Time.fromMillisecondsSince1970(millis)
    val local = millis + offset
    val (lat, lon) = state.location
    Dialog(dismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.padding(12.dp).widthIn(max = 600.dp),
            shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val yearly = action == SkyAction.YearHoroscope || action == SkyAction.MoonInScorpio
                val initial = if (action == SkyAction.MoonInScorpio) (day on state.mainCalendar).year else day.toPersianDate().year
                var year by remember { mutableIntStateOf(initial) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(action.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (yearly) {
                        AppIconButton(keyboardArrowRightIcon, stringResource(Res.string.previous_x, stringResource(Res.string.year))) { year-- }
                        TextButton({ year = initial }) { Text(year.num()) }
                        AppIconButton(keyboardArrowLeftIcon, stringResource(Res.string.next_x, stringResource(Res.string.year))) { year++ }
                    }
                    TextButton(dismiss) { Text(stringResource(Res.string.close)) }
                }
                Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!yearly) Text(local.labelWithTime(), Modifier.padding(bottom = 8.dp))
                    when (action) {
                        SkyAction.Horoscope -> {
                            PlanetDistances(time, numeral, state.rtl)
                            if (state.savedLocation != null && abs(lat) <= 66) {
                                HorizontalDivider()
                                Chart(time, Coordinates(lat, lon, 0.0), false)
                            }
                        }
                        SkyAction.YearHoroscope -> YearChart(year, state.language)
                        SkyAction.MoonInScorpio -> Scorpio(state, year, offset)
                        SkyAction.PlanetaryHours -> {
                            val rows = planetaryHours(day, local.mod(dayMillis) / 3600000.0,
                                day == state.current, state::timesAt)
                            if (rows.isEmpty()) Text(stringResource(WebRes.string.no_sun))
                            PlanetaryHoursTable(rows, ::hourLabel)
                        }
                        SkyAction.DatePicker, SkyAction.Map -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun Chart(time: Time, coordinates: Coordinates, abjad: Boolean) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth.coerceAtLeast(420.dp)
        val font = (width.value / 44).coerceIn(10f, 14f)
        ProvideTextStyle(LocalTextStyle.current.copy(fontSize = font.sp, lineHeight = (font * 1.3f).sp)) {
            Box(Modifier.horizontalScroll(rememberScrollState())) {
                AscendantZodiac(numeral, time, coordinates, abjad, Modifier.width(width))
            }
        }
    }
}

@Composable
private fun YearChart(year: Int, language: String) {
    val date = PersianDate(year, 1, 1)
    val equinox = remember(year) { seasons(Jdn(date).toCivilDate().year).marchEquinox }
    var abjad by remember { mutableStateOf(false) }
    Text(ChineseZodiac.fromPersianCalendar(date).formatForHoroscope(language == "fa"))
    Text(citiesStore.getValue("TEHRAN").localizedName(language) + spacedComma + (equinox.toMillisecondsSince1970() + 12600000L).labelWithTime(true))
    FilterChip(abjad, { abjad = !abjad }, label = { Text(stringResource(WebRes.string.abjad)) })
    Chart(equinox, Coordinates(35.6892, 51.389, 0.0), abjad)
}

@Composable
private fun Scorpio(state: CalendarState, year: Int, offset: Long) {
    var sign by remember { mutableStateOf(true) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(sign, { sign = true }, label = { Text(stringResource(Res.string.zodiac_sign)) })
        FilterChip(!sign, { sign = false }, label = { Text(stringResource(Res.string.constellation)) })
    }
    val intervals = remember(year, sign, offset, state.mainCalendar) {
        val (start, end) = if (sign) Zodiac.SCORPIO.tropicalRange else Zodiac.SCORPIO.iauRange
        fun newYear(y: Int) = Time.fromMillisecondsSince1970((Jdn(state.mainCalendar, y, 1, 1).value - epoch) * dayMillis - offset)
        val first = newYear(year)
        val last = newYear(year + 1)
        fun crossing(t: Time, degrees: Double, days: Double) = search(t, t.addDays(days), 1.0) {
            (eclipticGeoMoon(it).lon - degrees + 180).mod(360.0) - 180
        }
        buildList {
            var t = first.addDays(-4.0)
            while (t.ut < last.ut) {
                val entry = crossing(t, start, 1.0)
                if (entry != null && entry.ut < last.ut) {
                    val exit = crossing(entry, end, 4.0)
                    if (exit != null && exit.ut >= first.ut) add(entry to exit)
                }
                t = t.addDays(1.0)
            }
        }
    }
    Row(Modifier.fillMaxWidth()) {
        Text(stringResource(WebRes.string.entry), Modifier.weight(1f))
        Text(stringResource(WebRes.string.exit_time), Modifier.weight(1f))
    }
    intervals.forEach { (entry, exit) ->
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            listOf(entry, exit).forEach {
                Text((it.toMillisecondsSince1970() + offset).labelWithTime(calendar = state.mainCalendar), Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
