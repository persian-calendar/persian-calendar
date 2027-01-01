package com.byagowi.persiancalendar.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.toIntSize
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.foundation.rotary.RotaryScrollableBehavior
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.tooling.preview.devices.WearDevices
import com.byagowi.persiancalendar.generated.globeRuntimeShader
import com.byagowi.persiancalendar.generated.worldmap
import com.byagowi.persiancalendar.ui.map.forEachNightPixel
import com.byagowi.persiancalendar.ui.map.globePitch
import com.byagowi.persiancalendar.ui.map.globeTouchGestures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@Composable
fun GlobeScreen(modifier: Modifier = Modifier) {
    val runtimeShader =
        remember {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                RuntimeShader(globeRuntimeShader)
            else
                null
        }
    val path = remember { addPathNodes(worldmap).toPath() }

    var zoom by remember { mutableFloatStateOf(1f) }
    val x = remember { mutableFloatStateOf(Float.NaN) }
    var y by remember { mutableFloatStateOf(0f) }
    val time by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 360_000, easing = LinearEasing),
            ),
    )
    val colorScheme = MaterialTheme.colorScheme
    ScreenScaffold(modifier) {
        BoxWithConstraints(Modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
            var timeInMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(key1 = Unit) {
                while (true) {
                    delay(5.minutes)
                    timeInMillis = System.currentTimeMillis()
                }
            }
            val dayNightMask = remember(timeInMillis) { dayNightMask(timeInMillis) }
            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (runtimeShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            runtimeShader.setFloatUniform(
                                "u_resolution", this.size.width, this.size.height,
                            )
                            runtimeShader.setFloatUniform("u_zoom", zoom)
                            runtimeShader.setFloatUniform("u_time", time)
                            runtimeShader.setFloatUniform(
                                "u_x",
                                if (x.floatValue.isNaN()) time else x.floatValue,
                            )
                            runtimeShader.setFloatUniform("u_y", y)
                            this.renderEffect =
                                RenderEffect
                                    .createRuntimeShaderEffect(
                                        runtimeShader, "content",
                                    ).asComposeRenderEffect()
                        }
                    },
            ) {
                val size = this.drawContext.size
                val scale = size.height / 2f / (180 * 16)
                drawRect(colorScheme.primaryContainer)
                scale(scaleX = scale, scaleY = scale * 2, pivot = Offset.Zero) {
                    drawPath(path, colorScheme.primary)
                }
                if (dayNightMask != null) drawImage(dayNightMask, dstSize = size.toIntSize())
            }
            val coroutineScope = rememberCoroutineScope()
            val scrollDelta = remember { MutableSharedFlow<Float>() }
            val motionScheme = MaterialTheme.motionScheme

            suspend fun zoomOverscrollEffect() {
                if (zoom !in .5f..3f)
                    animate(
                        initialValue = zoom,
                        targetValue = if (zoom > 3f) 3f else .5f,
                        animationSpec = motionScheme.defaultEffectsSpec(),
                    ) { value, _ -> zoom = value }
            }
            @OptIn(FlowPreview::class) LaunchedEffect(Unit) {
                scrollDelta
                    .onEach { delta ->
                        zoom = (zoom + delta / 1000).coerceAtLeast(.1f)
                    }.debounce(50.milliseconds)
                    .collect { zoomOverscrollEffect() }
            }
            Box(
                Modifier
                    .globeTouchGestures(
                        onZoom = { zoom *= it },
                        onPan = { dx, dy ->
                            if (x.floatValue.isNaN()) x.floatValue = time
                            x.floatValue += dx / widthPx * 4 / zoom
                            y = globePitch(y, dy / heightPx * 4 / zoom)
                        },
                        onFling = { x.floatValue += it / 10 / widthPx / zoom },
                        onRelease = { coroutineScope.launch { zoomOverscrollEffect() } },
                    ).requestFocusOnHierarchyActive()
                    .rotaryScrollable(
                        behavior =
                            remember {
                                object : RotaryScrollableBehavior {
                                    override suspend fun CoroutineScope.performScroll(
                                        timestampMillis: Long,
                                        delta: Float,
                                        inputDeviceId: Int,
                                        orientation: Orientation,
                                    ) = scrollDelta.emit(delta)
                                }
                            },
                        focusRequester = remember { FocusRequester() },
                    ).fillMaxSize(.7f),
            )
        }
    }
}

private fun dayNightMask(timeInMillis: Long): ImageBitmap? {
    val scaleDegree = 3
    val result =
        runCatching {
            createBitmap(360 / scaleDegree, 180 / scaleDegree)
        }.getOrNull() ?: return null
    forEachNightPixel(timeInMillis, scaleDegree) { x, y, alpha ->
        result[x, y] = alpha shl 24
    }
    return result.asImageBitmap()
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
@NonRestartableComposable
internal fun GlobeScreenPreview() = GlobeScreen()
