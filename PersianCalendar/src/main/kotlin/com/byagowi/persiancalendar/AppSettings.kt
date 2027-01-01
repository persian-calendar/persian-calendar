package com.byagowi.persiancalendar

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.byagowi.persiancalendar.utils.LocationPreferences
import com.byagowi.persiancalendar.utils.PrayerSettings

internal val Context.appSettings get() = calendarApp.settings

internal class AppSettings {
    var location by mutableStateOf(LocationPreferences())
    var prayerSettings by mutableStateOf(PrayerSettings())
}
