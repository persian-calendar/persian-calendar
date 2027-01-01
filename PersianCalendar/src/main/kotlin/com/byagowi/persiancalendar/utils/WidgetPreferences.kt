package com.byagowi.persiancalendar.utils

import android.content.SharedPreferences
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.core.graphics.toColorInt
import com.byagowi.persiancalendar.DEFAULT_CENTER_ALIGN_WIDGETS
import com.byagowi.persiancalendar.DEFAULT_SELECTED_WIDGET_BACKGROUND_COLOR
import com.byagowi.persiancalendar.DEFAULT_SELECTED_WIDGET_TEXT_COLOR
import com.byagowi.persiancalendar.DEFAULT_WIDGET_CLOCK
import com.byagowi.persiancalendar.DEFAULT_WIDGET_CUSTOMIZATIONS
import com.byagowi.persiancalendar.DEFAULT_WIDGET_TRANSPARENCY
import com.byagowi.persiancalendar.PREF_CENTER_ALIGN_WIDGETS
import com.byagowi.persiancalendar.PREF_SELECTED_WIDGET_BACKGROUND_COLOR
import com.byagowi.persiancalendar.PREF_SELECTED_WIDGET_TEXT_COLOR
import com.byagowi.persiancalendar.PREF_WHAT_TO_SHOW_WIDGETS
import com.byagowi.persiancalendar.PREF_WIDGETS_PREFER_SYSTEM_COLORS
import com.byagowi.persiancalendar.PREF_WIDGET_CLOCK
import com.byagowi.persiancalendar.PREF_WIDGET_TRANSPARENCY
import com.byagowi.persiancalendar.ui.theme.Theme

internal data class WidgetPreferences(
    val clock: Boolean = DEFAULT_WIDGET_CLOCK,
    val center: Boolean = DEFAULT_CENTER_ALIGN_WIDGETS,
    val contents: Set<String> = DEFAULT_WIDGET_CUSTOMIZATIONS,
    private val preferDynamicColors: Boolean = false,
    val transparency: Float = DEFAULT_WIDGET_TRANSPARENCY,
    val textColor: Int = DEFAULT_SELECTED_WIDGET_TEXT_COLOR,
    val backgroundColor: Int = DEFAULT_SELECTED_WIDGET_BACKGROUND_COLOR,
) {
    val dynamicColors: Boolean
        @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S) get() =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && preferDynamicColors
}

internal fun SharedPreferences.readWidgetPreferences(theme: Theme) = WidgetPreferences(
    clock = getBoolean(PREF_WIDGET_CLOCK, DEFAULT_WIDGET_CLOCK),
    center = getBoolean(PREF_CENTER_ALIGN_WIDGETS, DEFAULT_CENTER_ALIGN_WIDGETS),
    contents = getStringSet(PREF_WHAT_TO_SHOW_WIDGETS, null) ?: DEFAULT_WIDGET_CUSTOMIZATIONS,
    preferDynamicColors = theme.isDynamicColors && getBoolean(PREF_WIDGETS_PREFER_SYSTEM_COLORS, true),
    transparency = getFloat(PREF_WIDGET_TRANSPARENCY, DEFAULT_WIDGET_TRANSPARENCY),
    textColor = widgetTextColor(),
    backgroundColor = widgetBackgroundColor(),
)

internal fun SharedPreferences.widgetTextColor(suffix: String = "") =
    widgetColor(PREF_SELECTED_WIDGET_TEXT_COLOR + suffix, DEFAULT_SELECTED_WIDGET_TEXT_COLOR)

internal fun SharedPreferences.widgetBackgroundColor(suffix: String = "") =
    widgetColor(PREF_SELECTED_WIDGET_BACKGROUND_COLOR + suffix, DEFAULT_SELECTED_WIDGET_BACKGROUND_COLOR)

private fun SharedPreferences.widgetColor(key: String, fallback: Int): Int =
    getString(key, null)?.let { runCatching { it.toColorInt() }.onFailure(logException).getOrNull() } ?: fallback
