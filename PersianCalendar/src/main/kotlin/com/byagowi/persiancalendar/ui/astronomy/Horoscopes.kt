package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.byagowi.persiancalendar.AFGHANISTAN_TIMEZONE_ID
import com.byagowi.persiancalendar.IRAN_TIMEZONE_ID
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.kabulCoordinates
import com.byagowi.persiancalendar.tehranCoordinates
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.touchExplorationEnabled
import com.byagowi.persiancalendar.utils.dateStringOfOtherCalendars
import com.byagowi.persiancalendar.utils.formatDateAndTime
import com.byagowi.persiancalendar.utils.toCivilDate
import com.byagowi.persiancalendar.utils.toGregorianCalendar
import io.github.cosinekitty.astronomy.Time
import java.util.Date
import java.util.TimeZone

@Composable
fun HoroscopeDialog(
    modifier: Modifier = Modifier,
    timeInMillis: Long = System.currentTimeMillis(),
    onDismissRequest: () -> Unit,
) {
    val calendarText = LocalCalendarText.current
    val [language, numeral] = calendarText
    val mainCalendar = LocalCalendars.current.mainCalendar
    val [coordinates, cityName] = LocalContext.current.appSettings.location
    HoroscopeContent(
        Time.fromMillisecondsSince1970(timeInMillis), numeral, language.isArabicScript, coordinates,
        dateLabel =
            buildString {
                append(Date(timeInMillis).toGregorianCalendar().formatDateAndTime(calendarText, mainCalendar))
                cityName?.let {
                    append(calendarText.spacedComma)
                    append(it)
                }
            },
        modifier = modifier,
        onDismissRequest = onDismissRequest,
    )
}

@Composable
fun YearHoroscopeDialog(
    initialPersianYear: Int,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val calendarText = LocalCalendarText.current
    val [language, numeral] = calendarText
    val zone = LocalContext.current.calendarTimeZone
    val context = LocalContext.current
    val mainCalendar = LocalCalendars.current.mainCalendar
    val isTalkBackEnabled = touchExplorationEnabled()
    val isUserLocatedInIranOrAfghanistan =
        when (TimeZone.getDefault()?.id) {
            IRAN_TIMEZONE_ID, AFGHANISTAN_TIMEZONE_ID -> true
            else -> false
        }
    val [settingsCoordinates, settingsCityName] = LocalContext.current.appSettings.location
    val [coordinates, cityName] =
        when {
            !isUserLocatedInIranOrAfghanistan && settingsCoordinates != null && settingsCityName != null && !language.isIranExclusive -> {
                settingsCoordinates to settingsCityName
            }

            language.isAfghanistanExclusive -> {
                kabulCoordinates to if (language.isArabicScript) "کابل" else "Kabul"
            }
            // So the user would be able to verify it with the calendar book published
            else -> {
                tehranCoordinates to if (language.isArabicScript) "تهران" else "Tehran"
            }
        }

    val location =
        HoroscopeLocation(
            coordinates, cityName,
            formatDate = {
                Date(it).toGregorianCalendar(zone).formatDateAndTime(calendarText, mainCalendar, withWeekDay = true)
            },
            otherDates = {
                context.dateStringOfOtherCalendars(Jdn(Date(it).toGregorianCalendar(zone).toCivilDate()), calendarText.spacedComma)
            },
        )
    YearHoroscopeContent(
        initialPersianYear, location, numeral, language.isArabicScript, language.isPersianOrDari,
        mainCalendar == Calendar.SHAMSI || language.isUserAbleToReadPersian, calendarText.spacedComma,
        isTalkBackEnabled, modifier, onDismissRequest,
    )
}
