package com.byagowi.persiancalendar.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.shared.generated.resources.today
import com.byagowi.persiancalendar.ui.LocalAppearance
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.utils.enabledCalendarsWithDefault
import com.byagowi.persiancalendar.ui.utils.performHapticFeedbackVirtualKey
import com.byagowi.persiancalendar.utils.calculateDaysDifference

@Composable
fun DatePickerDialog(
    initialJdn: Jdn,
    onDismissRequest: () -> Unit,
    today: Jdn,
    modifier: Modifier = Modifier,
    onSuccess: (jdn: Jdn) -> Unit,
) {
    val mainCalendar = LocalCalendars.current.mainCalendar
    val isGradient = LocalAppearance.current.isGradient
    val view = LocalView.current
    CalendarDateDialog(
        initialJdn, onDismissRequest, today, mainCalendar, enabledCalendarsWithDefault, numeral, isGradient,
        distance = { day, calendar ->
            spacedColon + LocalContext.current.calculateDaysDifference(day, today, calendar = calendar)
        },
        wheels = { calendar, day, pending, change ->
            DatePicker(today, calendar, pending, day, onValueChange = change)
        },
        modifier = modifier,
        onCalendarChange = { view.performHapticFeedbackVirtualKey() },
        onSuccess = onSuccess,
    )
}
