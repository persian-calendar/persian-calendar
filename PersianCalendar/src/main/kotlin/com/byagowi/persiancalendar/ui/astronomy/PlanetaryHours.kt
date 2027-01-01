package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.utils.calculatePrayTimes
import com.byagowi.persiancalendar.utils.formatDate
import com.byagowi.persiancalendar.utils.toCivilDate
import io.github.persiancalendar.praytimes.Coordinates
import java.util.GregorianCalendar

@Composable
fun PlanetaryHoursDialog(
    coordinates: Coordinates,
    modifier: Modifier = Modifier,
    now: Long = System.currentTimeMillis(),
    isToday: Boolean = true,
    onDismissRequest: () -> Unit,
) {
    val calendarText = LocalCalendarText.current
    val mainCalendar = LocalCalendars.current.mainCalendar
    val settings = LocalContext.current.appSettings.prayerSettings
    val cityName = LocalContext.current.appSettings.location.cityName
    val date = GregorianCalendar().also { it.timeInMillis = now }
    val day = Jdn(date.toCivilDate())
    val rows =
        planetaryHours(day, Clock(date).value, isToday) { target ->
            // Use the selected time of day for the zone offset on DST transition days.
            coordinates.calculatePrayTimes(
                settings,
                GregorianCalendar().apply {
                    timeInMillis = now
                    add(GregorianCalendar.DAY_OF_MONTH, target - day)
                }
            )
        }
    PlanetaryHoursContent(
        calendarText.formatDate(day on mainCalendar) + cityName?.let { spacedComma + it }.orEmpty(),
        rows, { Clock(it).toFormattedString(calendarText) }, modifier, onDismissRequest = onDismissRequest,
    )
}
