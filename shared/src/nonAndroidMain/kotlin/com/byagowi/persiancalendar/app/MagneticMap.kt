package com.byagowi.persiancalendar.app

import com.byagowi.persiancalendar.ui.map.MapType
import com.byagowi.persiancalendar.ui.map.magneticMapColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// NOAA WMM-2020 Gauss coefficients and annual change in nT, in degree/order sequence.
// Match Android GeomagneticField, including its extrapolation beyond 2025.
private val gBase =
    doubleArrayOf(
        0.0,
        -29404.5, -1450.7,
        -2500.0, 2982.0, 1676.8,
        1363.9, -2381.0, 1236.2, 525.7,
        903.1, 809.4, 86.2, -309.4, 47.9,
        -234.4, 363.1, 187.8, -140.7, -151.2, 13.7,
        65.9, 65.6, 73.0, -121.5, -36.2, 13.5, -64.7,
        80.6, -76.8, -8.3, 56.5, 15.8, 6.4, -7.2, 9.8,
        23.6, 9.8, -17.5, -0.4, -21.1, 15.3, 13.7, -16.5, -0.3,
        5.0, 8.2, 2.9, -1.4, -1.1, -13.3, 1.1, 8.9, -9.3, -11.9,
        -1.9, -6.2, -0.1, 1.7, -0.9, 0.6, -0.9, 1.9, 1.4, -2.4, -3.9,
        3.0, -1.4, -2.5, 2.4, -0.9, 0.3, -0.7, -0.1, 1.4, -0.6, 0.2, 3.1,
        -2.0, -0.1, 0.5, 1.3, -1.2, 0.7, 0.3, 0.5, -0.2, -0.5, 0.1, -1.1, -0.3,
    )
private val hBase =
    doubleArrayOf(
        0.0,
        0.0, 4652.9,
        0.0, -2991.6, -734.8,
        0.0, -82.2, 241.8, -542.9,
        0.0, 282.0, -158.4, 199.8, -350.1,
        0.0, 47.7, 208.4, -121.3, 32.2, 99.1,
        0.0, -19.1, 25.0, 52.7, -64.4, 9.0, 68.1,
        0.0, -51.4, -16.8, 2.3, 23.5, -2.2, -27.2, -1.9,
        0.0, 8.4, -15.3, 12.8, -11.8, 14.9, 3.6, -6.9, 2.8,
        0.0, -23.3, 11.1, 9.8, -5.1, -6.2, 7.8, 0.4, -1.5, 9.7,
        0.0, 3.4, -0.2, 3.5, 4.8, -8.6, -0.1, -4.2, -3.4, -0.1, -8.8,
        0.0, 0.0, 2.6, -0.5, -0.4, 0.6, -0.2, -1.7, -1.6, -3.0, -2.0, -2.6,
        0.0, -1.2, 0.5, 1.3, -1.8, 0.1, 0.7, -0.1, 0.6, 0.2, -0.9, 0.0, 0.5,
    )
private val gChange =
    doubleArrayOf(
        0.0,
        6.7, 7.7,
        -11.5, -7.1, -2.2,
        2.8, -6.2, 3.4, -12.2,
        -1.1, -1.6, -6.0, 5.4, -5.5,
        -0.3, 0.6, -0.7, 0.1, 1.2, 1.0,
        -0.6, -0.4, 0.5, 1.4, -1.4, 0.0, 0.8,
        -0.1, -0.3, -0.1, 0.7, 0.2, -0.5, -0.8, 1.0,
        -0.1, 0.1, -0.1, 0.5, -0.1, 0.4, 0.5, 0.0, 0.4,
        -0.1, -0.2, 0.0, 0.4, -0.3, 0.0, 0.3, 0.0, 0.0, -0.4,
        0.0, 0.0, 0.0, 0.2, -0.1, -0.2, 0.0, -0.1, -0.2, -0.1, 0.0,
        0.0, -0.1, 0.0, 0.0, 0.0, -0.1, 0.0, 0.0, -0.1, -0.1, -0.1, -0.1,
        0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, -0.1,
    )
private val hChange =
    doubleArrayOf(
        0.0,
        0.0, -25.1,
        0.0, -30.2, -23.9,
        0.0, 5.7, -1.0, 1.1,
        0.0, 0.2, 6.9, 3.7, -5.6,
        0.0, 0.1, 2.5, -0.9, 3.0, 0.5,
        0.0, 0.1, -1.8, -1.4, 0.9, 0.1, 1.0,
        0.0, 0.5, 0.6, -0.7, -0.2, -1.2, 0.2, 0.3,
        0.0, -0.3, 0.7, -0.2, 0.5, -0.3, -0.5, 0.4, 0.1,
        0.0, -0.3, 0.2, -0.4, 0.4, 0.1, 0.0, -0.2, 0.5, 0.2,
        0.0, 0.0, 0.1, -0.3, 0.1, -0.2, 0.1, 0.0, -0.1, 0.2, 0.0,
        0.0, 0.0, 0.1, 0.0, 0.2, 0.0, 0.0, 0.1, 0.0, -0.1, 0.0, 0.0,
        0.0, 0.0, 0.0, -0.1, 0.1, 0.0, 0.0, 0.0, 0.1, 0.0, 0.0, 0.0, -0.1,
    )

private class MagneticModel(millis: Long, columns: Int, longitude: (Int) -> Double) {
    private val years = (millis - 1577836800000L) / 31536000000.0
    private val g = DoubleArray(gBase.size) { gBase[it] + years * gChange[it] }
    private val h = DoubleArray(hBase.size) { hBase[it] + years * hChange[it] }
    private val cosines = Array(13) { m -> DoubleArray(columns) { cos(m * longitude(it) * PI / 180) } }
    private val sines = Array(13) { m -> DoubleArray(columns) { sin(m * longitude(it) * PI / 180) } }

    inline fun <T> row(
        latitude: Double,
        crossinline result: (north: Double, east: Double, down: Double) -> T,
    ): (Int) -> T {
        val lat = latitude.coerceIn(-89.999, 89.999) * PI / 180
        val a = 6378.137
        val b = 6356.7523142
        val x = a * cos(lat)
        val y = b * sin(lat)
        val radius = hypot(a * x, b * y) / hypot(x, y)
        val gc = atan2(b * y, a * x)
        val c = sin(gc)
        val s = cos(gc)
        val p = DoubleArray(g.size)
        val derivative = DoubleArray(g.size)
        p[0] = 1.0

        // Collect the Schmidt-normalized harmonics by order once per latitude.
        val north = DoubleArray(13)
        val east = DoubleArray(13)
        val down = DoubleArray(13)
        val northSin = DoubleArray(13)
        val eastSin = DoubleArray(13)
        val downSin = DoubleArray(13)
        var zonal = 1.0
        for (n in 1..12) {
            zonal *= (2.0 * n - 1) / n
            var factor = zonal * (6371.2 / radius).pow(n + 2)
            for (m in 0..n) {
                val i = n * (n + 1) / 2 + m
                val prev = i - n
                if (m > 0) factor *= sqrt((n - m + 1.0) * (if (m == 1) 2 else 1) / (n + m))
                if (m == n) {
                    p[i] = s * p[prev - 1]
                    derivative[i] = c * p[prev - 1] + s * derivative[prev - 1]
                } else {
                    val k = ((n - 1.0).pow(2) - m * m) / ((2 * n - 1) * (2 * n - 3))
                    val older = prev - n + 1
                    p[i] = c * p[prev] - k * p[older]
                    derivative[i] = c * derivative[prev] - s * p[prev] - k * derivative[older]
                }
                val u = factor * g[i]
                val v = factor * h[i]
                north[m] += u * derivative[i]
                northSin[m] += v * derivative[i]
                east[m] -= v * m * p[i] / s
                eastSin[m] += u * m * p[i] / s
                down[m] -= u * (n + 1) * p[i]
                downSin[m] -= v * (n + 1) * p[i]
            }
        }
        val cosDiff = cos(lat - gc)
        val sinDiff = sin(lat - gc)
        return { column ->
            var nx = 0.0
            var ey = 0.0
            var dz = 0.0
            for (m in 0..12) {
                val co = cosines[m][column]
                val si = sines[m][column]
                nx += north[m] * co + northSin[m] * si
                ey += east[m] * co + eastSin[m] * si
                dz += down[m] * co + downSin[m] * si
            }
            val horizontal = nx * cosDiff + dz * sinDiff
            val vertical = dz * cosDiff - nx * sinDiff
            result(horizontal, ey, vertical)
        }
    }
}

private fun declination(north: Double, east: Double) = (atan2(east, north) * 180 / PI).toFloat()

internal fun magneticDeclination(latitude: Double, longitude: Double, millis: Long): Float {
    val model = MagneticModel(millis, 1) { longitude }
    return model.row(latitude) { north, east, _ -> declination(north, east) }(0)
}

internal fun magneticMap(millis: Long, layer: MapType): androidx.compose.ui.graphics.ImageBitmap {
    val model = MagneticModel(millis, 360) { it - 180.0 }
    return raster { row ->
        model.row(90.0 - row) { north, east, down ->
            when (layer) {
                MapType.MAGNETIC_DECLINATION -> magneticMapColor(declination(north, east))
                MapType.MAGNETIC_INCLINATION -> magneticMapColor((atan2(down, hypot(north, east)) * 180 / PI).toFloat())
                else -> (hypot(down, hypot(north, east)) * 255 / 68000).toInt().coerceIn(0, 255) shl 24
            }
        }
    }
}
