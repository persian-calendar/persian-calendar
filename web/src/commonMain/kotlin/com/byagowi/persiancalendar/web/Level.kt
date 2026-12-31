/*
 * Bubble geometry adapted from Android LevelView and OrientationProvider,
 * originally part of Level (https://github.com/avianey/Level).
 * Copyright (C) 2014 Antoine Vianey. Licensed under GPL-3.0-or-later.
 */
package com.byagowi.persiancalendar.web

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.centimeter
import com.byagowi.persiancalendar.shared.generated.resources.compass
import com.byagowi.persiancalendar.shared.generated.resources.exit_full_screen
import com.byagowi.persiancalendar.shared.generated.resources.full_screen
import com.byagowi.persiancalendar.shared.generated.resources.inch
import com.byagowi.persiancalendar.shared.generated.resources.level
import com.byagowi.persiancalendar.shared.generated.resources.navigate_up
import com.byagowi.persiancalendar.ui.common.AppBottomAppBar
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.icons.material.filled.arrowBackIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.exploreIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.fullscreenExitIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.fullscreenIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.syncAltIcon
import com.byagowi.persiancalendar.web.resources.enable_sensor
import com.byagowi.persiancalendar.web.resources.no_sensor
import com.byagowi.persiancalendar.web.resources.ruler
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import com.byagowi.persiancalendar.web.resources.Res as WebRes

@Composable
internal fun Level(onBack: () -> Unit) {
    var stopped by remember { mutableStateOf(false) }
    var flipped by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(false) }
    val sensor = rememberOrientation(stopped)
    var canEnable by remember { mutableStateOf(canRequestOrientation()) }
    val tilt = sensor?.levelTilt() ?: Tilt(0.0, 0.0)
    val centimeter = stringResource(Res.string.centimeter)
    val inch = stringResource(Res.string.inch)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (!fullscreen) Row(
                Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIconButton(arrowBackIcon, stringResource(Res.string.navigate_up), onClick = onBack)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.level), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(WebRes.string.ruler), style = MaterialTheme.typography.bodySmall)
                }
                val rotation by animateFloatAsState(if (flipped) 180f else 0f)
                AppIconButton(syncAltIcon, "$centimeter / $inch", Modifier.rotate(rotation)) { flipped = !flipped }
                AppIconButton(fullscreenIcon, stringResource(Res.string.full_screen)) { fullscreen = true }
            }
            Surface(
                Modifier.fillMaxSize(),
                shape = RoundedCornerShape(
                    topStart = if (fullscreen) 0.dp else 28.dp, topEnd = if (fullscreen) 0.dp else 28.dp,
                ),
            ) {
                Crossfade(flipped) { swapped -> LevelRulers(swapped, fullscreen, centimeter, inch) }
                Box(Modifier.fillMaxSize()) {
                    AppBottomAppBar(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        hideContainer = fullscreen,
                        overlay = {
                            if (sensor == null) {
                                if (canEnable && !stopped) {
                                    TextButton(onClick = { requestOrientation { canEnable = false } }) { Text(stringResource(WebRes.string.enable_sensor)) }
                                } else Text(stringResource(WebRes.string.no_sensor), style = MaterialTheme.typography.bodySmall)
                            } else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AngleDisplay(tilt.first.label(), "88.8")
                                    tilt.second?.let { AngleDisplay(it.label(), "88.8") }
                                }
                            }
                        },
                    ) {
                        if (!fullscreen) AppIconButton(exploreIcon, stringResource(Res.string.compass), onClick = onBack)
                        Spacer(Modifier.weight(1f))
                        StopButton(stopped) { stopped = it }
                    }
                }
            }
        }
        Bubble(tilt)
        if (fullscreen) FloatingActionButton(
            onClick = { fullscreen = false },
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 72.dp),
        ) { Icon(fullscreenExitIcon, stringResource(Res.string.exit_full_screen)) }
    }
}

private data class Tilt(val first: Double, val second: Double? = null, val rotation: Float = 0f)

private fun WebOrientation.levelTilt(): Tilt {
    // Transform gravity from the device's natural orientation to the current screen axes.
    val rad = PI / 180
    val gx = -sin(gamma * rad) * cos(beta * rad)
    val gy = sin(beta * rad)
    val gz = cos(gamma * rad) * cos(beta * rad)
    val x = gx * cos(rotation * rad) + gy * sin(rotation * rad)
    val y = gy * cos(rotation * rad) - gx * sin(rotation * rad)
    val pitch = -asin(y.coerceIn(-1.0, 1.0)) / rad
    val roll = atan2(x, gz) / rad
    return when {
        abs(pitch) >= 45 -> Tilt(atan2(x, abs(y)) / rad, rotation = if (pitch < 0) 0f else 180f)
        abs(roll) > 45 -> Tilt(pitch, rotation = if (roll > 0) 90f else -90f)
        else -> Tilt(pitch, roll)
    }
}

private fun Double.label(): String {
    val tenths = (abs(this) * 10).roundToInt().coerceAtMost(999)
    return (tenths / 10).toString().padStart(2, '0') + "." + tenths % 10
}

private val liquid = Color(0xffb1c800)

@Composable
private fun Bubble(tilt: Tilt) {
    fun displacement(angle: Double) = (sin(angle * PI / 180) / sin(PI / 4)).toFloat().coerceIn(-1f, 1f)
    val reverse = if (tilt.rotation == 180f || tilt.rotation == -90f) -1 else 1
    val x by animateFloatAsState(displacement(tilt.second ?: tilt.first) * reverse, spring(stiffness = 45f))
    val y by animateFloatAsState(if (tilt.second == null) 0f else displacement(tilt.first), spring(stiffness = 45f))
    Canvas(Modifier.fillMaxSize().padding(horizontal = 52.dp, vertical = 58.dp)) {
        val width = when {
            tilt.second != null -> min(size.minDimension, size.maxDimension - 10.dp.toPx())
            abs(tilt.rotation) == 90f -> size.height
            else -> size.width
        }
        val radius = width / 2
        val border = 5.dp.toPx()
        val bubble = (width * .075f).toInt().toFloat()
        val marker = (width * .085f).toInt().toFloat()
        val thickness = 3.dp.toPx()
        val travel = radius - border - bubble
        if (travel <= 0 || bubble <= 2.dp.toPx()) return@Canvas
        if (tilt.second != null) {
            val position = center + Offset(x, y) * (travel / hypot(x, y).coerceAtLeast(1f))
            drawCircle(Color.Black, radius)
            drawCircle(liquid, radius - border)
            drawCircle(Brush.radialGradient(listOf(Color.White, liquid), position, bubble * 1.4f),
                bubble - 2.dp.toPx(), position)
            drawCircle(Color(0xdd222222), marker + thickness / 2, style = Stroke(thickness))
            repeat(4) { i ->
                rotate(i * 90f) { drawLine(Color.Black, center + Offset(marker, 0f), center + Offset(radius, 0f)) }
            }
        } else rotate(tilt.rotation) {
            drawEdge(radius, bubble, marker, thickness, border, x * travel)
        }
    }
}

private fun DrawScope.drawEdge(radius: Float, bubble: Float, marker: Float, thickness: Float, border: Float, x: Float) {
    val top = center.y - bubble
    val bottom = center.y + bubble
    val left = center.x - radius
    val right = center.x + radius
    fun glass(dark: Color, light: Color) = Brush.verticalGradient(
        0f to dark, .34f to light, 1f to dark, startY = top, endY = bottom,
    )
    val frame = glass(Color.Black, Color(0xff666666))
    drawRect(frame, Offset(left, top), Size(radius * 2, bubble * 2))
    clipRect(left + border, top, right - border, bottom) {
        drawRect(glass(liquid, Color(0xffe9df00)))
        drawCircle(liquid, bubble, Offset(center.x + x, top))
        drawCircle(Color.White, bubble - 2.dp.toPx(), Offset(center.x + x, top - 2.dp.toPx()))
        drawRect(frame, Offset(center.x - marker - thickness, top), Size(thickness, bubble * 2))
        drawRect(frame, Offset(center.x + marker, top), Size(thickness, bubble * 2))
    }
}

@Composable
private fun LevelRulers(flipped: Boolean, fullscreen: Boolean, centimeter: String, inch: String) {
    val measure = rememberTextMeasurer()
    val style = LocalTextStyle.current.copy(fontSize = 16.8.sp, color = MaterialTheme.colorScheme.outline)
    Canvas(Modifier.fillMaxSize().padding(top = if (fullscreen) 0.dp else 28.dp)) {
        fun ruler(gap: Float, right: Boolean, unit: String, divisions: Int) {
            val edge = if (right) size.width else 0f
            repeat((size.height / gap * divisions).roundToInt()) { i ->
                val y = i * gap / divisions
                val width = when {
                    i % divisions == 0 -> {
                        val label = numeral.format(i / divisions) + if (i == 0) " $unit" else ""
                        val text = measure.measure(label, style)
                        val x = if (right) size.width - 30.dp.toPx() - text.size.width else 30.dp.toPx()
                        drawText(text, topLeft = Offset(x, y - text.size.height * if (fullscreen && i == 0) .25f else .5f))
                        25.dp
                    }
                    i % (divisions / 2) == 0 -> 15.dp
                    else -> 8.dp
                }.toPx()
                drawLine(style.color, Offset(edge, y), Offset(edge + if (right) -width else width, y), 1.dp.toPx())
            }
        }
        // Browsers do not expose physical panel DPI. Use Android's nominal density.
        val dpi = 160.dp.toPx()
        ruler(dpi, flipped, inch, 4)
        ruler(dpi / 2.54f, !flipped, centimeter, 10)
    }
}
