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

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.runtime.MutableFloatState
import androidx.core.graphics.withRotation
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.ui.utils.dp
import com.byagowi.persiancalendar.ui.utils.getDrawableOrFallback
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class LevelView(
    resources: Resources,
    private val angleToShow1: MutableFloatState,
    private val angleToShow2: MutableFloatState,
    private val setShowTwoAngles: (Boolean) -> Unit,
    val invalidate: () -> Unit,
) {
    private val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).also {
        it.color = Color.BLACK
    }

    /**
     * Dimensions
     */
    private var minLevelX = 0
    private var maxLevelX = 0
    private var levelWidth = 0
    private var levelHeight = 0
    private var levelMinusBubbleWidth = 0
    private var levelMinusBubbleHeight = 0
    private var middleX = 0
    private var middleY = 0
    private var halfBubbleWidth = 0
    private var halfBubbleHeight = 0
    private var halfMarkerGap = 0
    private var minLevelY = 0
    private var maxLevelY = 0
    private var minBubble = 0
    private var maxBubble = 0
    private val markerThickness = resources.getDimensionPixelSize(R.dimen.marker_thickness)
    private val levelBorderWidth = resources.getDimensionPixelSize(R.dimen.level_border_width)
    private val levelBorderHeight = resources.getDimensionPixelSize(R.dimen.level_border_height)
    private val sensorGap = (5 * resources.dp).toInt()
    private var levelMaxDimension = 0

    /**
     * Angles
     */
    private var angle1 = 0f
    private var angle2 = 0f

    /**
     * Orientation
     */
    private var orientation: Orientation? = null
    private var lastTime: Long = 0
    private var lastTimeShowAngle: Long = 0
    private var angleX = 0.0
    private var angleY = 0.0
    private var x = 0.0
    private var y = 0.0

    /**
     * Drawables
     */
    private val level1D = resources.getDrawableOrFallback(R.drawable.level_1d)
    private val bubble1D = resources.getDrawableOrFallback(R.drawable.bubble_1d)
    private val marker1D = resources.getDrawableOrFallback(R.drawable.marker_1d)
    private val level2D = resources.getDrawableOrFallback(R.drawable.level_2d)
    private val bubble2D = resources.getDrawableOrFallback(R.drawable.bubble_2d)
    private val marker2D = resources.getDrawableOrFallback(R.drawable.marker_2d)

    /**
     * Speed adjustment
     */
    private var viscosityValue = 1.0

    private fun onOrientationChange(newOrientation: Orientation) {
        orientation = newOrientation
        setShowTwoAngles(newOrientation == Orientation.LANDING)
        middleX = width / 2
        middleY = height / 2
        when (newOrientation) {
            Orientation.LANDING -> {
                levelWidth = levelMaxDimension
                levelHeight = levelMaxDimension
            }

            Orientation.TOP, Orientation.BOTTOM, Orientation.LEFT, Orientation.RIGHT -> {
                levelWidth = width
                levelHeight = (levelWidth * LEVEL_ASPECT_RATIO).toInt()
            }
        }
        viscosityValue = levelWidth.toDouble()
        minLevelX = middleX - levelWidth / 2
        maxLevelX = middleX + levelWidth / 2
        minLevelY = middleY - levelHeight / 2
        maxLevelY = middleY + levelHeight / 2

        // Bubble
        halfBubbleWidth = (levelWidth * BUBBLE_WIDTH / 2).toInt()
        halfBubbleHeight = (halfBubbleWidth * BUBBLE_ASPECT_RATIO).toInt()
        val bubbleWidth = 2 * halfBubbleWidth
        val bubbleHeight = 2 * halfBubbleHeight
        maxBubble = (maxLevelY - bubbleHeight * BUBBLE_CROPPING).toInt()
        minBubble = maxBubble - bubbleHeight

        // Marker
        halfMarkerGap = (levelWidth * MARKER_GAP / 2).toInt()

        // Others
        levelMinusBubbleWidth = levelWidth - bubbleWidth - 2 * levelBorderWidth
        levelMinusBubbleHeight = levelHeight - bubbleHeight - 2 * levelBorderWidth

        // Positioning
        level1D.setBounds(minLevelX, minLevelY, maxLevelX, maxLevelY)
        level2D.setBounds(minLevelX, minLevelY, maxLevelX, maxLevelY)
        marker2D.setBounds(
            middleX - halfMarkerGap - markerThickness,
            middleY - halfMarkerGap - markerThickness,
            middleX + halfMarkerGap + markerThickness,
            middleY + halfMarkerGap + markerThickness,
        )
    }

    fun setOrientation(tilt: LevelTilt) {
        if (orientation != tilt.orientation) {
            onOrientationChange(tilt.orientation)
            x = (maxLevelX + minLevelX) / 2.0
            y = (maxLevelY + minLevelY) / 2.0
        }
        angle1 = abs(tilt.first).toFloat().coerceAtMost(99.9f)
        angle2 = abs(tilt.second ?: 0.0).toFloat().coerceAtMost(99.9f)
        angleX = tilt.x
        angleY = tilt.y
        onIsLevel(tilt.isLevel)
        invalidate()
    }

    var onIsLevel = fun(_: Boolean) {}

    var width = 0
    var height = 0
    fun updateSize(width: Int, height: Int) {
        this.width = width
        this.height = height
        levelMaxDimension = min(
            min(height, width),
            max(height, width) - 2 * sensorGap,
        )
        onOrientationChange(orientation ?: Orientation.LANDING)
        invalidate()
    }

    fun draw(canvas: Canvas) {
        val orientation = orientation ?: return

        // Update physics
        val currentTime = System.currentTimeMillis()
        val timeDiff = (currentTime - lastTime) / 1000.0
        lastTime = currentTime
        if (currentTime - lastTimeShowAngle > 500) {
            angleToShow1.floatValue = angle1
            angleToShow2.floatValue = angle2
            lastTimeShowAngle = currentTime
        }
        if (levelMinusBubbleWidth <= 0 || (orientation == Orientation.LANDING && levelMinusBubbleHeight <= 0)) return
        val posX = (2 * x - minLevelX - maxLevelX) / levelMinusBubbleWidth
        if (orientation == Orientation.LANDING) {
            val posY = (2 * y - minLevelY - maxLevelY) / levelMinusBubbleHeight
            y += (angleY - posY) * viscosityValue * timeDiff
        }
        x += (angleX - posX) * viscosityValue * timeDiff
        // In case of high latency
        // if the bubble has deviated too much
        // it is repositioned correctly
        if (orientation == Orientation.LANDING) {
            if (hypot(middleX - x, middleY - y) > levelMaxDimension / 2 - halfBubbleWidth) {
                x = (angleX * levelMinusBubbleWidth + minLevelX + maxLevelX) / 2
                y = (angleY * levelMinusBubbleHeight + minLevelY + maxLevelY) / 2
            }
        } else {
            if (x < minLevelX + halfBubbleWidth || x > maxLevelX - halfBubbleWidth) {
                x = (angleX * levelMinusBubbleWidth + minLevelX + maxLevelX) / 2
            }
        }
        if (orientation == Orientation.LANDING) {
            bubble2D.setBounds(
                (x - halfBubbleWidth).toInt(),
                (y - halfBubbleHeight).toInt(),
                (x + halfBubbleWidth).toInt(),
                (y + halfBubbleHeight).toInt(),
            )
            level2D.draw(canvas)
            bubble2D.draw(canvas)
            marker2D.draw(canvas)
            canvas.drawLine(
                minLevelX.toFloat(), middleY.toFloat(),
                (middleX - halfMarkerGap).toFloat(), middleY.toFloat(), infoPaint,
            )
            canvas.drawLine(
                (middleX + halfMarkerGap).toFloat(), middleY.toFloat(),
                maxLevelX.toFloat(), middleY.toFloat(), infoPaint,
            )
            canvas.drawLine(
                middleX.toFloat(), minLevelY.toFloat(),
                middleX.toFloat(), (middleY - halfMarkerGap).toFloat(), infoPaint,
            )
            canvas.drawLine(
                middleX.toFloat(), (middleY + halfMarkerGap).toFloat(),
                middleX.toFloat(), maxLevelY.toFloat(), infoPaint,
            )
        } else canvas.withRotation(
            orientation.rotation.toFloat(), middleX.toFloat(), middleY.toFloat(),
        ) {
            // Level
            level1D.draw(canvas)
            // Bubble
            canvas.clipRect(
                minLevelX + levelBorderWidth, minLevelY + levelBorderHeight,
                maxLevelX - levelBorderWidth, maxLevelY - levelBorderHeight,
            )
            bubble1D.setBounds(
                (x - halfBubbleWidth).toInt(), minBubble,
                (x + halfBubbleWidth).toInt(), maxBubble,
            )
            bubble1D.draw(canvas)
            // Marker
            marker1D.setBounds(
                middleX - halfMarkerGap - markerThickness, minLevelY,
                middleX - halfMarkerGap, maxLevelY,
            )
            marker1D.draw(canvas)
            marker1D.setBounds(
                middleX + halfMarkerGap, minLevelY,
                middleX + halfMarkerGap + markerThickness, maxLevelY,
            )
            marker1D.draw(canvas)
        }
    }

    companion object {
        private const val LEVEL_ASPECT_RATIO = 0.150
        private const val BUBBLE_WIDTH = 0.150
        private const val BUBBLE_ASPECT_RATIO = 1.000
        private const val BUBBLE_CROPPING = 0.500
        private const val MARKER_GAP = BUBBLE_WIDTH + 0.020
    }
}
