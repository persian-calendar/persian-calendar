package com.byagowi.persiancalendar.ui

import android.content.Context
import android.os.Build
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.getSystemService
import com.byagowi.persiancalendar.utils.logException

internal val Context.touchExplorationEnabled: Boolean
    get() = getSystemService<AccessibilityManager>()?.let { it.isEnabled && it.isTouchExplorationEnabled } == true

internal val Context.highTextContrastEnabled: Boolean
    get() {
        val manager = getSystemService<AccessibilityManager>() ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= 36) {
                manager.isHighContrastTextEnabled
            } else {
                manager.javaClass.getMethod("isHighTextContrastEnabled").invoke(manager) as? Boolean
            }
        }.onFailure(logException).getOrNull() == true
    }

@Composable
@ReadOnlyComposable
internal fun touchExplorationEnabled() =
    (LocalActivity.current as? BaseActivity)?.touchExploration ?: LocalContext.current.touchExplorationEnabled

@Composable
@ReadOnlyComposable
internal fun highTextContrastEnabled() =
    (LocalActivity.current as? BaseActivity)?.highTextContrast ?: LocalContext.current.highTextContrastEnabled
