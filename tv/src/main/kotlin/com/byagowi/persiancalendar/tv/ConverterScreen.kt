package com.byagowi.persiancalendar.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.ui.common.CalendarProgress
import com.byagowi.persiancalendar.ui.converter.ConverterScreenMode
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import androidx.tv.material3.MaterialTheme as TvTheme
import com.byagowi.persiancalendar.shared.R as SharedR

@Composable
internal fun ConverterScreen(state: TvState, focusRequester: FocusRequester) {
    var mode by rememberSaveable { mutableStateOf(ConverterScreenMode.CONVERTER) }
    val saved = rememberSaveableStateHolder()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ConverterScreenMode.entries.forEach { item ->
                TvAction(
                    stringResource(item.titleRes),
                    if (mode == item)
                        Modifier.weight(1f).focusRequester(focusRequester)
                    else
                        Modifier.weight(1f),
                    selected = item == mode,
                ) { mode = item }
            }
        }
        TvPanel(Modifier.fillMaxSize()) {
            saved.SaveableStateProvider(mode.name) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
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
}

@Composable
private fun ConvertDate(state: TvState) {
    var calendar by rememberSaveable(state.calendar) { mutableStateOf(state.calendar) }
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                state.calendars.forEach {
                    TvAction(stringResource(it.shortTitle), Modifier.weight(1f), selected = calendar == it) {
                        calendar = it
                    }
                }
            }
            DateSteps(state, state.selected, calendar) { state.selected = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvDateAction(state, state.selected, Modifier.weight(1f), calendar) { state.selected = it }
                TvAction(stringResource(SharedR.string.today)) { state.selected = state.today }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TvTitle(state.weekday(state.selected))
            Row {
                state.calendars.filter { it != calendar }.forEach { other ->
                    CalendarDate(state, other, Modifier.weight(1f))
                }
            }
            val colors = if (state.dark) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colors.copy(primary = TvTheme.colorScheme.primary)) {
                CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
                    Column(Modifier.focusProperties { canFocus = false }) {
                        CalendarProgress(state.selected, calendar, state.weekStart, state.numeral, ": ", true)
                    }
                }
            }
        }
    }
}

@Composable
private fun DaysDistance(state: TvState) {
    var end by rememberSaveable { mutableLongStateOf(state.today.value) }
    var calendar by rememberSaveable(state.calendar) { mutableStateOf(state.calendar) }
    val days = abs(state.selected - Jdn(end))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                state.calendars.forEach {
                    TvAction(stringResource(it.shortTitle), Modifier.weight(1f), selected = calendar == it) {
                        calendar = it
                    }
                }
            }
            TvTitle(pluralStringResource(SharedR.plurals.days, days, state.format(days)), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TvText(stringResource(SharedR.string.starting_date), muted = true)
                TvDateAction(state, state.selected, Modifier.fillMaxWidth(), calendar) {
                    state.selected = it
                }
                DateSteps(state, state.selected, calendar) { state.selected = it }
                TvAction(stringResource(SharedR.string.today)) { state.selected = state.today }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TvText(stringResource(R.string.tools_ending_date), muted = true)
                TvDateAction(state, Jdn(end), Modifier.fillMaxWidth(), calendar) { end = it.value }
                DateSteps(state, Jdn(end), calendar) { end = it.value }
                TvAction(stringResource(SharedR.string.today)) { end = state.today.value }
            }
        }
    }
}
