package com.byagowi.persiancalendar.ui.utils

import androidx.compose.animation.BoundsTransform
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize

val appBoundsTransform: BoundsTransform
    @Composable get() {
        val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Rect>()
        return BoundsTransform { _, _ -> spec }
    }

val appContentSizeAnimationSpec
    @Composable get() = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

// Common alpha value to blend a component with its background
const val AppBlendAlpha = .75f

// analogous to compat's listPreferredItemPaddingLeft/Right, it's in .dp
const val ItemWidth = 100f

// Plain items in settings should have this horizontal padding
const val SettingsHorizontalPaddingItem = 24

// Clickable items in settings should have this height
const val SettingsItemHeight = SettingsHorizontalPaddingItem * 2
