package com.byagowi.persiancalendar.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.byagowi.persiancalendar.desktop.windows.DwmApi
import com.byagowi.persiancalendar.web.CalendarState
import com.byagowi.persiancalendar.web.DesktopApp
import com.byagowi.persiancalendar.web.desktopIcon
import com.byagowi.persiancalendar.web.desktopTitle
import com.byagowi.persiancalendar.web.handleKey
import java.util.Locale

fun main() {
    System.setProperty("apple.awt.application.appearance", "system")
    // Experimental transparency requires an undecorated window.
    val enableTransparency = false
    val calendar = CalendarState()
    Locale.setDefault(Locale.forLanguageTag(calendar.language))
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = desktopTitle,
            icon = desktopIcon(),
            state = rememberWindowState(width = 1080.dp, height = 760.dp),
            transparent = enableTransparency,
            undecorated = enableTransparency,
            onKeyEvent = calendar::handleKey,
        ) {
            LaunchedEffect(calendar.dark) {
                DwmApi.applyWindowsDarkMode(window, isDark = calendar.dark)
                if (enableTransparency) {
                    DwmApi.applyBackdrop(window, DwmApi.DWM_SYSTEMBACKDROP_TYPE.DWMSBT_TRANSIENTWINDOW)
                }
            }
            DesktopApp(calendar, enableTransparency)
        }
    }
}
