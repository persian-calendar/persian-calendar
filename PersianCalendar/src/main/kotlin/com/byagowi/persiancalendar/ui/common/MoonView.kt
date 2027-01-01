package com.byagowi.persiancalendar.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.ui.astronomy.CalendarMoon
import com.byagowi.persiancalendar.utils.isSouthernHemisphere
import io.github.cosinekitty.astronomy.Time

@Composable
fun MoonView(jdn: Jdn, modifier: Modifier = Modifier) {
    val coordinates = LocalContext.current.appSettings.location.coordinates
    val time = remember(jdn) { Time.fromMillisecondsSince1970(jdn.toGregorianCalendar().timeInMillis) }
    CalendarMoon(time, coordinates?.isSouthernHemisphere == true, modifier)
}
