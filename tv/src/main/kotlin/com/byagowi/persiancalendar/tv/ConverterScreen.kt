package com.byagowi.persiancalendar.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.ui.converter.ConverterScreenMode
import com.byagowi.persiancalendar.ui.utils.appStringResource
import com.byagowi.persiancalendar.shared.R as SharedR
import kotlin.math.abs

@Composable
internal fun ConverterScreen(state: TvState, focusRequester: FocusRequester) {
    var mode by rememberSaveable { mutableStateOf(ConverterScreenMode.CONVERTER) }
    val saved = rememberSaveableStateHolder()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ConverterScreenMode.entries.forEach { item ->
                TvAction(
                    appStringResource(item.titleRes),
                    if (mode == item) Modifier.weight(1f).focusRequester(focusRequester)
                    else Modifier.weight(1f),
                    selected = item == mode,
                ) { mode = item }
            }
        }
        saved.SaveableStateProvider(mode.name) {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (mode) {
                    ConverterScreenMode.CONVERTER -> ConvertDate(state)
                    ConverterScreenMode.DISTANCE -> DaysDistance(state)
                    ConverterScreenMode.CALCULATOR -> Calculator(state)
                    ConverterScreenMode.TIME_ZONES -> TimeZones(state)
                    ConverterScreenMode.QR_CODE -> QrCode()
                }
            }
        }
    }
}

@Composable
private fun ConvertDate(state: TvState) {
    TvPanel(Modifier.fillMaxWidth()) {
        TvTitle(state.weekday(state.selected))
        state.calendars.forEach { calendar ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                TvText(appStringResource(calendar.title), Modifier.weight(1f))
                TvDateAction(state, state.selected, Modifier.weight(1.3f), calendar) {
                    state.selected = it
                }
            }
        }
        TvAction(stringResource(SharedR.string.today)) { state.selected = state.today }
    }
}

@Composable
private fun DaysDistance(state: TvState) {
    var end by rememberSaveable { mutableLongStateOf(state.today.value) }
    var calendar by rememberSaveable(state.calendar) { mutableStateOf(state.calendar) }
    val days = abs(state.selected - Jdn(end))
    TvPanel(Modifier.fillMaxWidth()) {
        TvTitle(pluralStringResource(SharedR.plurals.days, days, state.format(days)))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.calendars.forEach {
                TvAction(appStringResource(it.shortTitle), Modifier.weight(1f), selected = calendar == it) {
                    calendar = it
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TvText(stringResource(SharedR.string.starting_date), muted = true)
                TvDateAction(state, state.selected, Modifier.fillMaxWidth(), calendar) {
                    state.selected = it
                }
                TvText(state.weekday(state.selected))
                TvAction(stringResource(SharedR.string.today)) { state.selected = state.today }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TvText(stringResource(R.string.tools_ending_date), muted = true)
                TvDateAction(state, Jdn(end), Modifier.fillMaxWidth(), calendar) { end = it.value }
                TvText(state.weekday(Jdn(end)))
                TvAction(stringResource(SharedR.string.today)) { end = state.today.value }
            }
        }
    }
}
