package com.byagowi.persiancalendar.tv

import android.graphics.Bitmap
import android.hardware.GeomagneticField
import android.util.Log
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.ui.map.CrescentVisibilityMap
import com.byagowi.persiancalendar.ui.map.MapLayer
import com.byagowi.persiancalendar.ui.map.MapType
import com.byagowi.persiancalendar.ui.map.magneticMapColor
import com.byagowi.persiancalendar.ui.map.skyMap
import io.github.cosinekitty.astronomy.Time
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal suspend fun mapLayer(type: MapType, day: Jdn, millis: Long): MapLayer = runCatching {
    when (type) {
        MapType.NONE, MapType.TIME_ZONES, MapType.TECTONIC_PLATES -> MapLayer(type)
        MapType.DAY_NIGHT, MapType.MOON_VISIBILITY -> skyMap(millis, type)
        MapType.MAGNETIC_FIELD_STRENGTH, MapType.MAGNETIC_DECLINATION, MapType.MAGNETIC_INCLINATION -> {
            val context = currentCoroutineContext()
            val pixels = IntArray(360 * 180) { i ->
                if (i % 360 == 0) context.ensureActive()
                val field = GeomagneticField(90f - i / 360, i % 360 - 180f, 0f, millis)
                when (type) {
                    MapType.MAGNETIC_DECLINATION -> magneticMapColor(field.declination)
                    MapType.MAGNETIC_INCLINATION -> magneticMapColor(field.inclination)
                    else -> (field.fieldStrength * 255 / 68_000).toInt().coerceIn(0, 255) shl 24
                }
            }
            MapLayer(type, Bitmap.createBitmap(pixels, 360, 180, Bitmap.Config.ARGB_8888).asImageBitmap())
        }
        else -> {
            val date = day.toCivilDate()
            val map = CrescentVisibilityMap()
            val time = Time(date.year, date.month, date.dayOfMonth, 0, 0, .0)
            // The shared renderer returns without drawing when its calculation times out.
            val bitmap = map.bitmap.asAndroidBitmap()
            val original = bitmap.generationId
            map.update(time, type, Runtime.getRuntime().availableProcessors().coerceIn(1, 4)) {
                currentCoroutineContext().ensureActive()
            }
            if (bitmap.generationId == original) MapLayer(MapType.NONE) else MapLayer(type, map.bitmap)
        }
    }
}.getOrElse {
    currentCoroutineContext().ensureActive()
    Log.w("TV map", "Could not render $type", it)
    MapLayer(MapType.NONE)
}
