package com.byagowi.persiancalendar.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.dseg7classicminibolditalicsubset
import com.byagowi.persiancalendar.shared.generated.resources.resume
import com.byagowi.persiancalendar.shared.generated.resources.stop
import com.byagowi.persiancalendar.ui.icons.material.filled.playArrowIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.stopIcon
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringResource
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
    DisposableEffect(stopped) {
        val remove = if (stopped) null else listen { beta, gamma, heading, rotation ->
            val north = if (heading.isFinite()) (heading + rotation).mod(360.0) else reading?.heading
            reading = DeviceOrientation(beta, gamma, north, rotation)
        }
        onDispose { remove?.invoke() }
    }
    return reading
}

@Composable
internal fun StopButton(isStopped: Boolean, onIsStoppedChange: (Boolean) -> Unit) {
    FloatingActionButton(onClick = { onIsStoppedChange(!isStopped) }) {
        Icon(
            if (isStopped) playArrowIcon else stopIcon,
            stringResource(if (isStopped) Res.string.resume else Res.string.stop),
        )
    }
}

@Composable
internal fun AngleDisplay(value: String, background: String = "888", modifier: Modifier = Modifier) {
    val font = FontFamily(Font(Res.font.dseg7classicminibolditalicsubset))
    val style = TextStyle(fontFamily = font, fontSize = with(LocalDensity.current) { 20.dp.toSp() })
    val shape = RoundedCornerShape(4.dp)
    val glass = Brush.verticalGradient(0f to Color(0xff666666), .34f to Color.Black, 1f to Color.Black)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier.clearAndSetSemantics { contentDescription = "$value°" }
                .height(36.dp).border(1.dp, Color(0xff333333), shape).background(glass, shape)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(background, color = Color(0x44ffffff), style = style)
            Text(value.padStart(background.length, '!'), color = Color.Green, style = style)
        }
    }
}
