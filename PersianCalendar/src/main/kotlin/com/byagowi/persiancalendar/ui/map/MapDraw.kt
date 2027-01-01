package com.byagowi.persiancalendar.ui.map

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.kaabaLocation
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.kilometer
import com.byagowi.persiancalendar.ui.common.SolarDraw
import com.byagowi.persiancalendar.ui.utils.getDrawableOrFallback
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.formatDate
import com.byagowi.persiancalendar.utils.formatDateAndTime
import com.byagowi.persiancalendar.utils.toCivilDate
import io.github.cosinekitty.astronomy.Time
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import java.util.GregorianCalendar
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as ComposeColor

class MapDraw(
    private val calendarText: CalendarText,
    private val mainCalendar: Calendar,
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

    fun updateMap(timeInMillis: Long, mapType: MapType) =
        runBlocking {
            updateMapAsync(timeInMillis, mapType)
        }

    suspend fun updateMapAsync(timeInMillis: Long, mapType: MapType) {
        val calendar = GregorianCalendar().apply { this.timeInMillis = timeInMillis }
        layer =
            when (mapType) {
                MapType.DAY_NIGHT, MapType.MOON_VISIBILITY -> {
                    skyMap(timeInMillis, mapType, scaleDegree)
                }
                MapType.MAGNETIC_FIELD_STRENGTH, MapType.MAGNETIC_DECLINATION, MapType.MAGNETIC_INCLINATION -> {
                    magneticMap(mapType, timeInMillis) { (it / 68_000 * 255).toInt() }
                }
                MapType.TIME_ZONES, MapType.TECTONIC_PLATES, MapType.NONE -> {
                    MapLayer(mapType)
                }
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
        maskFormattedTime =
            when {
                layer.image == null -> ""
                mapType.isCrescentVisibility -> calendarText.formatDate(Jdn(calendar.toCivilDate()) on mainCalendar, forceNonNumerical = true)
                else -> calendar.formatDateAndTime(calendarText, mainCalendar)
            }
    }

    private val textPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).also {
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

        val list =
            listOf(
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
            mapDensity, LayoutDirection.Ltr,
            androidx.compose.ui.graphics
                .Canvas(canvas),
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
                    val point = kaabaLocation.mapPoint
                    kaabaIcon.setBounds(
                        (point.x - 8).roundToInt(), (point.y - 8).roundToInt(),
                        (point.x + 8).roundToInt(), (point.y + 8).roundToInt(),
                    )
                    kaabaIcon.draw(canvas)
                }
                if (scale > 2) drawEasterEggs(canvas)
            },
            drawBody = { sun, point, radius ->
                if (sun)
                    solarDraw.sun(canvas, point.x, point.y, radius)
                else
                    solarDraw.plainMoon(canvas, point.x, point.y, radius)
            },
            drawDistance = { km ->
                val distance = numeral.formatLongNumber(km) + " " + kilometerUnit
                canvas.drawText(distance, 0f, -2 * density, textPaint)
            },
        )
    }
}
