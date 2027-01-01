package com.byagowi.persiancalendar.app

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeShader
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.scale
import androidx.compose.ui.graphics.skiaShader
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.kaabaLocation
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.kaaba
import com.byagowi.persiancalendar.shared.generated.resources.kilometer
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.ui.astronomy.AstronomyMode
import com.byagowi.persiancalendar.ui.map.CrescentVisibilityMap
import com.byagowi.persiancalendar.ui.map.GlobeCanvas
import com.byagowi.persiancalendar.ui.map.MapLayer
import com.byagowi.persiancalendar.ui.map.MapLayerTransition
import com.byagowi.persiancalendar.ui.map.MapType
import com.byagowi.persiancalendar.ui.map.WorldMapCanvas
import com.byagowi.persiancalendar.ui.map.drawWorldMap
import com.byagowi.persiancalendar.ui.map.globeCanvasShader
import com.byagowi.persiancalendar.ui.map.mapPoint
import com.byagowi.persiancalendar.ui.map.rememberGlobeZoom
import com.byagowi.persiancalendar.ui.map.skyMap
import com.byagowi.persiancalendar.ui.map.worldMapWidth
import io.github.cosinekitty.astronomy.Time
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

internal fun raster(row: (Int) -> (Int) -> Int): ImageBitmap {
    val image = ImageBitmap(360, 180)
    val canvas = Canvas(image)
    val paint = Paint().apply { isAntiAlias = false }
    repeat(180) { y ->
        val color = row(y)
        repeat(360) { x ->
            paint.color = Color(color(x))
            canvas.drawRect(x.toFloat(), y.toFloat(), x + 1f, y + 1f, paint)
        }
    }
    return image
}

@Composable
internal fun MapCanvas(
    layer: MapType, millis: Long, day: Jdn, globe: Boolean, grid: Boolean,
    origin: EarthPosition?, marker: Boolean, target: EarthPosition?, onTap: (EarthPosition) -> Unit,
) {
    val sunIcon = painterResource(AstronomyMode.SUN.icon)
    val moonIcon = painterResource(AstronomyMode.MOON.icon)
    val kaaba = if (marker && origin != null && getItem("qibla") != "false") {
        painterResource(Res.drawable.kaaba)
    } else null
    val measure = rememberTextMeasurer()
    val kilometer = stringResource(Res.string.kilometer)
    val distance = remember(origin, target, kilometer) {
        if (origin != null && target != null) {
            numeral.formatLongNumber(origin.toEarthHeading(target).km) + " " + kilometer
        } else null
    }
    val frame by produceState(MapLayer(MapType.NONE), layer, if (layer.isCrescentVisibility) day.value else millis) {
        value = when (layer) {
            MapType.NONE, MapType.TIME_ZONES, MapType.TECTONIC_PLATES -> MapLayer(layer)
            MapType.DAY_NIGHT, MapType.MOON_VISIBILITY -> skyMap(millis, layer)
            MapType.MAGNETIC_FIELD_STRENGTH, MapType.MAGNETIC_DECLINATION, MapType.MAGNETIC_INCLINATION ->
                MapLayer(layer, magneticMap(millis, layer))
            else -> {
                val (year, month, date) = day.toCivilDate()
                val map = CrescentVisibilityMap()
                // Yield periodically so the browser can draw and cancel stale work.
                map.update(Time(year, month, date, 0, 0, .0), layer, threads = 1) { delay(1) }
                MapLayer(layer, map.bitmap)
            }
        }
    }
    fun DrawScope.drawMap(frame: MapLayer, scale: Float) {
        drawWorldMap(frame, scale, grid, marker, origin, target,
            decorations = {
                if (kaaba != null) {
                    val point = kaabaLocation.mapPoint
                    translate(point.x - 8, point.y - 8) { with(kaaba) { draw(Size(16f, 16f)) } }
                }
            },
            drawBody = { sun, point, radius ->
                val icon = if (sun) sunIcon else moonIcon
                translate(point.x - radius, point.y - radius) {
                    with(icon) { draw(Size(radius * 2, radius * 2)) }
                }
            },
            drawDistance = {
                val text = measure.measure(
                    distance.orEmpty(),
                    TextStyle(color = Color.Black, fontSize = (worldMapWidth * .01f).toSp()),
                )
                drawText(text, topLeft = Offset(-text.size.width / 2f, -text.firstBaseline - 2 * density))
            },
        )
    }
    val zoom = remember { mutableFloatStateOf(1f) }
    val dx = remember { mutableFloatStateOf(0f) }
    val dy = remember { mutableFloatStateOf(0f) }
    if (!globe) {
        val name = distance ?: stringResource(Res.string.map)
        MapLayerTransition(frame) { visible ->
            WorldMapCanvas(zoom, dx, dy, onTap, Modifier.semantics { contentDescription = name }) {
                drawMap(visible, it)
            }
        }
        return
    }

    val density = LocalDensity.current
    val texture = remember(frame, grid, origin, marker, target, sunIcon, moonIcon, kaaba, density) {
        val image = ImageBitmap(2048, 1024)
        val factor = image.width.toFloat() / worldMapWidth
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(2048f, 1024f)) {
            scale(factor, pivot = Offset.Zero) { drawMap(frame, factor) }
        }
        image
    }
    Globe(texture)
}

private val projection by lazy { RuntimeEffect.makeForShader(globeCanvasShader) }

@Composable
private fun Globe(texture: ImageBitmap) {
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val shader = remember(texture, viewport) {
        val matrix = Matrix33.makeScale(
            viewport.width.coerceAtLeast(1).toFloat() / texture.width,
            viewport.height.coerceAtLeast(1).toFloat() / texture.height,
        )
        RuntimeShaderBuilder(projection).apply {
            child("content", ImageShader(texture).skiaShader.makeWithLocalMatrix(matrix))
        }
    }
    GlobeCanvas(rememberGlobeZoom(), Modifier.onSizeChanged { viewport = it }) { size, time, yaw, pitch, zoom ->
        shader.uniform("u_resolution", size.width, size.height)
        shader.uniform("u_time", time)
        shader.uniform("u_zoom", zoom)
        shader.uniform("u_x", yaw)
        shader.uniform("u_y", pitch)
        ShaderBrush(shader.makeShader().asComposeShader())
    }
}
