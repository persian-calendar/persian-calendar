package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.horoscope
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.planetary_hours
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class SkyAction(val title: StringResource) {
    DatePicker(Res.string.select_date),
    Map(Res.string.map),
    Horoscope(Res.string.horoscope),
    YearHoroscope(Res.string.horoscope),
    PlanetaryHours(Res.string.planetary_hours),
    MoonInScorpio(Res.string.moon_in_scorpio),
}

@Composable
fun AstronomyMenuItems(
    hasLocation: Boolean,
    separator: String,
    onSelect: (SkyAction) -> Unit,
) {
    SkyAction.entries.forEach { action ->
        if (action == SkyAction.PlanetaryHours && !hasLocation) return@forEach
        val title = stringResource(action.title)
        val label =
            if (action == SkyAction.YearHoroscope) {
                title + separator + stringResource(Res.string.year)
            } else {
                title
            }
        AppDropdownMenuItem({ Text(label) }) { onSelect(action) }
    }
}
