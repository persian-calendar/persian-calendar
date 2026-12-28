@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.byagowi.persiancalendar.web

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
import com.byagowi.persiancalendar.shared.generated.resources.resume
import com.byagowi.persiancalendar.shared.generated.resources.stop
import com.byagowi.persiancalendar.ui.icons.material.filled.playArrowIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.stopIcon
import com.byagowi.persiancalendar.web.resources.dseg7classicminibolditalicsubset
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringResource
import com.byagowi.persiancalendar.web.resources.Res as WebRes

internal data class WebOrientation(val beta: Double, val gamma: Double, val heading: Double?, val rotation: Int)

internal fun canRequestOrientation(): Boolean =
    js("typeof window.DeviceOrientationEvent?.requestPermission === 'function'")

internal fun requestOrientation(onDenied: () -> Unit): Unit = js(
    """void window.DeviceOrientationEvent.requestPermission(true).then(
        status => { if (status !== 'granted') onDenied() }, () => onDenied()
    )""",
)

// Relative alpha has no north reference. Keep it out of the compass even when tilt is available.
private fun listen(onReading: (Double, Double, Double, Int) -> Unit): () -> Unit = js(
    """(() => {
        const read = e => {
            if (!Number.isFinite(e.beta) || !Number.isFinite(e.gamma)) return
            const heading = Number.isFinite(e.webkitCompassHeading) ? e.webkitCompassHeading :
                (e.absolute || e.type === 'deviceorientationabsolute') && Number.isFinite(e.alpha)
                    ? 360 - e.alpha : NaN
            onReading(e.beta, e.gamma, heading, screen.orientation?.angle ?? window.orientation ?? 0)
        }
        window.addEventListener('deviceorientationabsolute', read)
        window.addEventListener('deviceorientation', read)
        return () => {
            window.removeEventListener('deviceorientationabsolute', read)
            window.removeEventListener('deviceorientation', read)
        }
    })()""",
)

@Composable
internal fun rememberOrientation(stopped: Boolean): WebOrientation? {
    var reading by remember { mutableStateOf<WebOrientation?>(null) }
    DisposableEffect(stopped) {
        val remove = if (stopped) null else listen { beta, gamma, heading, rotation ->
            val north = if (heading.isFinite()) (heading + rotation).mod(360.0) else reading?.heading
            reading = WebOrientation(beta, gamma, north, rotation)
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
    val font = FontFamily(Font(WebRes.font.dseg7classicminibolditalicsubset))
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
