package com.byagowi.persiancalendar.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.unit.IntSize
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.generated.tectonicplates
import com.byagowi.persiancalendar.generated.timezones
import com.byagowi.persiancalendar.generated.worldmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

// The bundled world path uses 16 units per degree.
const val mapScaleFactor = 16
const val worldMapWidth = 360 * mapScaleFactor
const val worldMapHeight = 180 * mapScaleFactor
val mapOcean = Color(0xFF809DB5)

private val land by lazy { addPathNodes(worldmap).toPath() }
private val zonesPath by lazy { addPathNodes(timezones).toPath() }
private val platesPath by lazy { addPathNodes(tectonicplates).toPath() }
val EarthPosition.mapPoint get() = Offset(180 + longitude.toFloat(), 90 - latitude.toFloat()) * mapScaleFactor.toFloat()
private val pin by lazy {
    addPathNodes("M12,2C8.13,2 5,5.13 5,9c0,5.25 7,13 7,13s7,-7.75 7,-13c0,-3.87 -3.13,-7 -7,-7z").toPath()
}

// The globe joins the two edges of a single map texture at the antimeridian.
internal inline fun drawWrappedBody(center: Offset, radius: Float, draw: (Offset) -> Unit) {
    draw(center)
    if (center.x < radius) draw(center.copy(x = center.x + worldMapWidth))
    if (center.x + radius > worldMapWidth) draw(center.copy(x = center.x - worldMapWidth))
}

fun DrawScope.drawWorldMap(
    layer: MapLayer,
    scale: Float,
    displayGrid: Boolean,
    displayLocation: Boolean,
    origin: EarthPosition?,
    target: EarthPosition?,
    markersScale: Float = 1f,
    ocean: Color = mapOcean,
    foreground: Color? = null,
    decorations: DrawScope.() -> Unit = {},
    drawBody: DrawScope.(sun: Boolean, center: Offset, radius: Float) -> Unit,
    drawDistance: DrawScope.(km: Long) -> Unit,
) {
    // Overlap adjacent tiles slightly to avoid a hairline seam.
    drawRect(ocean, size = Size(worldMapWidth + 1f, worldMapHeight.toFloat()))
    drawPath(land, foreground ?: Color(0xFFFBF8E5))
    layer.image?.let { drawImage(it, dstSize = IntSize(worldMapWidth, worldMapHeight)) }
    val unit = markersScale / scale
    when (layer.type) {
        MapType.TIME_ZONES, MapType.TECTONIC_PLATES -> {
            val zones = layer.type == MapType.TIME_ZONES
            translate(top = (if (zones) 180f else 156.1632f) * mapScaleFactor) {
                val sy = if (zones) -.08793366f else -.074727945f
                scale(.17586713f * mapScaleFactor, sy * mapScaleFactor, Offset.Zero) {
                    drawPath(if (zones) zonesPath else platesPath, foreground ?: Color(0x80393cc4),
                        style = Stroke(5 * density / (.17586713f * mapScaleFactor)))
                }
            }
        }
        MapType.DAY_NIGHT, MapType.MOON_VISIBILITY -> {
            val moonRadius = 24 * unit
            val sunRadius = 36 * unit
            drawWrappedBody(layer.moon, moonRadius) { drawBody(false, it, moonRadius) }
            drawWrappedBody(layer.sun, sunRadius) { drawBody(true, it, sunRadius) }
        }
        else -> {}
    }
    decorations()
    if (displayLocation && origin != null) {
        val point = origin.mapPoint
        translate(point.x - 24 * unit, point.y - 44 * unit) {
            scale(2 * unit, pivot = Offset.Zero) {
                drawPath(pin, Color(0xFFFC5548))
                drawCircle(Color(0xFFFCF4EE), 2.5f, Offset(12f, 9f))
            }
        }
    }
    if (origin != null && target != null) {
        val route = origin.intermediatePoints(target, 24).map { it.mapPoint }.toList()
        for (i in 1..<route.size) {
            val a = route[i - 1]
            val b = route[i]
            val shift =
                when {
                    a.x - b.x > worldMapWidth / 2 -> Offset(worldMapWidth.toFloat(), 0f)
                    b.x - a.x > worldMapWidth / 2 -> Offset(-worldMapWidth.toFloat(), 0f)
                    else -> Offset.Zero
                }
            val color = lerp(Color.Black, Color.Red, (i - 1f) / route.size)
            drawLine(color, a, b + shift, worldMapWidth * .002f)
            if (shift != Offset.Zero) drawLine(color, a - shift, b, worldMapWidth * .002f)
        }
        val mid = route.size / 2
        if (mid + 1 < route.size) {
            val center = route[mid]
            val delta = route[mid + 1] - center
            val angle = (atan2(delta.y, delta.x) * 180 / PI).toFloat()
            translate(center.x, center.y) {
                rotate(if (delta.x < 0) angle + 180 else angle, Offset.Zero) {
                    drawDistance(origin.toEarthHeading(target).km)
                }
            }
        }
    }
    if (displayGrid) drawGrid()
}

private fun DrawScope.drawGrid() {
    val width = worldMapWidth.toFloat()
    val height = worldMapHeight.toFloat()
    val stroke = width * .001f
    for (i in -180..180 step 15) {
        val color = if (i % 180 == 0) Color(0x80808080) else Color(0x80FFFFFF)
        val x = (180f + i) * mapScaleFactor
        drawLine(color, Offset(x, 0f), Offset(x, height), stroke)
        if (abs(i) < 90) {
            val y = (90f + i) * mapScaleFactor
            drawLine(color, Offset(0f, y), Offset(width, y), stroke)
        }
    }
    val dash = PathEffect.dashPathEffect(floatArrayOf(4 * density, 2 * density))
    for (lat in listOf(-66.566667f, -23.436806f, 23.436806f, 66.566667f)) {
        val y = (90 + lat) * mapScaleFactor
        drawLine(Color(0x80800000), Offset(0f, y), Offset(width, y), stroke, pathEffect = dash)
    }
}
