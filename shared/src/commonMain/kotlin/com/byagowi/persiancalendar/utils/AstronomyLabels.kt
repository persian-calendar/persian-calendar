package com.byagowi.persiancalendar.utils

import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.earth
import com.byagowi.persiancalendar.shared.generated.resources.eclipse_annular_solar
import com.byagowi.persiancalendar.shared.generated.resources.eclipse_partial_lunar
import com.byagowi.persiancalendar.shared.generated.resources.eclipse_partial_solar
import com.byagowi.persiancalendar.shared.generated.resources.eclipse_penumbral_lunar
import com.byagowi.persiancalendar.shared.generated.resources.eclipse_total_lunar
import com.byagowi.persiancalendar.shared.generated.resources.eclipse_total_solar
import com.byagowi.persiancalendar.shared.generated.resources.empty
import com.byagowi.persiancalendar.shared.generated.resources.jupiter
import com.byagowi.persiancalendar.shared.generated.resources.mars
import com.byagowi.persiancalendar.shared.generated.resources.mercury
import com.byagowi.persiancalendar.shared.generated.resources.moon
import com.byagowi.persiancalendar.shared.generated.resources.neptune
import com.byagowi.persiancalendar.shared.generated.resources.pluto
import com.byagowi.persiancalendar.shared.generated.resources.saturn
import com.byagowi.persiancalendar.shared.generated.resources.sun
import com.byagowi.persiancalendar.shared.generated.resources.uranus
import com.byagowi.persiancalendar.shared.generated.resources.venus
import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.EclipseKind
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Refraction
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.equator
import io.github.cosinekitty.astronomy.horizon
import io.github.cosinekitty.astronomy.rotationEqdHor
import io.github.cosinekitty.astronomy.searchGlobalSolarEclipse
import io.github.cosinekitty.astronomy.searchLocalSolarEclipse
import io.github.cosinekitty.astronomy.searchLunarEclipse
import org.jetbrains.compose.resources.StringResource
import kotlin.math.PI
import kotlin.math.atan2

// EclipseKind.Penumbral is lunar-only and Annular is solar-only, and hybrid solar
// eclipses are reported by the library as annular or total. The two remaining
// combinations are therefore impossible; assert them in debug and fall back to
// an empty label in release instead of a null/crash if that contract is broken.
fun eclipseTypeTitleRes(isSolar: Boolean, kind: EclipseKind): StringResource =
    when {
        isSolar -> {
            when (kind) {
                EclipseKind.Annular -> Res.string.eclipse_annular_solar
                EclipseKind.Partial -> Res.string.eclipse_partial_solar
                EclipseKind.Total -> Res.string.eclipse_total_solar
                EclipseKind.Penumbral -> null.debugAssertNotNull ?: Res.string.empty
            }
        }

        else -> {
            when (kind) {
                EclipseKind.Partial -> Res.string.eclipse_partial_lunar
                EclipseKind.Penumbral -> Res.string.eclipse_penumbral_lunar
                EclipseKind.Total -> Res.string.eclipse_total_lunar
                EclipseKind.Annular -> null.debugAssertNotNull ?: Res.string.empty
            }
        }
    }

val Body.titleStringRes
    get(): StringResource =
        when (this) {
            Body.Mercury -> Res.string.mercury
            Body.Venus -> Res.string.venus
            Body.Earth -> Res.string.earth
            Body.Mars -> Res.string.mars
            Body.Jupiter -> Res.string.jupiter
            Body.Saturn -> Res.string.saturn
            Body.Uranus -> Res.string.uranus
            Body.Neptune -> Res.string.neptune
            Body.Pluto -> Res.string.pluto
            Body.Sun -> Res.string.sun
            Body.Moon -> Res.string.moon
            else -> Res.string.empty
        }

val Body.symbol
    get() =
        when (this) {
            Body.Sun -> "☉"
            Body.Earth -> "🜨"
            Body.Moon -> "☽"
            Body.Mars -> "♂"
            Body.Mercury -> "☿"
            Body.Jupiter -> "♃"
            Body.Venus -> "♀"
            Body.Saturn -> "♄"
            Body.Uranus -> "⛢"
            Body.Neptune -> "♆"
            Body.Pluto -> "♇"
            else -> ""
        }

fun upcomingEclipses(time: Time, observer: Observer?) =
    listOf(
        if (observer != null)
            searchLocalSolarEclipse(time, observer).run {
                Triple(true, kind, peak.time)
            }
        else
            searchGlobalSolarEclipse(time).run {
                Triple(true, kind, peak)
            },
        searchLunarEclipse(time).run {
            Triple(false, kind, peak)
        },
    ).sortedBy { [_, _, peak] -> peak }

// https://github.com/cosinekitty/astronomy/blob/0547aaf/demo/csharp/camera/camera.cs#L98
fun sunlitSideMoonTiltAngle(time: Time, observer: Observer): Double {
    val moonEquator = equator(Body.Moon, time, observer, EquatorEpoch.OfDate, Aberration.None)
    val sunEquator = equator(Body.Sun, time, observer, EquatorEpoch.OfDate, Aberration.None)
    val moonHorizontal = horizon(time, observer, moonEquator.ra, moonEquator.dec, Refraction.None)
    val vec =
        rotationEqdHor(time, observer)
            .pivot(2, moonHorizontal.azimuth)
            .pivot(1, moonHorizontal.altitude)
            .rotate(sunEquator.vec)
    return atan2(vec.z, vec.y) * (180.0 / PI)
}
