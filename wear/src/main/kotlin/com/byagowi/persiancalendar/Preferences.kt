package com.byagowi.persiancalendar

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val complicationWeekdayInitial = booleanPreferencesKey("ComplicationWeekdayInitial")
val complicationHideWeekDay = booleanPreferencesKey("ComplicationHideWeekDay")
val complicationMonthNumber = booleanPreferencesKey("ComplicationMonthNumber")
val enabledEventsKey = stringSetPreferencesKey("Events")

internal fun MutablePreferences.setEventEnabled(key: String, enabled: Boolean) {
    val current = this[enabledEventsKey].orEmpty()
    this[enabledEventsKey] = if (enabled) current + key else current - key
}

val Context.dataStore by preferencesDataStore(name = "user_prefs")

suspend fun Context.editPreferences(action: (MutablePreferences) -> Unit) = dataStore.edit(action)
