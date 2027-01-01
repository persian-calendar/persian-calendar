package com.byagowi.persiancalendar.utils

import android.content.Context
import android.content.SharedPreferences
import com.byagowi.persiancalendar.DEFAULT_BOLD_FONT
import com.byagowi.persiancalendar.DEFAULT_RED_HOLIDAYS
import com.byagowi.persiancalendar.DEFAULT_THEME_CYBERPUNK
import com.byagowi.persiancalendar.DEFAULT_THEME_GRADIENT
import com.byagowi.persiancalendar.MainApplication
import com.byagowi.persiancalendar.PREF_BOLD_FONT
import com.byagowi.persiancalendar.PREF_CUSTOM_FONT_NAME
import com.byagowi.persiancalendar.PREF_CUSTOM_IMAGE_NAME
import com.byagowi.persiancalendar.PREF_RED_HOLIDAYS
import com.byagowi.persiancalendar.PREF_SYSTEM_DARK_THEME
import com.byagowi.persiancalendar.PREF_SYSTEM_LIGHT_THEME
import com.byagowi.persiancalendar.PREF_THEME
import com.byagowi.persiancalendar.PREF_THEME_CYBERPUNK
import com.byagowi.persiancalendar.PREF_THEME_GRADIENT
import com.byagowi.persiancalendar.ui.theme.Theme

internal data class Appearance(
    val theme: Theme = Theme.SYSTEM_DEFAULT,
    val systemDarkTheme: Theme = Theme.DARK,
    val systemLightTheme: Theme = Theme.LIGHT,
    val isGradient: Boolean = DEFAULT_THEME_GRADIENT,
    val isCyberpunk: Boolean = DEFAULT_THEME_CYBERPUNK,
    val isRedHolidays: Boolean = DEFAULT_RED_HOLIDAYS,
    val isBoldFont: Boolean = DEFAULT_BOLD_FONT,
    val customFontName: String? = null,
    val customImageName: String? = null,
)

// Layout previews use a host application.
internal val Context.appearance get() = (applicationContext as? MainApplication)?.settings?.activeAppearance ?: Appearance()

internal fun SharedPreferences.readAppearance(): Appearance {
    fun theme(key: String, fallback: Theme): Theme {
        val saved = getString(key, null)
        return Theme.entries.find { it.key == saved && it != Theme.SYSTEM_DEFAULT } ?: fallback
    }

    return Appearance(
        theme = theme(PREF_THEME, Theme.SYSTEM_DEFAULT),
        systemDarkTheme = theme(PREF_SYSTEM_DARK_THEME, Theme.DARK),
        systemLightTheme = theme(PREF_SYSTEM_LIGHT_THEME, Theme.LIGHT),
        isGradient = getBoolean(PREF_THEME_GRADIENT, DEFAULT_THEME_GRADIENT),
        isCyberpunk = getBoolean(PREF_THEME_CYBERPUNK, DEFAULT_THEME_CYBERPUNK),
        isRedHolidays = getBoolean(PREF_RED_HOLIDAYS, DEFAULT_RED_HOLIDAYS),
        isBoldFont = getBoolean(PREF_BOLD_FONT, DEFAULT_BOLD_FONT),
        customFontName = getString(PREF_CUSTOM_FONT_NAME, null),
        customImageName = getString(PREF_CUSTOM_IMAGE_NAME, null),
    )
}
