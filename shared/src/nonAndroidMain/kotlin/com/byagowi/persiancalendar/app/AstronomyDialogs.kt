package com.byagowi.persiancalendar.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Jdn.Companion.dayMillis
import com.byagowi.persiancalendar.generated.citiesStore
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.entry
import com.byagowi.persiancalendar.shared.generated.resources.exit_time
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.no_sun
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac
import com.byagowi.persiancalendar.ui.astronomy.HoroscopeContent
import com.byagowi.persiancalendar.ui.astronomy.HoroscopeLocation
import com.byagowi.persiancalendar.ui.astronomy.PlanetaryHoursContent
import com.byagowi.persiancalendar.ui.astronomy.ScorpioDialog
import com.byagowi.persiancalendar.ui.astronomy.SkyAction
import com.byagowi.persiancalendar.ui.astronomy.YearHoroscopeContent
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import com.byagowi.persiancalendar.ui.astronomy.planetaryHours
import com.byagowi.persiancalendar.ui.astronomy.scorpioEntries
import com.byagowi.persiancalendar.ui.common.AutoSizedBodyText
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.search
import io.github.persiancalendar.praytimes.Coordinates
import org.jetbrains.compose.resources.stringResource

@Composable
fun ColumnScope.CalendarZodiac(state: CalendarState, expanded: Boolean) {
    val date = state.selected.toPersianDate()
    val sign = Zodiac.fromPersianCalendar(date)
    val inScorpio =
        remember(state.selected, state.location, state.scorpio) {
            val noon = state.selected.utcStart() + ((12 - state.location[2]) * 3600000).toLong()
            state.scorpio && eclipticGeoMoon(Time.fromMillisecondsSince1970(noon)).lon in Zodiac.scorpioRange
        }
    val isPersian = state.language == "fa"
    val animal = ChineseZodiac.fromPersianCalendar(date).format(false, isPersian, isPersian)
    AnimatedVisibility(inScorpio) {
        AutoSizedBodyText(stringResource(Res.string.moon_in_scorpio))
    }
    AnimatedVisibility(expanded && state.zodiac) {
        AutoSizedBodyText(sign.symbol + " " + sign.shortTitle + spacedComma + animal)
    }
}

@Composable
fun SkyDialog(action: SkyAction, state: CalendarState, millis: Long, offset: Long, dismiss: () -> Unit) {
    val day = state.selected
    if (action == SkyAction.MoonInScorpio) {
        val calendar = state.mainCalendar

        fun midnight(date: Jdn) = Time.fromMillisecondsSince1970(date.utcStart() - offset)
        ScorpioDialog(
            (day on calendar).year, numeral, spacedComma,
            stringResource(Res.string.entry), stringResource(Res.string.exit_time),
            loadEntries = { year, range, upcoming ->
                scorpioEntries(
                    year, range, upcoming, state.current, calendar,
                    longitude = { eclipticGeoMoon(midnight(it)).lon },
                    crossing = { date, target ->
                        val start = midnight(date)
                        search(start, start.addDays(1.0), 1.0) {
                            (eclipticGeoMoon(it).lon - target + 180).mod(360.0) - 180
                        }?.let { (it.toMillisecondsSince1970() + offset).timeLabel() }
                    },
                    date = { it.label(calendar) },
                )
            },
            onDismissRequest = dismiss,
        )
        return
    }
    val time = Time.fromMillisecondsSince1970(millis)
    val local = millis + offset
    val (lat, lon) = state.location
    val city = state.cityName?.let { spacedComma + it }.orEmpty()
    when (action) {
        SkyAction.Horoscope -> {
            HoroscopeContent(
                time, numeral, state.rtl, state.savedLocation?.let { Coordinates(lat, lon, 0.0) },
                local.labelWithTime() + city, onDismissRequest = dismiss,
            )
        }
        SkyAction.YearHoroscope -> {
            val location =
                HoroscopeLocation(
                    Coordinates(35.68, 51.42, 0.0), citiesStore.getValue("TEHRAN").localizedName(state.language),
                    formatDate = { (it + 12600000L).labelWithTime(true, state.mainCalendar) },
                    otherDates = {
                        val date = Jdn.fromUtcMillis(it + 12600000L)
                        state.calendarOrder.drop(1).joinToString(spacedComma) { type -> date.label(type) }
                    },
                )
            YearHoroscopeContent(
                day.toPersianDate().year, location, numeral, state.rtl, state.language == "fa",
                state.mainCalendar == Calendar.SHAMSI || state.language == "fa", spacedComma,
                isTalkBackEnabled = false, onDismissRequest = dismiss,
            )
        }
        SkyAction.PlanetaryHours -> {
            PlanetaryHoursContent(
                day.label(state.mainCalendar) + city,
                planetaryHours(day, local.mod(dayMillis) / 3600000.0, day == state.current, state::timesAt),
                ::hourLabel, emptyMessage = stringResource(Res.string.no_sun), onDismissRequest = dismiss,
            )
        }
        SkyAction.MoonInScorpio, SkyAction.DatePicker, SkyAction.Map -> {}
    }
}
