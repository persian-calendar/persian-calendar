package com.byagowi.persiancalendar.utils

import android.content.SharedPreferences
import com.byagowi.persiancalendar.DEFAULT_SECONDARY_CALENDAR_IN_TABLE
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.PREF_OTHER_CALENDARS_KEY
import com.byagowi.persiancalendar.PREF_SECONDARY_CALENDAR_IN_TABLE
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.Numeral

internal data class CalendarPreferences(
    val enabledCalendars: List<Calendar> = listOf(Calendar.SHAMSI, Calendar.GREGORIAN, Calendar.ISLAMIC),
    val secondaryCalendar: Calendar? = null,
    val mainCalendarNumeral: Numeral = Numeral.PERSIAN,
) {
    val mainCalendar get() = enabledCalendars.first()
}

internal fun SharedPreferences.readCalendars(language: Language, numeral: Numeral): CalendarPreferences =
    runCatching {
        val defaults = language.defaultCalendars
        val main = getString(PREF_MAIN_CALENDAR_KEY, null)?.let(Calendar::valueOf) ?: defaults.first()
        val others = getString(PREF_OTHER_CALENDARS_KEY, null)?.splitFilterNotEmpty(",")?.map(Calendar::valueOf)
            ?: defaults.drop(1)
        val enabled = (listOf(main) + others).distinct()
        val secondary = enabled.getOrNull(1)?.takeIf {
            getBoolean(PREF_SECONDARY_CALENDAR_IN_TABLE, DEFAULT_SECONDARY_CALENDAR_IN_TABLE)
        }
        val mainNumeral = when {
            secondary == null -> numeral
            numeral.isArabic || !language.canHaveLocalNumeral -> Numeral.ARABIC
            else -> main.preferredNumeral
        }
        CalendarPreferences(enabled, secondary, mainNumeral)
    }.onFailure(logException).getOrElse { CalendarPreferences(mainCalendarNumeral = numeral) }
