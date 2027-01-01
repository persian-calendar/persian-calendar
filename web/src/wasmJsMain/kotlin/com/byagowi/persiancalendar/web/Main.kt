package com.byagowi.persiancalendar.web

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.ComposeViewport
import com.byagowi.persiancalendar.app.CalendarApp
import com.byagowi.persiancalendar.app.browserCalendarState
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.noto_naskh_arabic_ui
import com.byagowi.persiancalendar.shared.generated.resources.noto_naskh_arabic_ui_bold
import com.byagowi.persiancalendar.shared.generated.resources.notosanssymbolsregularzodiacsubset
import com.byagowi.persiancalendar.shared.generated.resources.planet_symbols
import com.byagowi.persiancalendar.shared.generated.resources.roboto_latin
import com.byagowi.persiancalendar.ui.common.LocalTooltipAltPressed
import kotlinx.browser.window
import org.jetbrains.compose.resources.preloadFont
import org.w3c.dom.events.KeyboardEvent

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val state = browserCalendarState()
    var altPressed by mutableStateOf(false)
    for (type in listOf("keydown", "keyup")) {
        window.addEventListener(type, { event ->
            if (event is KeyboardEvent) altPressed = event.altKey
        }, true)
    }
    window.addEventListener("blur", { altPressed = false })
    ComposeViewport {
        val regular by preloadFont(Res.font.noto_naskh_arabic_ui)
        val bold by preloadFont(Res.font.noto_naskh_arabic_ui_bold, FontWeight.Bold)
        val latin by preloadFont(Res.font.roboto_latin)
        val planets by preloadFont(Res.font.planet_symbols)
        val zodiac by preloadFont(Res.font.notosanssymbolsregularzodiacsubset)
        // Register fallback glyphs with Skia before the first text layout.
        val resolver = LocalFontFamilyResolver.current
        for (font in listOf(latin, planets, zodiac)) {
            resolver.resolve(FontFamily(font ?: return@ComposeViewport))
        }
        val family = FontFamily(regular ?: return@ComposeViewport, bold ?: return@ComposeViewport)
        CompositionLocalProvider(LocalTooltipAltPressed provides altPressed) {
            CalendarApp(state, family)
        }
    }
}
