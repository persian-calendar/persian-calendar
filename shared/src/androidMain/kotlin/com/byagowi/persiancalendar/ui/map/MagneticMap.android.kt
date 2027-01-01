package com.byagowi.persiancalendar.ui.map

import android.graphics.Bitmap
import android.hardware.GeomagneticField
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

suspend fun magneticMap(type: MapType, millis: Long, strengthAlpha: (Float) -> Int): MapLayer {
    val context = currentCoroutineContext()
    val pixels =
        IntArray(360 * 180) { i ->
            if (i % 360 == 0) context.ensureActive()
            val field = GeomagneticField(90f - i / 360, i % 360 - 180f, 0f, millis)
            when (type) {
                MapType.MAGNETIC_DECLINATION -> magneticMapColor(field.declination)
                MapType.MAGNETIC_INCLINATION -> magneticMapColor(field.inclination)
                else -> strengthAlpha(field.fieldStrength) shl 24
            }
        }
    return MapLayer(type, Bitmap.createBitmap(pixels, 360, 180, Bitmap.Config.ARGB_8888).asImageBitmap())
}
