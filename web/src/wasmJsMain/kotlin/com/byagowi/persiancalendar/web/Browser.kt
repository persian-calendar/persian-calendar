@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.byagowi.persiancalendar.web

import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.window.ComposeViewport
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.noto_naskh_arabic_ui
import com.byagowi.persiancalendar.shared.generated.resources.noto_naskh_arabic_ui_bold
import com.byagowi.persiancalendar.shared.generated.resources.notosanssymbolsregularzodiacsubset
import com.byagowi.persiancalendar.shared.generated.resources.planet_symbols
import com.byagowi.persiancalendar.shared.generated.resources.roboto_latin
import kotlinx.browser.document
import kotlinx.browser.localStorage
import kotlinx.browser.window
import org.jetbrains.compose.resources.preloadFont

internal actual val isBrowser = true
internal actual fun getItem(key: String) = localStorage.getItem(key)
internal actual fun setItem(key: String, value: String) = localStorage.setItem(key, value)
internal actual fun removeItem(key: String) = localStorage.removeItem(key)
internal actual fun storageKeys() = List(localStorage.length) { localStorage.key(it).orEmpty() }
internal actual fun setTitle(title: String) { document.title = title }
internal actual fun currentPath() = window.location.hash.drop(1)
internal actual fun CalendarState.navigateTo(target: String) {
    window.location.hash = target
    updateRoute(currentPath())
}

internal actual fun CalendarState.pushPage(target: String) {
    window.history.pushState(target.toJsString(), "", "#$target")
    updateRoute(currentPath())
}

internal actual fun CalendarState.back(parent: String) {
    // A direct link may have a different site behind it in browser history.
    if (window.history.state?.toString() == currentPath()) window.history.back()
    else window.location.replace("#$parent")
}

internal actual val printCalendar: (() -> Unit)? = { window.print() }

internal actual fun zones(): String = js("Intl.supportedValuesOf('timeZone').join(',')")

internal actual fun offsetMinutes(zone: String, millis: Double): Int = js(
    """{
        const parts = new Intl.DateTimeFormat('en-US', { timeZone: zone, timeZoneName: 'longOffset' })
            .formatToParts(new Date(millis));
        const name = parts.find(p => p.type === 'timeZoneName').value;
        return name === 'GMT' ? 0 : (name[3] === '-' ? -1 : 1) * (Number(name.slice(4,6)) * 60 + Number(name.slice(7)));
    }"""
)

internal actual fun localDate(): String = js("new Date().toLocaleDateString('sv-SE')")

internal actual fun localZone(): String = js("Intl.DateTimeFormat().resolvedOptions().timeZone")

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val state = CalendarState()
    applyLanguage(state.language, state.rtl)
    window.addEventListener("languagechange", { event ->
        if (event.isTrusted) applyLanguage(state.language, state.rtl)
    })
    val scheme = window.matchMedia("(prefers-color-scheme: dark)")
    state.systemDark = scheme.matches
    scheme.addEventListener("change", { state.systemDark = scheme.matches })
    window.onhashchange = { state.updateRoute(currentPath()) }
    window.onkeydown = { event ->
        if (!event.defaultPrevented && state.shortcut(event.key, event.ctrlKey || event.metaKey, event.shiftKey || event.altKey)) {
            event.preventDefault()
        }
    }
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
        CalendarApp(state, family)
    }
}

internal actual fun applyLanguage(code: String, rtl: Boolean) {
    document.documentElement?.setAttribute("lang", code)
    document.documentElement?.setAttribute("dir", if (rtl) "rtl" else "ltr")
    // Reading Locale.current first installs Compose's synchronous languagechange listener.
    if (Locale.current.toLanguageTag() != code) refreshLocale(code)
}

// shortcut: scope the override to dispatch until Compose exposes a web resource locale setter.
@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun refreshLocale(code: String): Unit = js("""
    {
        const previous = Object.getOwnPropertyDescriptor(navigator, 'languages');
        Object.defineProperty(navigator, 'languages', { configurable: true, value: [code] });
        try {
            window.dispatchEvent(new Event('languagechange'));
        } finally {
            if (previous) Object.defineProperty(navigator, 'languages', previous);
            else delete navigator.languages;
        }
    }
""")

internal actual fun canRequestOrientation(): Boolean =
    js("typeof window.DeviceOrientationEvent?.requestPermission === 'function'")

internal actual fun requestOrientation(onDenied: () -> Unit): Unit = js(
    """void window.DeviceOrientationEvent.requestPermission(true).then(
        status => { if (status !== 'granted') onDenied() }, () => onDenied()
    )""",
)

// Relative alpha has no north reference. Keep it out of the compass even when tilt is available.
internal actual fun listen(onReading: (Double, Double, Double, Int) -> Unit): () -> Unit = js(
    """(() => {
        const read = e => {
            if (!Number.isFinite(e.beta) || !Number.isFinite(e.gamma)) return
            const heading = Number.isFinite(e.webkitCompassHeading) ? e.webkitCompassHeading :
                (e.absolute || e.type === 'deviceorientationabsolute') && Number.isFinite(e.alpha)
                    ? 360 - e.alpha : NaN
            onReading(e.beta, e.gamma, heading, screen.orientation?.angle ?? window.orientation ?? 0)
        }
        window.addEventListener('deviceorientationabsolute', read)
        window.addEventListener('deviceorientation', read)
        return () => {
            window.removeEventListener('deviceorientationabsolute', read)
            window.removeEventListener('deviceorientation', read)
        }
    })()""",
)

internal actual fun encode(value: String): String = js("encodeURIComponent(value)")

internal actual fun locate(found: (Double, Double) -> Unit, failed: () -> Unit): Unit = js(
    """navigator.geolocation ? navigator.geolocation.getCurrentPosition(
        p => found(p.coords.latitude, p.coords.longitude), () => failed(), {timeout: 15000}
    ) : failed()"""
)
