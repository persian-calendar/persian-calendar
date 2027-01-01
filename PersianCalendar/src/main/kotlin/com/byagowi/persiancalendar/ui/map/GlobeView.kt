package com.byagowi.persiancalendar.ui.map

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.opengl.GLSurfaceView
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withScale
import androidx.core.view.WindowInsetsControllerCompat
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.generated.globeFragmentShader
import com.byagowi.persiancalendar.ui.utils.isLight
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.logException

/** Takes ownership of [bitmap]; the caller must not recycle or mutate it after handing it over. */
@Composable
fun GlobeView(
    bitmap: Bitmap,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val zoom = rememberGlobeZoom()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && LocalView.current.isHardwareAccelerated) {
        CanvasGlobe(bitmap, zoom, modifier)
    } else {
        LegacyGlobe(bitmap, zoom, modifier)
    }

    PredictiveBackHandler { progress ->
        val original = zoom.floatValue
        runCatching {
            progress.collect {
                zoom.floatValue = (original - it.progress).coerceAtLeast(.05f)
            }
        }.onFailure {
            zoom.floatValue = original
            logException(it)
        }.onSuccess { onDismissRequest() }
    }

    LocalActivity.current?.window?.also { window ->
        val view = LocalView.current
        val colorScheme = MaterialTheme.colorScheme
        DisposableEffect(key1 = Unit) {
            val controller = WindowInsetsControllerCompat(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
            onDispose {
                controller.isAppearanceLightStatusBars = colorScheme.background.isLight
                controller.isAppearanceLightNavigationBars = colorScheme.surface.isLight
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun CanvasGlobe(bitmap: Bitmap, zoom: MutableFloatState, modifier: Modifier = Modifier) {
    val shader = remember { RuntimeShader(globeCanvasShader) }
    val texture =
        remember(bitmap) {
            BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.CLAMP).apply {
                filterMode = BitmapShader.FILTER_MODE_LINEAR
            }
        }
    val brush = remember(shader) { ShaderBrush(shader) }
    val matrix = remember { Matrix() }
    GlobeCanvas(zoom, modifier) { size, time, yaw, pitch, scale ->
        matrix.setScale(size.width / bitmap.width, size.height / bitmap.height)
        texture.setLocalMatrix(matrix)
        shader.setInputShader("content", texture)
        shader.setFloatUniform("u_resolution", size.width, size.height)
        shader.setFloatUniform("u_time", time)
        shader.setFloatUniform("u_x", yaw)
        shader.setFloatUniform("u_y", pitch)
        shader.setFloatUniform("u_zoom", scale)
        brush
    }
}

@Composable
private fun LegacyGlobe(bitmap: Bitmap, zoom: MutableFloatState, modifier: Modifier = Modifier) {
    // The GL thread may still be uploading when Compose replaces or removes the view.
    // Keep recycling and uploads under one owner, including EGL context recreation.
    val textureOwner = remember { GlobeTextureOwner(bitmap, Bitmap::recycle) }
    val renderer =
        remember {
            GLRenderer(onSurfaceCreated = { textureOwner.withTexture(it::loadTexture) }).also {
                it.fragmentShader = globeFragmentShader
            }
        }

    fun onDelta(dx: Float, dy: Float) {
        if (dx != 0f && renderer.overriddenTime == 0f)
            renderer.overriddenTime = (System.nanoTime() - renderer.startTime) / 1e9f
        renderer.overriddenTime += dx / renderer.overriddenZoom / 200
        // OpenGL fragment coordinates start at the bottom, unlike Compose.
        renderer.overriddenY = globePitch(renderer.overriddenY, -dy / renderer.overriddenZoom / 200)
    }

    renderer.overriddenZoom = zoom.floatValue
    AndroidView(
        factory = { context ->
            val glView = GLSurfaceView(context)
            glView.setEGLContextClientVersion(2)
            glView.setRenderer(renderer)
            glView.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            glView
        },
        update = {
            textureOwner.replace(bitmap)
            it.queueEvent {
                if (renderer.isSurfaceCreated) textureOwner.withTexture(renderer::loadTexture)
            }
        },
        onRelease = { textureOwner.close() },
        modifier =
            modifier
                .globeGestures(zoom, ::onDelta)
                .fillMaxSize(),
    )
}

@Preview
@Composable
internal fun GlobeViewPreview() {
    val globeTextureSize = 2048
    val bitmap = createBitmap(globeTextureSize, globeTextureSize)
    val resources = LocalResources.current
    val mapDraw = remember(resources) { MapDraw(CalendarText(), Calendar.SHAMSI, resources) }
    bitmap.applyCanvas {
        val scale = globeTextureSize / 2f / mapDraw.mapHeight
        withScale(x = scale, y = scale * 2) {
            mapDraw.draw(
                canvas = this,
                scale = scale,
                displayLocation = false,
                coordinates = null,
                directPathDestination = null,
                displayGrid = true,
            )
        }
    }
    GlobeView(bitmap) {}
}
