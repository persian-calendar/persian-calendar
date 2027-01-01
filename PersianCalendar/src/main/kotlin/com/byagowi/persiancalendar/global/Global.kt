package com.byagowi.persiancalendar.global

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.edit
import com.byagowi.persiancalendar.DEFAULT_HOLIDAY
import com.byagowi.persiancalendar.DEFAULT_IRAN_TIME
import com.byagowi.persiancalendar.DEFAULT_ISO8601_DATE_FORMAT
import com.byagowi.persiancalendar.DEFAULT_NUMERICAL_DATE_PREFERRED
import com.byagowi.persiancalendar.DEFAULT_WIDGET_IN_24
import com.byagowi.persiancalendar.IRAN_TIMEZONE_ID
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_IRAN_TIME
import com.byagowi.persiancalendar.PREF_ISO8601_DATE_FORMAT
import com.byagowi.persiancalendar.PREF_NUMERICAL_DATE_PREFERRED
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_SETTING
import com.byagowi.persiancalendar.PREF_WIDGET_IN_24
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.calendarApp
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.entities.eventsRepository
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.utils.ShiftWorkSettings
import com.byagowi.persiancalendar.utils.applyAppLanguage
import com.byagowi.persiancalendar.utils.debugLog
import com.byagowi.persiancalendar.utils.localNumeralPreference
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
import com.byagowi.persiancalendar.utils.stringResId
import java.util.TimeZone

// Using global variable isn't really the best idea.
// Somehow it's a legacy thing for this now aged project.
// We have limited most of global variable to this package and
// are avoiding storing complicated things on it.
// Changes to their values are limited to this file so these
// are only readable outside the file but writable only inside the file.
// They are all are Compose states so the UI can trace their uses
// and react on their changes if they are used on the UI.

private val numeral_ = mutableStateOf(Numeral.PERSIAN)
val numeral by numeral_

private val language_ = mutableStateOf(Language.FA)
val language by language_

private val spacedOr_ = mutableStateOf(" یا ")
val spacedOr by spacedOr_
private val spacedColon_ = mutableStateOf(": ")
val spacedColon by spacedColon_
private val spacedComma_ = mutableStateOf("، ")
val spacedComma by spacedComma_

// Otherwise WidgetService might use untranslated messages
private val prayTimesTitles_ = mutableStateOf(emptyMap<PrayTime, String>())
val prayTimesTitles by prayTimesTitles_
private val nothingScheduledString_ = mutableStateOf("")
val nothingScheduledString by nothingScheduledString_
private val holidayString_ = mutableStateOf(DEFAULT_HOLIDAY)
val holidayString by holidayString_

// This should be called before any use of Utils on the activity and services
fun initGlobal(context: Context) {
    debugLog("Utils: initGlobal is called")
    updateStoredPreference(context)
    applyAppLanguage(context)
    configureCalendarsAndLoadEvents(context)
    loadLanguageResources(context)

    val preferences = context.preferences
    preferences.getString(PREF_SHIFT_WORK_SETTING, null)?.let { saved ->
        val normalized = normalizeShiftTitles(saved, context.appSettings.shiftWork.titles)
        if (normalized != saved) {
            preferences.edit { putString(PREF_SHIFT_WORK_SETTING, normalized) }
            context.appSettings.shiftWork = ShiftWorkSettings(preferences, context.appSettings.shiftWork.titles)
        }
    }
}

fun configureCalendarsAndLoadEvents(context: Context) {
    context.calendarApp.eventCache.refresh(context, language, numeral, context.appSettings.calendars.enabledCalendars)
}

fun loadLanguageResources(context: Context) {
    val names = context.appSettings.calendarNames
    val resources = context.resources
    val eventsRepository = context.eventsRepository
    debugLog("Utils: loadLanguageResources is called")
    val calendarNames = names.localized(
        resources, language, eventsRepository.afghanistanHolidays && !eventsRepository.iranHolidays,
    )
    context.appSettings.shiftWork = context.appSettings.shiftWork.copy(
        titles = mapOf(
            "d" to resources.getString(R.string.shift_work_morning), // d -> day work, legacy key
            "r" to resources.getString(R.string.shift_work_off), // r -> rest, legacy key
            "e" to resources.getString(R.string.shift_work_evening),
            "n" to resources.getString(R.string.shift_work_night),
        ),
    )
    context.appSettings.calendarText = context.appSettings.calendarText.localized(resources).copy(names = calendarNames)
    holidayString_.value =
        when {
            language.isPersian -> DEFAULT_HOLIDAY
            language.isDari -> "رخصتی"
            else -> resources.getString(R.string.holiday)
        }
    nothingScheduledString_.value = resources.getString(R.string.nothing_scheduled)
    prayTimesTitles_.value = PrayTime.entries.associateWith { resources.getString(it.stringResId) }
    spacedOr_.value = resources.getString(R.string.spaced_or)
    spacedColon_.value = resources.getString(R.string.spaced_colon)
    spacedComma_.value = resources.getString(R.string.spaced_comma)
}

fun updateStoredPreference(context: Context) {
    debugLog("Utils: updateStoredPreference is called")
    val preferences = context.preferences
    val language =
        preferences.getString(PREF_APP_LANGUAGE, null)?.let(Language::valueOfLanguageCode)
            ?: Language.getPreferredDefaultLanguage(context)

    language_.value = language
    val appearance = preferences.readAppearance()
    context.appSettings.appearance = appearance
    context.appSettings.calendarNames = preferences.readCalendarNames(language)
    context.appSettings.widgets = preferences.readWidgetPreferences(appearance.theme)

    numeral_.value =
        if (language.canHaveLocalNumeral && preferences.localNumeralPreference) {
            language.preferredNumeral
        } else {
            Numeral.ARABIC
        }

    context.appSettings.calendarText = context.appSettings.calendarText.copy(
        language = language,
        numeral = numeral,
        iso8601DateFormat = language == Language.EN_US && preferences.getBoolean(PREF_ISO8601_DATE_FORMAT, DEFAULT_ISO8601_DATE_FORMAT),
        numericalDatePreferred = preferences.getBoolean(PREF_NUMERICAL_DATE_PREFERRED, DEFAULT_NUMERICAL_DATE_PREFERRED),
        clockIn24 = preferences.getBoolean(PREF_WIDGET_IN_24, DEFAULT_WIDGET_IN_24),
    )
    context.appSettings.forceIranTime = language.showIranTimeOption &&
        preferences.getBoolean(
            PREF_IRAN_TIME, DEFAULT_IRAN_TIME,
        ) && TimeZone.getDefault()?.id != IRAN_TIMEZONE_ID
    val location = preferences.readLocation(language)
    context.appSettings.location = location

    context.appSettings.prayerSettings = preferences.readPrayerSettings(language, location.coordinates)

    context.appSettings.calendars = preferences.readCalendars(language, numeral)
    context.appSettings.week = preferences.readWeekPreferences(language)
    context.appSettings.deviceCalendars = preferences.readDeviceCalendarSettings()

    context.appSettings.astronomy = preferences.readAstronomyPreferences()
    // TODO: probably can be done in applyAppLanguage itself?
    if (language.language != context.getString(R.string.code)) applyAppLanguage(context)

    context.appSettings.shiftWork = ShiftWorkSettings(preferences, context.appSettings.shiftWork.titles)
}
