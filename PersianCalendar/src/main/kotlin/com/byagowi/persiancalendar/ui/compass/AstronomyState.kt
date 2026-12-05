package com.byagowi.persiancalendar.ui.compass

import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.utils.sunlitSideMoonTiltAngle
import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Refraction
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.equator
import io.github.cosinekitty.astronomy.horizon
import io.github.cosinekitty.astronomy.sunPosition
import java.util.GregorianCalendar

class AstronomyState(
    observer: Observer,
    date: GregorianCalendar,
    visiblePlanets: Map<Body, String>,
) {
    private val time = Time.fromMillisecondsSince1970(date.time.time)
    val sunProgress = (Clock(date).value / 24).toFloat()
    val sun = sunPosition(time)
    val moon = eclipticGeoMoon(time)
    private val sunEquator =
        equator(Body.Sun, time, observer, EquatorEpoch.OfDate, Aberration.Corrected)
    val sunHorizon = horizon(time, observer, sunEquator.ra, sunEquator.dec, Refraction.Normal)
    private val moonEquator =
        equator(Body.Moon, time, observer, EquatorEpoch.OfDate, Aberration.Corrected)
    val moonHorizon = horizon(time, observer, moonEquator.ra, moonEquator.dec, Refraction.Normal)
    val isNight get() = sunHorizon.altitude <= -10
    val isMoonGone get() = moonHorizon.altitude <= -5
    val planets = visiblePlanets.mapNotNull { (body, title) ->
        val equator = equator(body, time, observer, EquatorEpoch.OfDate, Aberration.Corrected)
        val horizon = horizon(time, observer, equator.ra, equator.dec, Refraction.Normal)
        if (horizon.altitude <= -5) null else title to horizon
    }
    val moonTiltAngle = sunlitSideMoonTiltAngle(time, observer).toFloat()
}
