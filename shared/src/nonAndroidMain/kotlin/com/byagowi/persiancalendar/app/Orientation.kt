package com.byagowi.persiancalendar.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.dseg7classicminibolditalicsubset
import org.jetbrains.compose.resources.Font
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2

// Core Motion reports downward gravity. Reconstruct portrait beta and gamma for the level.
internal fun reportGravity(
    x: Double, y: Double, z: Double, heading: Double,
    onReading: (Double, Double, Double, Int) -> Unit,
) {
    onReading(asin((-y).coerceIn(-1.0, 1.0)) * 180 / PI, atan2(x, -z) * 180 / PI, heading, 0)
}

internal data class DeviceOrientation(val beta: Double, val gamma: Double, val heading: Double?, val rotation: Int)

@Composable
internal fun rememberOrientation(stopped: Boolean): DeviceOrientation? {
    var reading by remember { mutableStateOf<DeviceOrientation?>(null) }
    LifecycleResumeEffect(stopped) {
        val remove =
            if (stopped)
                null
            else
                listen { beta, gamma, heading, rotation ->
                    val north = if (heading.isFinite()) (heading + rotation).mod(360.0) else reading?.heading
                    reading = DeviceOrientation(beta, gamma, north, rotation)
                }
        onPauseOrDispose { remove?.invoke() }
    }
    return reading
}

internal val angleFont: FontFamily
    @Composable get() = FontFamily(Font(Res.font.dseg7classicminibolditalicsubset))
