package com.byagowi.persiancalendar.ui.map

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MAP
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.ui.common.appTransformable
import com.byagowi.persiancalendar.ui.common.screenBounds
import com.byagowi.persiancalendar.utils.logException
import kotlin.math.abs
import kotlin.math.min

@Composable
fun WorldMapCanvas(
    zoom: MutableFloatState,
    dx: MutableFloatState,
    dy: MutableFloatState,
    onTap: (EarthPosition) -> Unit,
    modifier: Modifier = Modifier,
    drawMap: DrawScope.(Float) -> Unit,
) {
    val tap by rememberUpdatedState(onTap)
    Canvas(
        modifier
            .fillMaxSize()
            .wheelZoom { factor, focus, size ->
                val next = (zoom.floatValue * factor).coerceIn(1f, 512f)
                val ratio = next / zoom.floatValue
                val bound = ((min(size.width / 2f, size.height) * next - size.height) / 2).coerceAtLeast(0f)
                dx.floatValue = focus.x + (dx.floatValue - focus.x) * ratio
                dy.floatValue = (focus.y + (dy.floatValue - focus.y) * ratio).coerceIn(-bound, bound)
                zoom.floatValue = next
            }.appTransformable(zoom, dx, dy, disableHorizontalLimit = true,
                contentSize = { Size(it.width, min(it.width / 2, it.height)) }, scaleRange = 1f..512f,
                onClick = { x, y, size ->
                    val px = min(size.width / 360, size.height / 180)
                    val lat = (size.height / 2 - y) / px
                    val lon = (x - size.width / 2) / px
                    if (abs(lat) <= 90) tap(EarthPosition(lat.toDouble(), (lon + 180).mod(360f) - 180.0))
                })
    ) {
        val px = min(size.width / 360, size.height / 180) * zoom.floatValue
        val width = px * 360
        val top = center.y + dy.floatValue - width / 4
        if (width <= 0f) return@Canvas
        var left = (center.x + dx.floatValue - width / 2).mod(width)
        if (left > 0) left -= width
        while (left < size.width) {
            translate(left, top) {
                scale(px / mapScaleFactor, pivot = Offset.Zero) {
                    drawMap(px / mapScaleFactor)
                }
            }
            left += width
        }
    }
}

fun Modifier.wheelZoom(change: (Float, Offset, Size) -> Unit) =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type != PointerEventType.Scroll) continue
                val pointer = event.changes.first()
                val viewport = Size(size.width.toFloat(), size.height.toFloat())
                change(if (pointer.scrollDelta.y > 0) .8f else 1.25f, pointer.position - viewport.center, viewport)
                pointer.consume()
            }
        }
    }

@Composable
fun <T> MapLayerTransition(layer: T, draw: @Composable (T) -> Unit) {
    AnimatedContent(
        targetState = layer,
        modifier = Modifier.screenBounds(SHARED_CONTENT_KEY_MAP),
        transitionSpec = {
            @Suppress("MemberExtensionConflict") // ExitTransition.KeepUntilTransitionsFinished is the intended public extension.
            (fadeIn(
                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            ) togetherWith ExitTransition.KeepUntilTransitionsFinished).apply {
                // The incoming map must be above the held outgoing map.
                targetContentZIndex = 1f
            }
        },
        label = "mapDraw",
    ) { draw(it) }
}

@Composable
fun <T> MapViewport(
    layer: T,
    globe: Boolean,
    description: String,
    onTap: (EarthPosition) -> Unit,
    drawMap: DrawScope.(T, Float) -> Unit,
    textureHeight: Int = 1024,
    closeGlobe: () -> Unit,
    content: @Composable (ImageBitmap) -> Unit,
) {
    val zoom = rememberSaveable { mutableFloatStateOf(1f) }
    val dx = rememberSaveable { mutableFloatStateOf(0f) }
    val dy = rememberSaveable { mutableFloatStateOf(0f) }
    if (!globe) {
        MapLayerTransition(layer) { visible ->
            WorldMapCanvas(zoom, dx, dy, onTap, Modifier.semantics { contentDescription = description }) {
                drawMap(visible, it)
            }
        }
        return
    }

    val density = LocalDensity.current
    val texture =
        remember(layer, drawMap, textureHeight, density) {
            runCatching {
                val image = ImageBitmap(2048, textureHeight)
                val factor = image.width.toFloat() / worldMapWidth
                val size = Size(worldMapWidth.toFloat(), worldMapHeight.toFloat())
                CanvasDrawScope().draw(density, LayoutDirection.Ltr,
                    androidx.compose.ui.graphics
                        .Canvas(image),
                    size) {
                    scale(factor, image.height / size.height, pivot = Offset.Zero) { drawMap(layer, factor) }
                }
                image
            }
        }
    val image = texture.getOrNull()
    if (image != null)
        content(image)
    else
        LaunchedEffect(texture) {
            texture.onFailure(logException)
            closeGlobe()
        }
}
