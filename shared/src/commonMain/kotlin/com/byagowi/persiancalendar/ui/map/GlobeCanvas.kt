package com.byagowi.persiancalendar.ui.map

import androidx.compose.animation.SplineBasedFloatDecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.util.fastAny
import com.byagowi.persiancalendar.generated.globeRuntimeShader
import kotlinx.coroutines.launch
import kotlin.math.PI

// Android RuntimeShader and Skia RuntimeEffect both accept the float vector spelling.
val globeCanvasShader =
    globeRuntimeShader
        .replace("vec2", "float2")
        .replace("vec3", "float3")
        .replace("vec4", "float4")
        .replace("mat3", "float3x3")
        .replace("xy.x / 3.0", "xy.x / 4.0")
        .replace("xy.y / 3.0", "xy.y / 4.0")

@Composable
fun rememberGlobeZoom(): MutableFloatState {
    val zoom = rememberSaveable { mutableFloatStateOf(1f) }
    LaunchedEffect(Unit) {
        if (zoom.floatValue == 1f)
            animate(
                initialValue = .25f,
                targetValue = 1f,
                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
            ) { value, _ -> zoom.floatValue = value }
    }
    return zoom
}

@Composable
fun Modifier.globeGestures(zoom: MutableFloatState, onDelta: (Float, Float) -> Unit): Modifier {
    fun zoomBy(factor: Float) {
        zoom.floatValue = (zoom.floatValue * factor).coerceIn(.25f, 6f)
    }
    return wheelZoom { factor, _, _ -> zoomBy(factor) }.globeTouchGestures(
        onZoom = ::zoomBy,
        onPan = onDelta,
        onFling = { onDelta(it / 20, 0f) },
    )
}

@Composable
fun Modifier.globeTouchGestures(
    onZoom: (Float) -> Unit,
    onPan: (Float, Float) -> Unit,
    onFling: (Float) -> Unit,
    onRelease: () -> Unit = {},
): Modifier {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val zoom by rememberUpdatedState(onZoom)
    val move by rememberUpdatedState(onPan)
    val fling by rememberUpdatedState(onFling)
    val release by rememberUpdatedState(onRelease)
    return pointerInput(Unit) {
        var lastPointerId: PointerId? = null
        val tracker = VelocityTracker()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            lastPointerId = down.id
            do {
                val event = awaitPointerEvent()
                val zoomChange = event.calculateZoom()
                if (zoomChange != 1f) {
                    zoom(zoomChange)
                } else {
                    event.changes.forEach {
                        tracker.addPointerInputChange(it)
                        it.consume()
                    }
                    val panChange = event.calculatePan()
                    move(panChange.x, panChange.y)
                }
            } while (event.changes.fastAny { it.pressed })
            release()
            val velocity = tracker.calculateVelocity().x
            tracker.resetTracking()
            coroutineScope.launch {
                animateDecay(
                    initialValue = 0f,
                    initialVelocity = velocity,
                    animationSpec = SplineBasedFloatDecayAnimationSpec(density),
                ) { _, dx ->
                    if (down.id == lastPointerId && dx.isFinite()) fling(dx)
                }
            }
        }
    }
}

fun globePitch(pitch: Float, delta: Float): Float {
    val limit = PI.toFloat() / 3
    return (pitch - delta).coerceIn(-limit, limit)
}

@Composable
fun GlobeCanvas(
    zoom: MutableFloatState,
    modifier: Modifier = Modifier,
    projection: (size: Size, time: Float, yaw: Float, pitch: Float, zoom: Float) -> Brush,
) {
    var elapsed by remember { mutableFloatStateOf(0f) }
    var yaw by remember { mutableStateOf<Float?>(null) }
    var pitch by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { elapsed = (it - start) / 1e9f }
    }
    Canvas(
        modifier.fillMaxSize().globeGestures(zoom) { dx, dy ->
            val speed = zoom.floatValue.coerceAtLeast(.05f) * 200
            if (dx != 0f) yaw = (yaw ?: elapsed) + dx / speed
            pitch = globePitch(pitch, dy / speed)
        }
    ) {
        drawRect(projection(size, elapsed, yaw ?: elapsed, pitch, zoom.floatValue))
    }
}
