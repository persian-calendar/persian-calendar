package com.byagowi.persiancalendar.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.byagowi.persiancalendar.utils.logException
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.prefs.Preferences

private val preferences = Preferences.userRoot().node("com/byagowi/persiancalendar")
internal actual val platformName: String = "Desktop"
internal actual val supportsLocation = false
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
    ZoneId
        .of(zone)
        .rules
        .getOffset(Instant.ofEpochMilli(millis.toLong()))
        .totalSeconds / 60

internal actual fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20")

internal actual fun applyLanguage(code: String, rtl: Boolean) = Locale.setDefault(Locale.forLanguageTag(code))

var desktopTitle by mutableStateOf("")
    private set

internal actual fun setTitle(title: String) { desktopTitle = title }

@Composable
internal actual fun AppUpdateStatus(version: @Composable () -> Unit) = version()

@Composable
internal actual fun calendarPrinter(): (() -> Unit)? = null

internal actual fun canRequestOrientation() = false

internal actual fun requestOrientation(onDenied: () -> Unit) = onDenied()

internal actual fun listen(onReading: (Double, Double, Double, Int) -> Unit): () -> Unit = {}

internal actual fun locate(found: (Double, Double) -> Unit, failed: () -> Unit) = failed()

internal actual fun currentPath() = ""

internal actual fun CalendarState.navigateTo(target: String) = updateRoute(target)

internal actual fun CalendarState.pushPage(target: String) = updateRoute(target)

internal actual fun CalendarState.back(parent: String) = updateRoute(parent)
