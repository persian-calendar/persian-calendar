package com.byagowi.persiancalendar.shared

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import com.byagowi.persiancalendar.app.CalendarApp
import com.byagowi.persiancalendar.app.CalendarState
import com.byagowi.persiancalendar.app.DeviceCalendar
import com.byagowi.persiancalendar.app.applyLanguage

fun MainViewController() =
    ComposeUIViewController {
        val state = remember { CalendarState().also { applyLanguage(it.language, it.rtl) } }
        DeviceCalendar(state)
        CalendarApp(state)
    }
