package com.byagowi.persiancalendar.utils

import android.content.Context
import android.content.res.Resources
import com.byagowi.persiancalendar.DEFAULT_AM
import com.byagowi.persiancalendar.DEFAULT_HOLIDAY
import com.byagowi.persiancalendar.DEFAULT_ISO8601_DATE_FORMAT
import com.byagowi.persiancalendar.DEFAULT_NUMERICAL_DATE_PREFERRED
import com.byagowi.persiancalendar.DEFAULT_PM
import com.byagowi.persiancalendar.DEFAULT_WIDGET_IN_24
import com.byagowi.persiancalendar.MainApplication
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_ISO8601_DATE_FORMAT
import com.byagowi.persiancalendar.PREF_NUMERICAL_DATE_PREFERRED
import com.byagowi.persiancalendar.PREF_WIDGET_IN_24
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.shared.R

data class CalendarText(
    val language: Language = Language.FA,
    val numeral: Numeral = Numeral.PERSIAN,
    val names: CalendarNames = CalendarNames(),
    val iso8601DateFormat: Boolean = false,
    val numericalDatePreferred: Boolean = false,
    val clockIn24: Boolean = DEFAULT_WIDGET_IN_24,
    val am: String = DEFAULT_AM,
    val pm: String = DEFAULT_PM,
    val spacedAndInDates: String = " و ",
    val spacedOr: String = " یا ",
    val holidayString: String = DEFAULT_HOLIDAY,
    val nothingScheduledString: String = "",
    val prayTimesTitles: Map<PrayTime, String> = emptyMap(),
    val spacedColon: String = ": ",
    val spacedComma: String = "، ",
) {
    internal fun withPreferences(context: Context): CalendarText {
        val preferences = context.preferences
        val language = preferences.getString(PREF_APP_LANGUAGE, null)?.let(Language::valueOfLanguageCode)
            ?: Language.getPreferredDefaultLanguage(context)
        return copy(
            language = language,
            numeral = if (language.canHaveLocalNumeral && preferences.localNumeralPreference) {
                language.preferredNumeral
            } else {
                Numeral.ARABIC
            },
            iso8601DateFormat = language == Language.EN_US &&
                preferences.getBoolean(PREF_ISO8601_DATE_FORMAT, DEFAULT_ISO8601_DATE_FORMAT),
            numericalDatePreferred = preferences.getBoolean(
                PREF_NUMERICAL_DATE_PREFERRED, DEFAULT_NUMERICAL_DATE_PREFERRED,
            ),
            clockIn24 = preferences.getBoolean(PREF_WIDGET_IN_24, DEFAULT_WIDGET_IN_24),
        )
    }

    internal fun localized(resources: Resources) = copy(
        // Widget resources can temporarily reflect the system locale.
        am = if (language.isPersianOrDari) DEFAULT_AM else resources.getString(R.string.am),
        pm = if (language.isPersianOrDari) DEFAULT_PM else resources.getString(R.string.pm),
        spacedAndInDates =
            if (language.languagePrefersHalfSpaceAndInDates) " " else resources.getString(R.string.spaced_and),
        spacedOr = resources.getString(R.string.spaced_or),
        holidayString = when {
            language.isPersian -> DEFAULT_HOLIDAY
            language.isDari -> "رخصتی"
            else -> resources.getString(R.string.holiday)
        },
        nothingScheduledString = resources.getString(R.string.nothing_scheduled),
        prayTimesTitles = PrayTime.entries.associateWith { resources.getString(it.stringResId) },
        spacedColon = resources.getString(R.string.spaced_colon),
        spacedComma = resources.getString(R.string.spaced_comma),
    )
}

internal val Context.calendarText get() = (applicationContext as? MainApplication)?.settings?.localizedText ?: CalendarText()
