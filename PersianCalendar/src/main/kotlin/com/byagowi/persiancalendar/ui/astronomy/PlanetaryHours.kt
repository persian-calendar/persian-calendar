package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.cityName
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.ui.common.AppDialog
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
    AppDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        val date = GregorianCalendar().also { it.timeInMillis = now }
        val day = Jdn(date.toCivilDate())
        Text(
            formatDate(day on mainCalendar) + cityName?.let { spacedComma + it }.orEmpty(),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
        )
        val rows = planetaryHours(day, Clock(date).value, isToday) { target ->
            // Use the selected time of day for the zone offset on DST transition days.
            coordinates.calculatePrayTimes(GregorianCalendar().apply {
                timeInMillis = now
                add(GregorianCalendar.DAY_OF_MONTH, target - day)
            })
        }
        PlanetaryHoursTable(rows) { Clock(it).toFormattedString() }
    }
}
