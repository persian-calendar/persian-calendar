package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.shared.generated.resources.month
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.select_day
import com.byagowi.persiancalendar.shared.generated.resources.select_month
import com.byagowi.persiancalendar.shared.generated.resources.select_year
import com.byagowi.persiancalendar.shared.generated.resources.year
import org.jetbrains.compose.resources.stringResource

@Composable
fun DatePickerContent(
    numeral: Numeral,
    weekDayTitle: (WeekDay) -> String,
    monthLabel: (Calendar, Int) -> String,
    today: Jdn,
    calendar: Calendar,
    pendingConfirms: SnapshotStateList<() -> Unit>,
    value: Jdn,
    modifier: Modifier = Modifier,
    onValueChange: (Jdn) -> Unit,
) {
    Crossfade(calendar, modifier) { calendar ->
        Row(modifier = Modifier.fillMaxWidth()) {
            val yearsLimit = 5000 // let's just don't care about accuracy of distant time
            val date = remember(value.value, calendar) { value on calendar }
            val daysFormat =
                remember(calendar, date.year, date.month, numeral, weekDayTitle) {
                    val monthStart = Jdn(calendar, date.year, date.month, 1);
                    { item: Int -> numeral.format(item) + " / " + weekDayTitle((monthStart + item - 1).weekDay) }
                }
            val monthsLength =
                remember(calendar, date.year, date.month) {
                    calendar.getMonthLength(date.year, date.month)
                }
            val yearMonths =
                remember(calendar, date.year) {
                    calendar.getYearMonths(date.year)
                }
            val todayYear = remember(calendar, today) { (today on calendar).year }
            val startYear = remember(calendar) { todayYear - yearsLimit / 2 }
            NumberPicker(
                numeral,
                modifier = Modifier.weight(1f),
                label = daysFormat,
                range = 1..monthsLength,
                value = date.dayOfMonth,
                onClickLabel = stringResource(Res.string.select_day),
                onPreviousLabel = stringResource(Res.string.previous_x, stringResource(Res.string.day)),
                onNextLabel = stringResource(Res.string.next_x, stringResource(Res.string.day)),
                pendingConfirms = pendingConfirms,
            ) {
                onValueChange(Jdn(calendar, date.year, date.month, it))
            }
            Spacer(Modifier.width(8.dp))
            NumberPicker(
                numeral,
                modifier = Modifier.weight(1f),
                label = { monthLabel(calendar, it) },
                range = 1..yearMonths,
                value = date.month,
                onClickLabel = stringResource(Res.string.select_month),
                onPreviousLabel =
                    stringResource(
                        Res.string.previous_x,
                        stringResource(Res.string.month),
                    ),
                onNextLabel = stringResource(Res.string.next_x, stringResource(Res.string.month)),
                pendingConfirms = pendingConfirms,
            ) { month ->
                val day = date.dayOfMonth.coerceIn(1, calendar.getMonthLength(date.year, month))
                onValueChange(Jdn(calendar, date.year, month, day))
            }
            Spacer(Modifier.width(8.dp))
            NumberPicker(
                numeral,
                modifier = Modifier.weight(1f),
                range = startYear..startYear + yearsLimit,
                value = date.year,
                onClickLabel = stringResource(Res.string.select_year),
                onPreviousLabel =
                    stringResource(
                        Res.string.previous_x,
                        stringResource(Res.string.year),
                    ),
                onNextLabel = stringResource(Res.string.next_x, stringResource(Res.string.year)),
                pendingConfirms = pendingConfirms,
            ) { year ->
                val month = date.month.coerceIn(1, calendar.getYearMonths(year))
                val day = date.dayOfMonth.coerceIn(1, calendar.getMonthLength(year, month))
                onValueChange(Jdn(calendar, year, month, day))
            }
        }
    }
}
