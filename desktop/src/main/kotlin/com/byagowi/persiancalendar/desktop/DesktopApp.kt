package com.byagowi.persiancalendar.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.byagowi.persiancalendar.app.CalendarApp
import com.byagowi.persiancalendar.app.CalendarState
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.noto_naskh_arabic_ui
import com.byagowi.persiancalendar.shared.generated.resources.noto_naskh_arabic_ui_bold
import com.byagowi.persiancalendar.shared.generated.resources.splash_icon
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource

internal fun CalendarState.handleKey(event: KeyEvent): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    val key = when (event.key) {
        Key.Escape -> "Escape"
        Key.F -> "f"
        Key.W -> "w"
        Key.M -> "m"
        Key.Y -> "y"
        Key.A -> "a"
        Key.DirectionLeft -> "ArrowLeft"
        Key.DirectionRight -> "ArrowRight"
        Key.PageUp -> "PageUp"
        Key.PageDown -> "PageDown"
        else -> return false
    }
    return shortcut(key, event.isCtrlPressed || event.isMetaPressed, event.isShiftPressed || event.isAltPressed)
}

@Composable
internal fun desktopIcon() = painterResource(Res.drawable.splash_icon)

@Composable
internal fun DesktopApp(state: CalendarState, enableTransparency: Boolean) {
    val dark = isSystemInDarkTheme()
    SideEffect { state.systemDark = dark }
    val family = FontFamily(
        Font(Res.font.noto_naskh_arabic_ui),
        Font(Res.font.noto_naskh_arabic_ui_bold, FontWeight.Bold),
    )
    CalendarApp(state, family, enableTransparency)
}
