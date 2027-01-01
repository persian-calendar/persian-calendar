package com.byagowi.persiancalendar.ui.settings.wallpaper

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.byagowi.persiancalendar.PREF_DREAM_NOISE
import com.byagowi.persiancalendar.service.DreamContent
import com.byagowi.persiancalendar.ui.preferencesUpdateToken
import com.byagowi.persiancalendar.ui.settings.SettingsSwitch
import com.byagowi.persiancalendar.ui.settings.widgetnotification.BaseConfigurationActivity
import com.byagowi.persiancalendar.utils.dreamNoise
import com.byagowi.persiancalendar.utils.preferences

class ScreensaverConfigurationActivity : BaseConfigurationActivity() {
    @Composable
    override fun ColumnScope.Settings() {
        SettingsSwitch(
            key = PREF_DREAM_NOISE,
            value = preferencesUpdateToken.let { preferences.dreamNoise },
            title = "🔊🔊🔊",
        )
    }

    @Composable
    override fun Background() = DreamContent(noise = preferencesUpdateToken.let { preferences.dreamNoise }) {}
}
