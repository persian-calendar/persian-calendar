package com.byagowi.persiancalendar.ui.compass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.east
import com.byagowi.persiancalendar.shared.generated.resources.north
import com.byagowi.persiancalendar.shared.generated.resources.south
import com.byagowi.persiancalendar.shared.generated.resources.west
import org.jetbrains.compose.resources.stringResource
import kotlin.math.cbrt
import kotlin.math.min

@Composable
fun compassDirections(numeral: Numeral): List<String> =
    (0..<24).map {
        when {
            it == 0 -> stringResource(Res.string.north)
            it == 6 -> stringResource(Res.string.east)
            it == 12 -> stringResource(Res.string.south)
            it == 18 -> stringResource(Res.string.west)
            it % 3 == 0 -> numeral.format(it * 15) + "°" // Draw the text every alternate 45deg
            else -> ""
        }
    }

fun compassRadius(cx: Float, cy: Float) = min(cx, cy) * 11f / 12

@Composable
fun rememberCompassNeedle() = remember { Path() }

inline fun DrawScope.drawCompassDial(
    needle: Path,
    angle: Float,
    zoom: Float,
    drawLabel: DrawScope.(Int, Offset) -> Unit,
) {
    val radius = compassRadius(center.x, center.y)
    val stroke = Stroke(.5.dp.toPx())
    rotate(-angle) {
        drawCircle(Color.Gray, radius, style = stroke)
        drawCircle(Color.Gray, radius * .975f, style = stroke)
        repeat(24) { index ->
            rotate(15f * index) {
                drawLine(Color.Gray, center - Offset(0f, radius), center - Offset(0f, radius * .975f))
                if (index % 3 == 0) drawLabel(index, center - Offset(0f, radius * .85f))
            }
        }
        val r = radius / 12
        needle.apply {
            rewind()
            moveTo(center.x, center.y - radius)
            lineTo(center.x - r, center.y)
            arcTo(Rect(center, r), 180f, -180f, false)
            close()
        }
        drawPath(needle, Color.Red, alpha = (100 * cbrt(zoom) / 255).coerceIn(0f, 1f))
    }
}
