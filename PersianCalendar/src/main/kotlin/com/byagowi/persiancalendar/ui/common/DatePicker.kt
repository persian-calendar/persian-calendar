package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.yearAwareMonthsNames
import com.byagowi.persiancalendar.ui.utils.performHapticFeedbackVirtualKey

@Composable
fun DatePicker(
    today: Jdn,
    calendar: Calendar,
    pendingConfirms: SnapshotStateList<() -> Unit>,
    value: Jdn,
    modifier: Modifier = Modifier,
    onValueChange: (Jdn) -> Unit,
) {
    Crossfade(
        modifier = modifier,
        targetState = calendar,
    ) { calendarState ->
        val view = LocalView.current
        val months = yearAwareMonthsNames(value on calendarState)
        DatePickerContent(
            numeral = numeral,
            weekDayTitle = { it.title },
            monthLabel = { language.inParentheses.format(months[it - 1], numeral.format(it)) },
            today = today,
            calendar = calendarState,
            pendingConfirms = pendingConfirms,
            value = value,
            onValueChange = {
                onValueChange(it)
                view.performHapticFeedbackVirtualKey()
            },
        )
    }
}
