package com.byagowi.persiancalendar.web

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.noto_naskh_arabic_ui
import com.byagowi.persiancalendar.shared.generated.resources.noto_naskh_arabic_ui_bold
import com.byagowi.persiancalendar.shared.generated.resources.splash_icon
import com.byagowi.persiancalendar.utils.logException
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.prefs.Preferences
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource

private val preferences = Preferences.userRoot().node("com/byagowi/persiancalendar")
internal actual val isBrowser = false
internal actual fun getItem(key: String): String? = preferences.get(key, null)
internal actual fun setItem(key: String, value: String) {
    // A pasted calculator expression can exceed the platform's preference size limit.
    runCatching { preferences.put(key, value) }.onFailure(logException)
}
internal actual fun removeItem(key: String) = preferences.remove(key)
internal actual fun storageKeys(): List<String> =
    runCatching { preferences.keys().toList() }.onFailure(logException).getOrDefault(emptyList())

internal actual fun localDate() = LocalDate.now().toString()
internal actual fun localZone() = ZoneId.systemDefault().id
internal actual fun zones() = ZoneId.getAvailableZoneIds().joinToString(",")
internal actual fun offsetMinutes(zone: String, millis: Double) =
    ZoneId.of(zone).rules.getOffset(Instant.ofEpochMilli(millis.toLong())).totalSeconds / 60

internal actual fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20")
internal actual fun applyLanguage(code: String, rtl: Boolean) = Locale.setDefault(Locale.forLanguageTag(code))
var desktopTitle by mutableStateOf("")
    private set
internal actual fun setTitle(title: String) { desktopTitle = title }
internal actual val printCalendar: (() -> Unit)? = null
internal actual fun canRequestOrientation() = false
internal actual fun requestOrientation(onDenied: () -> Unit) = onDenied()
internal actual fun listen(onReading: (Double, Double, Double, Int) -> Unit): () -> Unit = {}
internal actual fun locate(found: (Double, Double) -> Unit, failed: () -> Unit) = failed()

internal actual fun currentPath() = ""
internal actual fun CalendarState.navigateTo(target: String) = updateRoute(target)
internal actual fun CalendarState.pushPage(target: String) = updateRoute(target)
internal actual fun CalendarState.back(parent: String) = updateRoute(parent)

fun CalendarState.handleKey(event: KeyEvent): Boolean {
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
fun desktopIcon() = painterResource(Res.drawable.splash_icon)

@Composable
fun DesktopApp(state: CalendarState, enableTransparency: Boolean) {
    val dark = isSystemInDarkTheme()
    SideEffect { state.systemDark = dark }
    val family = FontFamily(
        Font(Res.font.noto_naskh_arabic_ui),
        Font(Res.font.noto_naskh_arabic_ui_bold, FontWeight.Bold),
    )
    CalendarApp(state, family, enableTransparency)
}
