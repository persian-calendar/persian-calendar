package com.byagowi.persiancalendar.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.utils.performHapticFeedbackVirtualKey
import com.byagowi.persiancalendar.utils.monthNames

@Composable
fun DatePicker(
    today: Jdn,
    calendar: Calendar,
    pendingConfirms: SnapshotStateList<() -> Unit>,
    value: Jdn,
    modifier: Modifier = Modifier,
    onValueChange: (Jdn) -> Unit,
) {
    val calendarText = LocalCalendarText.current
    val view = LocalView.current
    DatePickerContent(
        numeral = numeral,
        weekDayTitle = { it.title(calendarText) },
        monthLabel = { type, month ->
            val months = calendarText.monthNames(value on type)
            language.inParentheses.format(months[month - 1], numeral.format(month))
        },
        today = today,
        calendar = calendar,
        pendingConfirms = pendingConfirms,
        value = value,
        modifier = modifier,
        onValueChange = {
            onValueChange(it)
            view.performHapticFeedbackVirtualKey()
        },
    )
}
