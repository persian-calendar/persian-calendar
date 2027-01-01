package com.byagowi.persiancalendar.utils

import android.content.SharedPreferences
import android.content.res.Resources
import com.byagowi.persiancalendar.DEFAULT_AZERI_ALTERNATIVE_PERSIAN_MONTHS
import com.byagowi.persiancalendar.DEFAULT_EASTERN_GREGORIAN_ARABIC_MONTHS
import com.byagowi.persiancalendar.DEFAULT_ENGLISH_GREGORIAN_PERSIAN_MONTHS
import com.byagowi.persiancalendar.DEFAULT_ENGLISH_WEEKDAYS_IN_IRAN_ENGLISH
import com.byagowi.persiancalendar.PREF_AZERI_ALTERNATIVE_PERSIAN_MONTHS
import com.byagowi.persiancalendar.PREF_EASTERN_GREGORIAN_ARABIC_MONTHS
import com.byagowi.persiancalendar.PREF_ENGLISH_GREGORIAN_PERSIAN_MONTHS
import com.byagowi.persiancalendar.PREF_ENGLISH_WEEKDAYS_IN_IRAN_ENGLISH
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.shared.R
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.calendar.NepaliDate
import io.github.persiancalendar.calendar.PersianDate

internal data class CalendarNamePreferences(
    val englishGregorianPersianMonths: Boolean = false,
    val easternGregorianArabicMonths: Boolean = false,
    val alternativePersianMonthsInAzeri: Boolean = false,
    val englishWeekDaysInIranEnglish: Boolean = false,
)

internal fun SharedPreferences.readCalendarNames(language: Language) = CalendarNamePreferences(
    englishGregorianPersianMonths = language.isPersian &&
        getBoolean(
            PREF_ENGLISH_GREGORIAN_PERSIAN_MONTHS, DEFAULT_ENGLISH_GREGORIAN_PERSIAN_MONTHS,
        ),
    easternGregorianArabicMonths = language.isArabic &&
        getBoolean(
            PREF_EASTERN_GREGORIAN_ARABIC_MONTHS, DEFAULT_EASTERN_GREGORIAN_ARABIC_MONTHS,
        ),
    alternativePersianMonthsInAzeri = language == Language.AZB &&
        getBoolean(
            PREF_AZERI_ALTERNATIVE_PERSIAN_MONTHS, DEFAULT_AZERI_ALTERNATIVE_PERSIAN_MONTHS,
        ),
    englishWeekDaysInIranEnglish = language == Language.EN_IR &&
        getBoolean(
            PREF_ENGLISH_WEEKDAYS_IN_IRAN_ENGLISH, DEFAULT_ENGLISH_WEEKDAYS_IN_IRAN_ENGLISH,
        ),
)

data class CalendarNames(
    val persian: List<String> = emptyList(),
    val gregorian: List<String> = emptyList(),
    val islamic: List<String> = emptyList(),
    val nepali: List<String> = emptyList(),
    val weekdays: List<String> = List(7) { "" },
    val initials: List<String> = List(7) { "" },
    val abbreviations: Map<Calendar, String> = emptyMap(),
)

internal fun CalendarNamePreferences.localized(
    resources: Resources, language: Language, afghanistanHolidays: Boolean,
): CalendarNames {
    val weekdays = if (englishWeekDaysInIranEnglish) Language.EN_US else language
    return CalendarNames(
        persian = language.getPersianMonths(resources, alternativePersianMonthsInAzeri, afghanistanHolidays),
        gregorian = language.getGregorianMonths(
            resources, englishGregorianPersianMonths || easternGregorianArabicMonths,
        ),
        islamic = language.getIslamicMonths(resources),
        nepali = language.getNepaliMonths(),
        weekdays = weekdays.getWeekDays(resources),
        initials = weekdays.getWeekDaysInitials(resources),
        abbreviations = Calendar.entries.associateWith {
            resources.getString(
                when (it) {
                    Calendar.SHAMSI -> R.string.persian_calendar_short
                    Calendar.ISLAMIC -> R.string.hijri_calendar_short
                    Calendar.GREGORIAN -> R.string.gregorian_calendar_short
                    Calendar.NEPALI -> R.string.nepali_calendar_short
                },
            )
        },
    )
}

fun CalendarText.monthNames(date: AbstractDate): List<String> = when (date) {
    is PersianDate -> when {
        !date.isOldEra -> names.persian
        language.isPersianOrDari -> Language.persianCalendarMonthsInDariOrPersianOldEra
        language == Language.EN_IR -> Language.persianCalendarMonthsInDariOrPersianOldEraTransliteration
        else -> names.persian
    }
    is CivilDate -> names.gregorian
    is IslamicDate -> names.islamic
    is NepaliDate -> names.nepali
    else -> emptyList()
}

fun AbstractDate.monthName(text: CalendarText) = text.monthNames(this).getOrNull(month - 1).orEmpty()
