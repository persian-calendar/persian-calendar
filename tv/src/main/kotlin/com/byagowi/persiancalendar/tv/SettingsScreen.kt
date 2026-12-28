package com.byagowi.persiancalendar.tv

import android.Manifest
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.MidnightMethod
import org.jetbrains.compose.resources.stringResource
import com.byagowi.persiancalendar.shared.R as SharedR

@Composable
internal fun SettingsScreen(state: TvState, focusRequester: FocusRequester) {
    val activity = LocalActivity.current
    val wide = Modifier.fillMaxWidth()
    val openLocation = remember { state.enteringLocationSettings }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        TvPanel(Modifier.weight(1f).fillMaxHeight()) {
            TvTitle(stringResource(SharedR.string.settings))
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Choice(
                    stringResource(SharedR.string.language), listOf("en", "fa"), if (state.persian) "fa" else "en",
                    modifier = if (openLocation) wide else wide.focusRequester(focusRequester),
                    label = { stringResource(if (it == "fa") R.string.tv_language_fa else R.string.tv_language_en) },
                ) { language ->
                    if ((language == "fa") != state.persian) {
                        state.prefs.edit { putString("language", language) }
                        activity?.recreate()
                    }
                }
                TvAction(stringResource(if (state.dark) SharedR.string.switch_to_light_theme else SharedR.string.switch_to_dark_theme), wide) {
                    state.setAppearance(!state.dark)
                }
                TvTitle(stringResource(SharedR.string.calendar))
                Choice(
                    stringResource(R.string.tv_main_calendar), state.calendars, state.calendar,
                    label = { stringResource(it.title) },
                ) { state.setCalendars(main = it) }
                Choice(
                    stringResource(SharedR.string.week_start), WeekDay.entries, state.weekStart,
                    label = { state.weekday(state.today + (it - state.today.weekDay)) },
                ) { state.setCalendars(start = it) }
                Toggle(stringResource(R.string.tv_holidays), state.showHolidays) { state.setCalendars(holidays = it) }
                Toggle(stringResource(R.string.tv_other_events), state.showEvents) { state.setCalendars(events = it) }
                if (state.hasProvider) DeviceCalendarSwitch(state)
            }
        }
        TvPanel(Modifier.weight(1f).fillMaxHeight()) {
            TvTitle(stringResource(SharedR.string.location))
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LocationSettings(state, if (openLocation) wide.focusRequester(focusRequester) else wide)
                TvTitle(stringResource(R.string.tv_prayers))
                Choice(
                    stringResource(SharedR.string.pray_methods), CalculationMethod.entries, state.prayers.method,
                    label = { stringResource(it.titleStringRes) },
                ) { state.setPrayers(calculation = it) }
                if (!state.prayers.method.isJafari) {
                    Toggle(stringResource(SharedR.string.asr_hanafi_juristic), state.prayers.hanafi) {
                        state.setPrayers(schoolHanafi = it)
                    }
                }
                Choice(
                    stringResource(SharedR.string.high_latitudes_method), HighLatitudesMethod.entries, state.prayers.highLatitudes,
                    label = { stringResource(it.titleStringRes) },
                ) { state.setPrayers(high = it) }
                Choice(
                    stringResource(SharedR.string.midnight), MidnightMethod.entries.filter { state.prayers.method.isJafari || !it.isJafariOnly }, state.prayers.midnight,
                    label = {
                        val sunset = it == MidnightMethod.MidSunsetToFajr || it == MidnightMethod.MidSunsetToSunrise
                        val fajr = it == MidnightMethod.MidSunsetToFajr || it == MidnightMethod.MidMaghribToFajr
                        stringResource(
                            R.string.tv_select_time,
                            stringResource(if (sunset) SharedR.string.sunset else SharedR.string.maghrib),
                            stringResource(if (fajr) SharedR.string.fajr else SharedR.string.sunrise),
                        )
                    },
                ) { state.setPrayers(night = it) }
            }
        }
    }
}

@Composable
private fun Toggle(title: String, checked: Boolean, change: (Boolean) -> Unit) {
    val status = stringResource(if (checked) R.string.tv_on else R.string.tv_off)
    TvAction("$title · $status", Modifier.fillMaxWidth(), selected = checked) { change(!checked) }
}

@Composable
private fun <T> Choice(
    title: String,
    items: List<T>,
    current: T,
    modifier: Modifier = Modifier,
    label: @Composable (T) -> String,
    choose: (T) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    TvAction("$title · ${label(current)}", modifier.fillMaxWidth()) { open = true }
    if (open) TvDialog(title, { open = false }) {
        items.forEach { option ->
            TvAction(label(option), Modifier.fillMaxWidth(), selected = current == option) {
                open = false
                choose(option)
            }
        }
    }
}

@Composable
private fun DeviceCalendarSwitch(state: TvState) {
    var denied by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        state.enableDeviceEvents(allowed)
        denied = !state.deviceEvents
    }
    Toggle(stringResource(R.string.tv_calendar_access), state.deviceEvents) { enable ->
        if (!enable) state.enableDeviceEvents(false)
        else runCatching { request.launch(Manifest.permission.READ_CALENDAR) }.onFailure { denied = true }
    }
    if (denied) TvText(stringResource(R.string.tv_no_access))
}
