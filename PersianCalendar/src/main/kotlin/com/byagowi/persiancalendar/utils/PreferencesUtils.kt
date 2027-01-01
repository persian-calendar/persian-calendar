package com.byagowi.persiancalendar.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.byagowi.persiancalendar.DEFAULT_ASTRONOMICAL_FEATURES
import com.byagowi.persiancalendar.DEFAULT_CITY
import com.byagowi.persiancalendar.DEFAULT_DREAM_NOISE
import com.byagowi.persiancalendar.DEFAULT_HIJRI_OFFSET
import com.byagowi.persiancalendar.DEFAULT_LOCAL_NUMERAL
import com.byagowi.persiancalendar.DEFAULT_WALLPAPER_ALTERNATIVE
import com.byagowi.persiancalendar.DEFAULT_WALLPAPER_AUTOMATIC
import com.byagowi.persiancalendar.DEFAULT_WALLPAPER_DARK
import com.byagowi.persiancalendar.PREF_ALTITUDE
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_ASR_HANAFI_JURISTIC
import com.byagowi.persiancalendar.PREF_ASTRONOMICAL_FEATURES
import com.byagowi.persiancalendar.PREF_BATTERY_OPTIMIZATION_IGNORED_COUNT
import com.byagowi.persiancalendar.PREF_CALENDARS_IDS_AS_HOLIDAY
import com.byagowi.persiancalendar.PREF_CALENDARS_IDS_TO_EXCLUDE
import com.byagowi.persiancalendar.PREF_DISMISSED_TIMES
import com.byagowi.persiancalendar.PREF_DREAM_NOISE
import com.byagowi.persiancalendar.PREF_EXACT_ALARM_IGNORED_COUNT
import com.byagowi.persiancalendar.PREF_GEOCODED_CITYNAME
import com.byagowi.persiancalendar.PREF_HIJRI_OFFSET
import com.byagowi.persiancalendar.PREF_HIJRI_OFFSET_SET_DATE
import com.byagowi.persiancalendar.PREF_HOLIDAY_TYPES
import com.byagowi.persiancalendar.PREF_LATITUDE
import com.byagowi.persiancalendar.PREF_LOCAL_NUMERAL
import com.byagowi.persiancalendar.PREF_LONGITUDE
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.PREF_OTHER_CALENDARS_KEY
import com.byagowi.persiancalendar.PREF_PRAY_TIME_METHOD
import com.byagowi.persiancalendar.PREF_SECONDARY_CALENDAR_IN_TABLE
import com.byagowi.persiancalendar.PREF_SELECTED_LOCATION
import com.byagowi.persiancalendar.PREF_SHOW_DEVICE_CALENDAR_EVENTS
import com.byagowi.persiancalendar.PREF_SHOW_MOON_IN_SCORPIO
import com.byagowi.persiancalendar.PREF_SHOW_WEEK_OF_YEAR_NUMBER
import com.byagowi.persiancalendar.PREF_WALLPAPER_ALTERNATIVE
import com.byagowi.persiancalendar.PREF_WALLPAPER_AUTOMATIC
import com.byagowi.persiancalendar.PREF_WALLPAPER_DARK
import com.byagowi.persiancalendar.PREF_WEEK_ENDS
import com.byagowi.persiancalendar.PREF_WEEK_START
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CityItem
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.entities.orderedOtherCalendars
import io.github.persiancalendar.praytimes.Coordinates
import java.util.Locale

// Instead of:
//   androidx.preference.PreferenceManager.getDefaultSharedPreferences(this)
// Per https://stackoverflow.com/a/62897591
val Context.preferences: SharedPreferences
    get() = getSharedPreferences("${packageName}_preferences", Context.MODE_PRIVATE)

fun SharedPreferences.Editor.putJdn(key: String, jdn: Jdn) {
    putLong(key, jdn.value)
}

fun SharedPreferences.getJdnOrNull(key: String): Jdn? =
    getLong(key, -1).takeIf { it != -1L }?.let(::Jdn)

internal val SharedPreferences.dreamNoise
    get() = getBoolean(PREF_DREAM_NOISE, DEFAULT_DREAM_NOISE)

internal val SharedPreferences.localNumeralPreference
    get() = getBoolean(PREF_LOCAL_NUMERAL, DEFAULT_LOCAL_NUMERAL)

internal fun SharedPreferences.isIslamicOffsetExpired(today: Jdn) =
    getJdnOrNull(PREF_HIJRI_OFFSET_SET_DATE)?.let { today - it > 30 } != false

internal fun SharedPreferences.readHijriOffset(today: Jdn): Int {
    if (isIslamicOffsetExpired(today)) return DEFAULT_HIJRI_OFFSET
    return getString(PREF_HIJRI_OFFSET, null)?.toIntOrNull() ?: DEFAULT_HIJRI_OFFSET
}

private fun dismissalCountKey(needsExactAlarmAccess: Boolean) =
    if (needsExactAlarmAccess) PREF_EXACT_ALARM_IGNORED_COUNT else PREF_BATTERY_OPTIMIZATION_IGNORED_COUNT

fun SharedPreferences.isAlarmPromptDismissed(needsExactAlarmAccess: Boolean) =
    getInt(dismissalCountKey(needsExactAlarmAccess), 0) >= 1

fun SharedPreferences.dismissAlarmPrompt(needsExactAlarmAccess: Boolean) =
    edit {
        val key = dismissalCountKey(needsExactAlarmAccess)
        putInt(key, getInt(key, 0) + 1)
    }

internal data class WallpaperPreferences(val automatic: Boolean, val dark: Boolean, val alternative: Boolean) {
    fun useDarkColors(nightMode: Boolean) = if (automatic) nightMode else dark
}

internal fun SharedPreferences.readWallpaperPreferences() = WallpaperPreferences(
    automatic = getBoolean(PREF_WALLPAPER_AUTOMATIC, DEFAULT_WALLPAPER_AUTOMATIC),
    dark = getBoolean(PREF_WALLPAPER_DARK, DEFAULT_WALLPAPER_DARK),
    alternative = getBoolean(PREF_WALLPAPER_ALTERNATIVE, DEFAULT_WALLPAPER_ALTERNATIVE),
)

internal data class AstronomyPreferences(
    val enabled: Boolean = DEFAULT_ASTRONOMICAL_FEATURES,
    val showMoonInScorpio: Boolean = false,
)

internal fun SharedPreferences.readAstronomyPreferences(): AstronomyPreferences {
    val enabled = getBoolean(PREF_ASTRONOMICAL_FEATURES, DEFAULT_ASTRONOMICAL_FEATURES)
    // Older installs with extras enabled predate the separate moon preference.
    return AstronomyPreferences(enabled, enabled && getBoolean(PREF_SHOW_MOON_IN_SCORPIO, true))
}

internal data class WeekPreferences(
    val start: WeekDay,
    val weekends: Set<WeekDay>,
    val showWeekNumbers: Boolean,
)

internal fun SharedPreferences.readWeekPreferences(language: Language): WeekPreferences {
    fun day(value: String) = value.toIntOrNull()?.let(WeekDay.entries::getOrNull)
    val weekends = getStringSet(PREF_WEEK_ENDS, null)
    return WeekPreferences(
        start = getString(PREF_WEEK_START, null)?.let(::day) ?: language.defaultWeekStart,
        weekends = weekends?.let { buildSet { it.mapNotNullTo(this, ::day) } } ?: language.defaultWeekEnds,
        showWeekNumbers = getBoolean(PREF_SHOW_WEEK_OF_YEAR_NUMBER, false),
    )
}

internal data class DeviceCalendarSettings(
    val enabled: Boolean = false,
    val excludedIds: Set<Long> = emptySet(),
    val holidayIds: Set<Long> = emptySet(),
)

internal fun SharedPreferences.readDeviceCalendarSettings(): DeviceCalendarSettings {
    if (!getBoolean(PREF_SHOW_DEVICE_CALENDAR_EVENTS, false)) return DeviceCalendarSettings()
    return DeviceCalendarSettings(
        enabled = true,
        excludedIds = getString(PREF_CALENDARS_IDS_TO_EXCLUDE, null).parseCalendarIds(),
        holidayIds = getString(PREF_CALENDARS_IDS_AS_HOLIDAY, null).parseCalendarIds(),
    )
}

internal fun String?.parseCalendarIds(): Set<Long> =
    buildSet {
        this@parseCalendarIds?.split(',')?.mapNotNullTo(this, String::toLongOrNull)
    }

fun SharedPreferences.saveSecondaryCalendar(calendar: Calendar?, enabledCalendars: List<Calendar>) =
    edit {
        if (calendar == null) {
            remove(PREF_SECONDARY_CALENDAR_IN_TABLE)
        } else {
            putBoolean(PREF_SECONDARY_CALENDAR_IN_TABLE, true)
            val others = enabledCalendars.orderedOtherCalendars(calendar)
            putString(PREF_OTHER_CALENDARS_KEY, others.joinToString(","))
        }
    }

// The setup prompt is translated only for Persian and Dari and is intended for new users.
fun SharedPreferences.shouldOfferTimesSetup(language: Language) =
    language.isPersianOrDari && !getBoolean(PREF_DISMISSED_TIMES, false) && !contains(PREF_APP_LANGUAGE)

fun SharedPreferences.saveCity(city: CityItem) =
    edit {
        listOf(PREF_GEOCODED_CITYNAME, PREF_LATITUDE, PREF_LONGITUDE, PREF_ALTITUDE).forEach(::remove)
        if (city.key == "CUSTOM") putBoolean(PREF_DISMISSED_TIMES, true)
        putString(PREF_SELECTED_LOCATION, city.key)
    }

fun SharedPreferences.saveLocation(
    coordinates: Coordinates, cityName: String, countryCode: String = "IR",
) {
    edit {
        putString(PREF_LATITUDE, "%f".format(Locale.ENGLISH, coordinates.latitude))
        putString(PREF_LONGITUDE, "%f".format(Locale.ENGLISH, coordinates.longitude))
        // Don't store elevation on Iranian cities, it degrades the calculations quality
        val elevation = if (countryCode == "IR") .0 else coordinates.elevation
        putString(PREF_ALTITUDE, "%f".format(Locale.ENGLISH, elevation))
        putString(PREF_GEOCODED_CITYNAME, cityName)
        putString(PREF_SELECTED_LOCATION, DEFAULT_CITY)
    }
}

// Preferences changes be applied automatically when user requests a language change
fun SharedPreferences.saveLanguage(language: Language) =
    edit {
        putString(PREF_APP_LANGUAGE, language.code)
        putBoolean(PREF_LOCAL_NUMERAL, language.prefersLocalNumeral)

        when {
            language.isAfghanistanExclusive -> {
                val enabledHolidays = getStringSet(PREF_HOLIDAY_TYPES, null)
                if (enabledHolidays == null || enabledHolidays == EventsRepository.iranDefault)
                    putStringSet(
                        PREF_HOLIDAY_TYPES,
                        EventsRepository.afghanistanDefault,
                    )
            }

            language.isIranExclusive || language.isUserAbleToReadPersian -> {
                val enabledHolidays = getStringSet(PREF_HOLIDAY_TYPES, null)
                if (enabledHolidays == null || enabledHolidays == EventsRepository.afghanistanDefault)
                    putStringSet(
                        PREF_HOLIDAY_TYPES,
                        EventsRepository.iranDefault,
                    )
            }

            language.isNepali -> {
                putStringSet(PREF_HOLIDAY_TYPES, EventsRepository.nepalDefault)
            }

            else -> {
                putStringSet(PREF_HOLIDAY_TYPES, emptySet())
            }
        }

        putString(PREF_MAIN_CALENDAR_KEY, language.defaultCalendars[0].name)
        putString(
            PREF_OTHER_CALENDARS_KEY,
            language.defaultCalendars.drop(1).joinToString(",") { it.name },
        )
        putString(PREF_WEEK_START, language.defaultWeekStartAsString)
        putStringSet(PREF_WEEK_ENDS, language.defaultWeekEndsAsStringSet)

        putString(PREF_PRAY_TIME_METHOD, language.preferredCalculationMethod.name)
        putBoolean(PREF_ASR_HANAFI_JURISTIC, language.isHanafiMajority)
    }
