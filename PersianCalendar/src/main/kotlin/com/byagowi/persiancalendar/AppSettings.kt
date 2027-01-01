package com.byagowi.persiancalendar

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.eventsRepository
import com.byagowi.persiancalendar.shared.R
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
import com.byagowi.persiancalendar.utils.applyAppLanguage
import com.byagowi.persiancalendar.utils.localized
import com.byagowi.persiancalendar.utils.normalizeShiftTitles
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.readAppearance
import com.byagowi.persiancalendar.utils.readAstronomyPreferences
import com.byagowi.persiancalendar.utils.readCalendarNames
import com.byagowi.persiancalendar.utils.readCalendars
import com.byagowi.persiancalendar.utils.readDeviceCalendarSettings
import com.byagowi.persiancalendar.utils.readLocation
import com.byagowi.persiancalendar.utils.readPrayerSettings
import com.byagowi.persiancalendar.utils.readWeekPreferences
import com.byagowi.persiancalendar.utils.readWidgetPreferences
import java.util.TimeZone

internal val Context.appSettings get() = calendarApp.settings

internal class AppSettings {
    var forceIranTime by mutableStateOf(false)
        private set
    var location by mutableStateOf(LocationPreferences())
        private set
    var prayerSettings by mutableStateOf(PrayerSettings())
        private set
    var activeAppearance by mutableStateOf(Appearance())
        private set
    var widgets by mutableStateOf(WidgetPreferences())
        private set
    var week by mutableStateOf(WeekPreferences(Language.FA.defaultWeekStart, emptySet(), false))
        private set
    var calendars by mutableStateOf(CalendarPreferences())
        private set
    var deviceCalendars by mutableStateOf(DeviceCalendarSettings())
        private set
    var shiftWork by mutableStateOf(ShiftWorkSettings.empty)
        private set
    var astronomy by mutableStateOf(AstronomyPreferences())
        private set
    var calendarNames by mutableStateOf(CalendarNamePreferences())
        private set
    var localizedText by mutableStateOf(CalendarText())
        private set

    fun normalizeShiftWork(context: Context) {
        val preferences = context.preferences
        val saved = preferences.getString(PREF_SHIFT_WORK_SETTING, null) ?: return
        val normalized = normalizeShiftTitles(saved, shiftWork.titles)
        if (normalized != saved) {
            preferences.edit { putString(PREF_SHIFT_WORK_SETTING, normalized) }
            shiftWork = ShiftWorkSettings(preferences, shiftWork.titles)
        }
    }

    fun refreshLanguageResources(context: Context) {
        val resources = context.resources
        val events = context.eventsRepository
        val names = calendarNames.localized(
            resources, localizedText.language, events.afghanistanHolidays && !events.iranHolidays,
        )
        shiftWork = shiftWork.localized(resources)
        localizedText = localizedText.localized(resources).copy(names = names)
    }

    fun reloadPreferences(context: Context) {
        val preferences = context.preferences
        localizedText = localizedText.withPreferences(context)
        val [language, numeral] = localizedText
        activeAppearance = preferences.readAppearance()
        calendarNames = preferences.readCalendarNames(language)
        widgets = preferences.readWidgetPreferences(activeAppearance.theme)
        forceIranTime = language.showIranTimeOption && preferences.getBoolean(PREF_IRAN_TIME, DEFAULT_IRAN_TIME) &&
            TimeZone.getDefault()?.id != IRAN_TIMEZONE_ID
        location = preferences.readLocation(language)
        prayerSettings = preferences.readPrayerSettings(language, location.coordinates)
        calendars = preferences.readCalendars(language, numeral)
        week = preferences.readWeekPreferences(language)
        deviceCalendars = preferences.readDeviceCalendarSettings()
        astronomy = preferences.readAstronomyPreferences()
        shiftWork = ShiftWorkSettings(preferences, shiftWork.titles)
        if (language.language != context.getString(R.string.code)) applyAppLanguage(context)
    }
}
