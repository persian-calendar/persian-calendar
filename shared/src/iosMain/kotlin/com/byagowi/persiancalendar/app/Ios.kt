package com.byagowi.persiancalendar.app

import androidx.compose.runtime.Composable
import platform.Foundation.NSCharacterSet
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSString
import platform.Foundation.NSTimeZone
import platform.Foundation.NSUserDefaults
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.knownTimeZoneNames
import platform.Foundation.localTimeZone
import platform.Foundation.stringByAddingPercentEncodingWithAllowedCharacters
import platform.Foundation.timeZoneWithName

private val defaults = NSUserDefaults.standardUserDefaults
private const val prefix = "calendar."
internal actual val platformName = "iOS"
internal actual val supportsLocation = true
internal actual val isBrowser = false

@Composable
internal actual fun AppUpdateStatus(version: @Composable () -> Unit) = version()

internal actual fun getItem(key: String) = defaults.stringForKey(prefix + key)

internal actual fun setItem(key: String, value: String) = defaults.setObject(value, forKey = prefix + key)

internal actual fun removeItem(key: String) = defaults.removeObjectForKey(prefix + key)

internal actual fun storageKeys() =
    defaults
        .dictionaryRepresentation()
        .keys
        .filterIsInstance<String>()
        .filter { it.startsWith(prefix) }
        .map { it.removePrefix(prefix) }

internal actual fun localDate() =
    NSDateFormatter()
        .apply {
            locale = NSLocale(localeIdentifier = "en_US_POSIX")
            dateFormat = "yyyy-MM-dd"
        }.stringFromDate(NSDate())

internal actual fun localZone() = NSTimeZone.localTimeZone.name

internal actual fun zones() = NSTimeZone.knownTimeZoneNames.joinToString(",")

internal actual fun offsetMinutes(zone: String, millis: Double): Int {
    val timeZone = NSTimeZone.timeZoneWithName(zone) ?: return 0
    return (timeZone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(millis / 1000)) / 60).toInt()
}

internal actual fun applyLanguage(code: String, rtl: Boolean) {
    defaults.setObject(listOf(code), forKey = "AppleLanguages")
}

@Suppress("CAST_NEVER_SUCCEEDS")
internal actual fun encode(value: String) =
    (value as NSString).stringByAddingPercentEncodingWithAllowedCharacters(NSCharacterSet.alphanumericCharacterSet).orEmpty()

internal actual fun setTitle(title: String) = Unit

internal actual fun canRequestOrientation() = false

internal actual fun requestOrientation(onDenied: () -> Unit) = onDenied()

internal actual fun currentPath() = ""

internal actual fun CalendarState.navigateTo(target: String) = updateRoute(target)

internal actual fun CalendarState.pushPage(target: String) = updateRoute(target)

internal actual fun CalendarState.back(parent: String) = updateRoute(parent)
