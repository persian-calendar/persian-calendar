package com.byagowi.persiancalendar.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.RotationMatrix
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Vector
import io.github.cosinekitty.astronomy.geoVector
import io.github.cosinekitty.astronomy.rotationEqdHor
import io.github.cosinekitty.astronomy.rotationEqjEqd
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.CoroutineContext

class MapLayer(
    val type: MapType,
    val image: ImageBitmap? = null,
    val sun: Offset = Offset.Zero,
    val moon: Offset = Offset.Zero,
)

suspend fun skyMap(timeInMillis: Long, type: MapType, scaleDegree: Int = 1): MapLayer {
    val image = ImageBitmap(360 / scaleDegree, 180 / scaleDegree)
    val canvas = Canvas(image)
    val paint = Paint().apply { isAntiAlias = false }
    var sun = Offset.Zero
    var moon = Offset.Zero
    var sunMaxAltitude = .0
    var moonMaxAltitude = .0

    val isMoonVisibility = type == MapType.MOON_VISIBILITY

    forEachSkySample(timeInMillis, scaleDegree, currentCoroutineContext(), includeMoon = true) { x, y, sunAltitude, moonAltitude ->
        val altitude = if (isMoonVisibility) moonAltitude else -sunAltitude
        if (altitude > 0) {
            val alpha = shadowAlpha(altitude)
            paint.color = Color((alpha shl 24) or if (isMoonVisibility) 0xF4F4F4 else 0)
            val left = (x / scaleDegree).toFloat()
            val top = (y / scaleDegree).toFloat()
            canvas.drawRect(left, top, left + 1, top + 1, paint)
        }

        if (sunAltitude > sunMaxAltitude) { // find y/x of a point with maximum sun altitude
            sunMaxAltitude = sunAltitude
            sun = Offset(x.toFloat(), y.toFloat()) * mapScaleFactor.toFloat()
        }
        if (moonAltitude > moonMaxAltitude) { // this time for moon
            moonMaxAltitude = moonAltitude
            moon = Offset(x.toFloat(), y.toFloat()) * mapScaleFactor.toFloat()
        }
    }
    return MapLayer(type, image, sun, moon)
}

fun forEachNightPixel(timeInMillis: Long, scaleDegree: Int, draw: (Int, Int, Int) -> Unit) {
    forEachSkySample(timeInMillis, scaleDegree, includeMoon = false) { x, y, sunAltitude, _ ->
        if (sunAltitude < 0) draw(x / scaleDegree, y / scaleDegree, shadowAlpha(-sunAltitude))
    }
}

private fun shadowAlpha(altitude: Double) = (altitude * 630).toInt().coerceAtMost(120)

private inline fun forEachSkySample(
    timeInMillis: Long,
    scaleDegree: Int,
    context: CoroutineContext? = null,
    includeMoon: Boolean,
    sample: (Int, Int, Double, Double) -> Unit,
) {
    val time = Time.fromMillisecondsSince1970(timeInMillis)
    val geoSunEqj = geoVector(Body.Sun, time, Aberration.Corrected)
    val rot = rotationEqjEqd(time)
    val geoSunEqd = rot.rotate(geoSunEqj)
    val geoMoonEqd = if (includeMoon) rot.rotate(geoVector(Body.Moon, time, Aberration.Corrected)) else null

    // https://github.com/cosinekitty/astronomy/blob/edcf9248/demo/c/worldmap.cpp
    (0..<360 step scaleDegree).forEach { x ->
        context?.ensureActive()
        (0..<180 step scaleDegree).forEach { y ->
            val latitude = 180 / 2.0 - y
            val longitude = x - 360 / 2.0
            val observer = Observer(latitude, longitude, .0)
            val observerVec = observer.toVector(time, EquatorEpoch.OfDate)
            val observerRot = rotationEqdHor(time, observer)
            val sunAltitude = verticalComponent(observerRot, observerVec, geoSunEqd)
            val moonAltitude = geoMoonEqd?.let { verticalComponent(observerRot, observerVec, it) } ?: 0.0
            sample(x, y, sunAltitude, moonAltitude)
        }
    }
}

// https://github.com/cosinekitty/astronomy/blob/edcf9248/demo/c/worldmap.cpp#L122
private fun verticalComponent(rot: RotationMatrix, oVec: Vector, bVec: Vector): Double =
    rot.rotate(bVec - oVec).let { it.z / it.length() }
