package com.byagowi.persiancalendar.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.shared.R as SharedR

internal fun monthStart(day: Jdn, calendar: Calendar, months: Int): Jdn {
    val next = calendar.getMonthStartFromMonthsDistance(day, months)
    // Month arithmetic counts year zero, but Persian and Islamic dates skip it.
    val year = (day on calendar).year
    val target =
        when {
            year > 0 && next.year <= 0 -> next.year - 1
            year < 0 && next.year >= 0 -> next.year + 1
            else -> next.year
        }
    return Jdn(calendar, target, next.month, 1)
}

internal fun moveDate(day: Jdn, calendar: Calendar, months: Int): Jdn {
    val next = monthStart(day, calendar, months) on calendar
    val length = ((monthStart(day, calendar, months + 1) - 1) on calendar).dayOfMonth
    return Jdn(calendar, next.year, next.month, minOf((day on calendar).dayOfMonth, length))
}

@Composable
internal fun TvDateAction(
    state: TvState,
    day: Jdn,
    modifier: Modifier = Modifier,
    calendar: Calendar = state.calendar,
    today: Jdn = state.today,
    onSelect: (Jdn) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    TvAction(state.date(day, calendar), modifier) { open = true }
    if (!open) return
    var value by rememberSaveable(day.value) { mutableLongStateOf(day.value) }
    val chosen = Jdn(value)
    TvDialog(stringResource(SharedR.string.select_date), { open = false }) {
        DateSteps(state, chosen, calendar) { value = it.value }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvAction(state.format("−10") + " " + stringResource(R.string.tv_date_jump)) {
                value = moveDate(chosen, calendar, -120).value.coerceIn(supportedDates)
            }
            TvAction(state.format("+10") + " " + stringResource(R.string.tv_date_jump)) {
                value = moveDate(chosen, calendar, 120).value.coerceIn(supportedDates)
            }
            TvAction(stringResource(SharedR.string.today)) { value = today.value }
            TvAction(stringResource(SharedR.string.accept), selected = true) {
                open = false
                onSelect(chosen)
            }
        }
    }
}

@Composable
internal fun DateSteps(state: TvState, chosen: Jdn, calendar: Calendar, select: (Jdn) -> Unit) {
    val date = chosen on calendar

    @Composable
    fun step(unit: String, label: String, delta: (Int) -> Jdn) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val previous = delta(-1)
            val next = delta(1)
            val decrease = stringResource(SharedR.string.previous_x, unit)
            val increase = stringResource(SharedR.string.next_x, unit)
            TvAction("−", Modifier.semantics { contentDescription = decrease }, enabled = previous.value in supportedDates) {
                select(previous)
            }
            TvText(label, Modifier.weight(1f))
            TvAction("+", Modifier.semantics { contentDescription = increase }, enabled = next.value in supportedDates) {
                select(next)
            }
        }
    }
    val year = stringResource(SharedR.string.year)
    step(year, "$year  " + state.format(date.year)) { moveDate(chosen, calendar, it * 12) }
    step(stringResource(SharedR.string.month), state.monthName(calendar, date.month)) { moveDate(chosen, calendar, it) }
    step(stringResource(SharedR.string.day), state.weekday(chosen) + "  " + state.format(date.dayOfMonth)) { chosen + it }
}
