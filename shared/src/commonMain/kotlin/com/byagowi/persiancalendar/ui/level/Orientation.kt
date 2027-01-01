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

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

enum class Orientation(val reverse: Int, val rotation: Int) {
    LANDING(1, 0),
    TOP(1, 0),
    RIGHT(1, 90),
    BOTTOM(-1, 180),
    LEFT(-1, -90);

    fun isLevel(pitch: Float, roll: Float, balance: Float, sensibility: Float) =
        when (this) {
            BOTTOM, TOP -> {
                balance <= sensibility && balance >= -sensibility
            }
            LANDING -> {
                roll <= sensibility && roll >= -sensibility &&
                    (abs(pitch) <= sensibility || abs(pitch) >= 180 - sensibility)
            }

            LEFT, RIGHT -> {
                abs(pitch) <= sensibility || abs(pitch) >= 180 - sensibility
            }
        }
}

// Identical accelerometer samples must not invalidate Compose state.
data class LevelTilt(private val pitch: Double, private val roll: Double, private val balance: Double) {
    val orientation =
        when {
            pitch in -135.0..-45.0 -> Orientation.TOP
            pitch in 45.0..135.0 -> Orientation.BOTTOM
            roll > 45 -> Orientation.RIGHT
            roll < -45 -> Orientation.LEFT
            else -> Orientation.LANDING
        }
    val first = if (orientation == Orientation.TOP || orientation == Orientation.BOTTOM) balance else pitch
    val second = roll.takeIf { orientation == Orientation.LANDING }
    val rotation = orientation.rotation.toFloat()
    val isLevel = orientation.isLevel(pitch.toFloat(), roll.toFloat(), balance.toFloat(), .8f)
    val x: Double
    val y: Double

    init {
        fun displacement(degrees: Double) = (sin(degrees * PI / 180) / sin(PI / 4)).coerceIn(-1.0, 1.0)
        val dx = displacement(second ?: first)
        val dy = if (second == null) 0.0 else displacement(first)
        // Preserve Android's diagonal travel limit inside the circular level.
        val scale = if (dx == 0.0 || dy == 0.0) 1.0 else max(abs(dx), abs(dy)) / hypot(dx, dy)
        x = dx * scale * orientation.reverse
        y = dy * scale
    }
}

class LevelFeedback {
    private var wasLevel = false
    private var lastEntry: Long? = null

    fun shouldVibrate(isLevel: Boolean, nowMillis: Long): Boolean {
        if (wasLevel == isLevel) return false
        wasLevel = isLevel
        if (!isLevel) return false
        val previous = lastEntry
        lastEntry = nowMillis
        return previous == null || nowMillis - previous > 2000
    }
}
