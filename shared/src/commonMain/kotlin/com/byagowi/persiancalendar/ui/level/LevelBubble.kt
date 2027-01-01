/*
 * This file was originally a part of Level (an Android Bubble Level).
 * <https://github.com/avianey/Level>
 *
 * Copyright (C) 2014 Antoine Vianey
 *
 * Level is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Level is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Level. If not, see <https://www.gnu.org/licenses/>
 */
package com.byagowi.persiancalendar.ui.level

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.ui.common.AngleDisplay
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun LevelAngles(tilt: LevelTilt, font: FontFamily) {
    val latest by rememberUpdatedState(tilt)
    var displayed by remember(tilt.orientation) { mutableStateOf(tilt) }
    // Keep rapidly changing sensor readings legible.
    LaunchedEffect(tilt.orientation) {
        snapshotFlow { latest }.collect {
            displayed = it
            delay(500)
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AngleDisplay(displayed.first.label(), font, background = "88.8")
            displayed.second?.let { AngleDisplay(it.label(), font, background = "88.8") }
        }
    }
}

private fun Double.label(): String {
    val tenths = (abs(this) * 10).roundToInt().coerceAtMost(999)
    return (tenths / 10).toString().padStart(2, '0') + "." + tenths % 10
}

private val liquid = Color(0xffb1c800)

@Composable
internal fun LevelBubble(tilt: LevelTilt) {
    val x by animateFloatAsState(tilt.x.toFloat(), spring(stiffness = 45f))
    val y by animateFloatAsState(tilt.y.toFloat(), spring(stiffness = 45f))
    Canvas(Modifier.fillMaxSize()) {
        val width =
            when {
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
        } else {
            rotate(tilt.rotation) {
                drawEdge(radius, bubble, marker, thickness, border, x * travel)
            }
        }
    }
}

private fun DrawScope.drawEdge(radius: Float, bubble: Float, marker: Float, thickness: Float, border: Float, x: Float) {
    val top = center.y - bubble
    val bottom = center.y + bubble
    val left = center.x - radius
    val right = center.x + radius

    fun glass(dark: Color, light: Color) =
        Brush.verticalGradient(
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
