package com.byagowi.persiancalendar

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.utils.Appearance
import com.byagowi.persiancalendar.utils.AstronomyPreferences
import com.byagowi.persiancalendar.utils.CalendarNamePreferences
import com.byagowi.persiancalendar.utils.CalendarPreferences
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.DeviceCalendarSettings
import com.byagowi.persiancalendar.utils.LocationPreferences
import com.byagowi.persiancalendar.utils.PrayerSettings
import com.byagowi.persiancalendar.utils.ShiftWorkSettings
import com.byagowi.persiancalendar.utils.WeekPreferences
import com.byagowi.persiancalendar.utils.WidgetPreferences

internal val Context.appSettings get() = calendarApp.settings

internal class AppSettings {
    var forceIranTime by mutableStateOf(false)
    var location by mutableStateOf(LocationPreferences())
    var prayerSettings by mutableStateOf(PrayerSettings())
    var appearance by mutableStateOf(Appearance())
    var widgets by mutableStateOf(WidgetPreferences())
    var week by mutableStateOf(WeekPreferences(Language.FA.defaultWeekStart, emptySet(), false))
    var calendars by mutableStateOf(CalendarPreferences())
    var deviceCalendars by mutableStateOf(DeviceCalendarSettings())
    var shiftWork by mutableStateOf(ShiftWorkSettings.empty)
    var astronomy by mutableStateOf(AstronomyPreferences())
    var calendarNames by mutableStateOf(CalendarNamePreferences())
    var calendarText by mutableStateOf(CalendarText())
}
