package com.byagowi.persiancalendar.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.byagowi.persiancalendar.global.dreamNoise
import com.byagowi.persiancalendar.ui.common.PatternDrawable
import com.byagowi.persiancalendar.ui.theme.SystemTheme
import com.byagowi.persiancalendar.utils.logException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun DreamContent(
    modifier: Modifier = Modifier,
    finish: () -> Unit,
) {
    val isNightMode = isSystemInDarkTheme()
    val density = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme
    val patternDrawable =
        remember(key1 = isNightMode, key2 = colorScheme) {
            PatternDrawable(
                preferredTintColor = colorScheme.primary,
                darkBaseColor = isNightMode,
                dp = with(density) { 1.dp.toPx() },
            )
        }
    val direction = remember { listOf(1, -1).random() }
    val infiniteTransition = rememberInfiniteTransition()
    val animationSpec =
        infiniteRepeatable<Float>(
            animation = tween(durationMillis = 360_000, easing = LinearEasing),
        )
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f, animationSpec = animationSpec,
    )
    Canvas(
        modifier =
            modifier
                .clickable(indication = null, interactionSource = null, onClick = finish)
                .onSizeChanged { patternDrawable.setSize(it.width, it.height) }
                .fillMaxSize(),
    ) {
        drawIntoCanvas { patternDrawable.draw(it, rotation * direction) }
    }
    if (dreamNoise) {
        val samples by produceState<ShortArray?>(null) {
            value = withContext(Dispatchers.Default) { brownNoiseSamples() }
        }
        samples?.let { buffer ->
            LifecycleResumeEffect(buffer) {
                val track = runCatching { startBrownNoise(buffer) }.onFailure(logException).getOrNull()
                onPauseOrDispose { track?.releaseSafely() }
            }
        }
    }
}

@Preview
@Composable
internal fun DreamContentPreview() = SystemTheme { DreamContent {} }

private fun AudioTrack.releaseSafely() {
    runCatching { release() }.onFailure(logException)
}

private const val noiseSampleRate = 22_050

internal fun brownNoiseSamples(random: Random = Random.Default): ShortArray {
    // Brown noise https://github.com/zacharydenton/noise.js/blob/master/noise.js#L45
    var previous = 0.0
    return ShortArray(noiseSampleRate * 10) {
        previous = ((random.nextDouble() * 2 - 1) * .02 + previous) / 1.02
        (previous * Short.MAX_VALUE).toInt().toShort()
    }
}

private fun startBrownNoise(buffer: ShortArray): AudioTrack? {
    val audioTrack =
        AudioTrack
            .Builder()
            .setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .also {
                        it.setUsage(AudioAttributes.USAGE_MEDIA)
                        it.setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    }.build(),
            ).setAudioFormat(
                AudioFormat
                    .Builder()
                    .also {
                        it.setSampleRate(noiseSampleRate)
                        it.setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        it.setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    }.build(),
            ).setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
    return runCatching {
        val written = audioTrack.write(buffer, 0, buffer.size)
        check(written == buffer.size) { "Brown noise write returned $written of ${buffer.size} samples" }
        val status = audioTrack.setLoopPoints(0, written, -1)
        check(status == AudioTrack.SUCCESS) { "Brown noise loop setup failed ($status)" }
        audioTrack.play()
        audioTrack
    }.onFailure {
        audioTrack.releaseSafely()
        logException(it)
    }.getOrNull()
}
