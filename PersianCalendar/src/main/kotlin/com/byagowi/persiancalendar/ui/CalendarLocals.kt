package com.byagowi.persiancalendar.ui

import androidx.compose.runtime.compositionLocalWithComputedDefaultOf
import androidx.compose.ui.platform.LocalContext
import com.byagowi.persiancalendar.utils.appearance

internal val LocalAppearance = compositionLocalWithComputedDefaultOf {
    LocalContext.currentValue.appearance
}
