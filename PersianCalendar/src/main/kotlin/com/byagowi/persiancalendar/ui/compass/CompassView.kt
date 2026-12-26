package com.byagowi.persiancalendar.ui.compass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.showQibla
import com.byagowi.persiancalendar.global.showTrueNorth
import com.byagowi.persiancalendar.ui.calendar.detectZoom
import com.byagowi.persiancalendar.utils.toObserver
import java.util.GregorianCalendar

@Composable
fun Compass(
    declination: Float,
    qiblaHeading: EarthPosition.EarthHeading?,
    time: GregorianCalendar,
    angle: FloatState,
    modifier: Modifier = Modifier,
) {
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    CompassCanvas(
        angle = { angle.floatValue },
        declination = declination,
        trueNorth = showTrueNorth,
        qibla = qiblaHeading.takeIf { showQibla },
        observer = coordinates?.toObserver(),
        timeInMillis = time.timeInMillis,
        sunProgress = (Clock(time).value / 24).toFloat(),
        numeral = numeral,
        kaaba = painterResource(R.drawable.kaaba),
        zoom = zoom,
        modifier = modifier.detectZoom { zoom = (zoom * it).coerceIn(1f, 2f) },
    )
}
