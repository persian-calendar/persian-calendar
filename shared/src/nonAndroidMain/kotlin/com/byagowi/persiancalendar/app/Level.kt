/*
 * Bubble geometry adapted from Android LevelView and OrientationProvider,
 * originally part of Level (https://github.com/avianey/Level).
 * Copyright (C) 2014 Antoine Vianey. Licensed under GPL-3.0-or-later.
 */
package com.byagowi.persiancalendar.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.enable_sensor
import com.byagowi.persiancalendar.shared.generated.resources.no_sensor
import com.byagowi.persiancalendar.ui.common.NavigationArrow
import com.byagowi.persiancalendar.ui.level.LevelFeedback
import com.byagowi.persiancalendar.ui.level.LevelScreenContent
import com.byagowi.persiancalendar.ui.level.LevelTilt
import com.byagowi.persiancalendar.ui.utils.performConfirm
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.TimeSource

@Composable
internal fun Level(onBack: () -> Unit) {
    var stopped by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(false) }
    val sensor = rememberOrientation(stopped)
    var canEnable by remember { mutableStateOf(canRequestOrientation()) }
    val tilt = sensor?.levelTilt() ?: LevelTilt(0.0, 0.0, 0.0)
    if (sensor != null && !stopped) {
        val haptic = LocalHapticFeedback.current
        val feedback = remember { LevelFeedback() }
        val start = remember { TimeSource.Monotonic.markNow() }
        LaunchedEffect(tilt.isLevel) {
            if (feedback.shouldVibrate(tilt.isLevel, start.elapsedNow().inWholeMilliseconds)) {
                haptic.performConfirm()
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        LevelScreenContent(
            fullscreen = fullscreen,
            onFullscreenChange = { fullscreen = it },
            stopped = stopped,
            onStoppedChange = { stopped = it },
            // Logical density is an estimate on platforms without physical panel DPI.
            dpi = with(LocalDensity.current) { 160.dp.toPx() },
            numeral = numeral,
            openCompass = onBack,
            navigationIcon = {
                NavigationArrow(1f, action = onBack)
            },
            tilt = tilt,
            angleFont = angleFont,
            sensorStatus =
                if (sensor != null)
                    null
                else
                    ({
                        if (canEnable && !stopped) {
                            TextButton(onClick = { requestOrientation { canEnable = false } }) {
                                Text(stringResource(Res.string.enable_sensor))
                            }
                        } else {
                            Text(stringResource(Res.string.no_sensor), style = MaterialTheme.typography.bodySmall)
                        }
                    }),
        )
    }
}

internal fun DeviceOrientation.levelTilt(): LevelTilt {
    // Transform gravity from the device's natural orientation to the current screen axes.
    val rad = PI / 180
    val gx = -sin(gamma * rad) * cos(beta * rad)
    val gy = sin(beta * rad)
    val gz = cos(gamma * rad) * cos(beta * rad)
    val x = gx * cos(rotation * rad) + gy * sin(rotation * rad)
    val y = gy * cos(rotation * rad) - gx * sin(rotation * rad)
    val pitch = -asin(y.coerceIn(-1.0, 1.0)) / rad
    val roll = atan2(x, gz) / rad
    return LevelTilt(pitch, roll, atan2(x, abs(y)) / rad)
}
