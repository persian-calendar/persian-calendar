/*
 * Bubble geometry adapted from Android LevelView and OrientationProvider,
 * originally part of Level (https://github.com/avianey/Level).
 * Copyright (C) 2014 Antoine Vianey. Licensed under GPL-3.0-or-later.
 */
package com.byagowi.persiancalendar.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.enable_sensor
import com.byagowi.persiancalendar.shared.generated.resources.exit_full_screen
import com.byagowi.persiancalendar.shared.generated.resources.level
import com.byagowi.persiancalendar.shared.generated.resources.navigate_up
import com.byagowi.persiancalendar.shared.generated.resources.no_sensor
import com.byagowi.persiancalendar.shared.generated.resources.ruler
import com.byagowi.persiancalendar.ui.common.AppFloatingActionButton
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.StopButton
import com.byagowi.persiancalendar.ui.icons.material.filled.arrowBackIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.fullscreenExitIcon
import com.byagowi.persiancalendar.ui.level.LevelActions
import com.byagowi.persiancalendar.ui.level.LevelContent
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun Level(onBack: () -> Unit) {
    var stopped by remember { mutableStateOf(false) }
    var flipped by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(false) }
    val sensor = rememberOrientation(stopped)
    var canEnable by remember { mutableStateOf(canRequestOrientation()) }
    val tilt = sensor?.levelTilt() ?: Tilt(0.0, 0.0)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (!fullscreen) AppTopBar(
                navigationIcon = {
                    AppIconButton(arrowBackIcon, stringResource(Res.string.navigate_up), onClick = onBack)
                },
                title = {
                    Column {
                        Text(stringResource(Res.string.level), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(Res.string.ruler), style = MaterialTheme.typography.bodySmall)
                    }
                },
                actions = { LevelActions(flipped, { flipped = !flipped }, { fullscreen = true }) },
            )
            Surface(
                Modifier.fillMaxSize(),
                shape = RoundedCornerShape(
                    topStart = if (fullscreen) 0.dp else 28.dp, topEnd = if (fullscreen) 0.dp else 28.dp,
                ),
            ) {
                LevelContent(
                    flipped = flipped,
                    fullscreen = fullscreen,
                    // Browser and desktop windows do not expose physical panel DPI.
                    dpi = with(LocalDensity.current) { 160.dp.toPx() },
                    numeral = numeral,
                    topPadding = 28.dp,
                    openCompass = onBack,
                    angles = {
                        if (sensor == null) {
                            if (canEnable && !stopped) {
                                TextButton(onClick = { requestOrientation { canEnable = false } }) { Text(stringResource(Res.string.enable_sensor)) }
                            } else Text(stringResource(Res.string.no_sensor), style = MaterialTheme.typography.bodySmall)
                        } else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AngleDisplay(tilt.first.label(), "88.8")
                                tilt.second?.let { AngleDisplay(it.label(), "88.8") }
                            }
                        }
                    },
                ) { StopButton(stopped) { stopped = it } }
            }
        }
        Bubble(tilt)
        if (fullscreen) AppFloatingActionButton(
            onClick = { fullscreen = false },
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 72.dp),
        ) { Icon(fullscreenExitIcon, stringResource(Res.string.exit_full_screen)) }
    }
}

internal data class Tilt(val first: Double, val second: Double? = null, val rotation: Float = 0f)

internal fun DeviceOrientation.levelTilt(): Tilt {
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
