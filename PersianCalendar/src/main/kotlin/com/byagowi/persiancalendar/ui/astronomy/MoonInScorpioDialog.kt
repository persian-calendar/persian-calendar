package com.byagowi.persiancalendar.ui.astronomy

import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.utils.performHapticFeedbackVirtualKey
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.formatDate
import com.byagowi.persiancalendar.utils.lunarLongitude
import com.byagowi.persiancalendar.utils.searchLunarLongitude
import com.byagowi.persiancalendar.utils.toCivilDate
import java.util.GregorianCalendar

@Composable
fun MoonInScorpioDialog(
    now: GregorianCalendar,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val calendarText = LocalCalendarText.current
    val zone = LocalContext.current.calendarTimeZone
    val mainCalendar = LocalCalendars.current.mainCalendar
    val view = LocalView.current
    ScorpioDialog(
        (Jdn(now.toCivilDate()) on mainCalendar).year, numeral, spacedComma,
        "ورود ماه", "خروج ماه",
        loadEntries = { year, range, upcoming -> generateMoonInScorpioEntries(year, range, upcoming, mainCalendar, Jdn.today(zone), calendarText) },
        modifier = modifier,
        symbolFont = FontFamily(Font(R.font.notosanssymbolsregularzodiacsubset)),
        feedback = { view.performHapticFeedbackVirtualKey() },
        onDismissRequest = onDismissRequest,
    )
}

@VisibleForTesting
fun generateMoonInScorpioEntries(
    year: Int,
    range: List<Double>,
    markUpcoming: Boolean,
    mainCalendar: Calendar,
    today: Jdn,
    calendarText: CalendarText,
): List<Entry> =
    scorpioEntries(
        year, range, markUpcoming, today, mainCalendar,
        longitude = { lunarLongitude(it, hourOfDay = 0) },
        crossing = { day, target -> searchLunarLongitude(day, target)?.toFormattedString(calendarText) },
        date = { calendarText.formatDate(it on mainCalendar) },
    )
