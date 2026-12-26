package com.byagowi.persiancalendar.ui.map

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.hardware.GeomagneticField
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import com.byagowi.persiancalendar.QIBLA_LATITUDE
import com.byagowi.persiancalendar.QIBLA_LONGITUDE
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.kilometer
import com.byagowi.persiancalendar.ui.common.SolarDraw
import com.byagowi.persiancalendar.ui.utils.getDrawableOrFallback
import com.byagowi.persiancalendar.utils.formatDate
import com.byagowi.persiancalendar.utils.formatDateAndTime
import com.byagowi.persiancalendar.utils.toCivilDate
import io.github.cosinekitty.astronomy.Time
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import java.util.GregorianCalendar
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as ComposeColor

class MapDraw(
    resources: Resources,
    private val scaleDegree: Int = 1,
    private val mapBackgroundColor: Int? = null,
    private val mapForegroundColor: Int? = null,
) {
    val mapHeight = worldMapHeight
    private val solarDraw = SolarDraw(resources)
    private val mapDensity = Density(resources.displayMetrics.density)
    private val kilometerUnit = runBlocking { getString(Res.string.kilometer) }
    private var layer = MapLayer(MapType.NONE)
    var maskFormattedTime = ""
    var drawKaaba = false
    var markersScale = 1f

    companion object {
        val defaultBackground = mapOcean.toArgb()
    }

    private val kaabaIcon by lazy(LazyThreadSafetyMode.NONE) {
        resources.getDrawableOrFallback(R.drawable.kaaba)
    }

    fun updateMap(timeInMillis: Long, mapType: MapType) = runBlocking {
        updateMapAsync(timeInMillis, mapType)
    }

    suspend fun updateMapAsync(timeInMillis: Long, mapType: MapType) {
        val calendar = GregorianCalendar().apply { this.timeInMillis = timeInMillis }
        layer = when (mapType) {
            MapType.DAY_NIGHT, MapType.MOON_VISIBILITY -> skyMap(timeInMillis, mapType, scaleDegree)
            MapType.MAGNETIC_FIELD_STRENGTH, MapType.MAGNETIC_DECLINATION, MapType.MAGNETIC_INCLINATION -> {
                val maskMap = createBitmap(360, 180)
                repeat(360) { x ->
                    currentCoroutineContext().ensureActive()
                    repeat(180) { y ->
                        val latitude = 180 / 2f - y
                        val longitude = x - 360 / 2f
                        val field = GeomagneticField(latitude, longitude, 0f, timeInMillis)
                        maskMap[x, y] = if (mapType != MapType.MAGNETIC_FIELD_STRENGTH) {
                            val value = when (mapType) {
                                MapType.MAGNETIC_DECLINATION -> field.declination
                                MapType.MAGNETIC_INCLINATION -> field.inclination
                            }
                            magneticMapColor(value)
                        } else (field.fieldStrength / 68000/*25-65 μT*/ * 255).toInt() shl 24
                    }
                }
                MapLayer(mapType, maskMap.asImageBitmap())
            }
            MapType.TIME_ZONES, MapType.TECTONIC_PLATES, MapType.NONE -> MapLayer(mapType)
            else -> {
                val date = calendar.toCivilDate()
                val map = CrescentVisibilityMap()
                map.update(
                    Time(date.year, date.month, date.dayOfMonth, 0, 0, .0), mapType,
                    Runtime.getRuntime()?.availableProcessors()?.coerceAtLeast(1) ?: 1,
                )
                MapLayer(mapType, map.bitmap)
            }
        }
        maskFormattedTime = when {
            layer.image == null -> ""
            mapType.isCrescentVisibility -> formatDate(Jdn(calendar.toCivilDate()) on mainCalendar, forceNonNumerical = true)
            else -> calendar.formatDateAndTime()
        }
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).also {
        it.color = Color.BLACK
        it.textSize = worldMapWidth * .01f
        it.textAlign = Paint.Align.CENTER
    }

    private val drawEasterEggs by lazy(LazyThreadSafetyMode.NONE) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        class Entry(
            private val char: String, private val x: Float, private val y: Float,
            private val xOffset: Float = 0f, private val color: Int = Color.BLACK,
            private val textSize: Float = 10f,
        ) {
            fun draw(canvas: Canvas) {
                paint.color = color
                paint.textSize = textSize
                val userX = (x + 180) * mapScaleFactor
                val userY = (90 - y) * mapScaleFactor
                canvas.drawText(char, userX - xOffset, userY + 2.5f, paint)
            }
        }

        val list = listOf(
            Entry("🗿", -109.366f, -27.116f, xOffset = 1f, textSize = 1.5f), // Moai
            Entry("⛩", 129.3970f, 34.5897f, color = Color.RED, textSize = 1.5f), // Tsushima
            Entry("🗻", 86.92527f, 27.98833f), // Everest
            Entry("🐻‍❄️", -72.62f, 80.37f), // North geomagnetic pole
            Entry("🐧", 108.22f, -79.74f), // South geomagnetic pole
            Entry("🦘", 132.16666f, -23.03333f), // Australia pole of inaccessibility
        )
        ({ canvas: Canvas -> list.forEach { it.draw(canvas) } })
    }

    fun draw(
        canvas: Canvas,
        scale: Float,
        displayLocation: Boolean,
        coordinates: EarthPosition?,
        directPathDestination: EarthPosition?,
        displayGrid: Boolean,
    ) {
        CanvasDrawScope().draw(
            mapDensity, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(canvas),
            Size(worldMapWidth.toFloat(), mapHeight.toFloat()),
        ) {
            drawMap(this, scale, displayLocation, coordinates, directPathDestination, displayGrid)
        }
    }

    fun drawMap(
        scope: DrawScope,
        scale: Float,
        displayLocation: Boolean,
        coordinates: EarthPosition?,
        directPathDestination: EarthPosition?,
        displayGrid: Boolean,
    ) {
        val canvas = scope.drawContext.canvas.nativeCanvas
        scope.drawWorldMap(
            layer, scale, displayGrid, displayLocation, coordinates, directPathDestination,
            markersScale, mapBackgroundColor?.let { ComposeColor(it) } ?: mapOcean,
            mapForegroundColor?.let { ComposeColor(it) },
            decorations = {
                if (drawKaaba) {
                    val userX = (QIBLA_LONGITUDE.toFloat() + 180) * mapScaleFactor
                    val userY = (90 - QIBLA_LATITUDE.toFloat()) * mapScaleFactor
                    kaabaIcon.setBounds(
                        (userX - 8).roundToInt(), (userY - 8).roundToInt(),
                        (userX + 8).roundToInt(), (userY + 8).roundToInt(),
                    )
                    kaabaIcon.draw(canvas)
                }
                if (scale > 2) drawEasterEggs(canvas)
            },
            drawBody = { sun, point, radius ->
                if (sun) solarDraw.sun(canvas, point.x, point.y, radius)
                else solarDraw.plainMoon(canvas, point.x, point.y, radius)
            },
            drawDistance = { km ->
                val distance = numeral.formatLongNumber(km) + " " + kilometerUnit
                canvas.drawText(distance, 0f, -2 * density, textPaint)
            },
        )
    }
}
