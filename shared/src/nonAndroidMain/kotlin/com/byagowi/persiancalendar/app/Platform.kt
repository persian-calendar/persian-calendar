package com.byagowi.persiancalendar.app

import androidx.compose.runtime.Composable

internal expect val platformName: String
internal expect val supportsLocation: Boolean
internal expect val isBrowser: Boolean

internal expect fun getItem(key: String): String?

internal expect fun setItem(key: String, value: String)

internal expect fun removeItem(key: String)

internal expect fun storageKeys(): List<String>

internal expect fun setTitle(title: String)

internal expect fun currentPath(): String

internal expect fun CalendarState.navigateTo(target: String)

internal expect fun CalendarState.pushPage(target: String)

internal expect fun CalendarState.back(parent: String)

@Composable
internal expect fun AppUpdateStatus(version: @Composable () -> Unit)

@Composable
internal expect fun calendarPrinter(): (() -> Unit)?

internal expect fun zones(): String

internal expect fun offsetMinutes(zone: String, millis: Double): Int

internal expect fun localDate(): String

internal expect fun localZone(): String

internal expect fun applyLanguage(code: String, rtl: Boolean)

internal expect fun canRequestOrientation(): Boolean

internal expect fun requestOrientation(onDenied: () -> Unit): Unit

internal expect fun listen(onReading: (Double, Double, Double, Int) -> Unit): () -> Unit

internal expect fun encode(value: String): String

internal expect fun locate(found: (Double, Double) -> Unit, failed: () -> Unit): Unit
