package com.byagowi.persiancalendar.tv

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.content.getSystemService
import com.byagowi.persiancalendar.utils.titleStringRes
import org.jetbrains.compose.resources.stringResource
import com.byagowi.persiancalendar.shared.R as SharedR

@Composable
internal fun PrayerScreen(state: TvState, focusRequester: FocusRequester) {
    val context = LocalContext.current
    val coordinates = state.coordinates
    val day = state.selected
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TvHeader(stringResource(R.string.tv_prayers)) {
            if (coordinates != null) {
                TvDateAction(state, day, Modifier.focusRequester(focusRequester)) {
                    state.selected = it
                }
                TvAction(stringResource(SharedR.string.today)) { state.selected = state.today }
                TvAction(stringResource(SharedR.string.settings)) { state.goTo(Destination.Settings) }
            }
        }
        TvPanel(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) content@{
                if (coordinates == null) {
                    TvText(stringResource(R.string.tools_prayer_location))
                    TvAction(stringResource(SharedR.string.set_location), Modifier.focusRequester(focusRequester)) {
                        state.goTo(Destination.Settings)
                    }
                    return@content
                }
                val noon = state.millis(day)
                val times = state.prayers.prayTimes(day, coordinates, noon)
                val next = state.prayers.nextPrayer(coordinates, state.now, Prayer.entries.map { it.name }.toSet())
                TvText("${state.city} · ${stringResource(state.prayers.method.titleStringRes)}")
                Prayer.entries.chunked(3).forEach { row ->
                    Row {
                        row.forEach { prayer ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                TvText(stringResource(prayer.label), muted = true)
                                val millis = prayerMillis(noon, prayer.time(times))
                                TvTitle(millis?.let(state::time) ?: "—")
                            }
                        }
                    }
                }
                if (next != null) {
                    val date = state.date(dayInZone(next.millis, state.zone))
                    TvText(
                        stringResource(R.string.tools_next_prayer) + " · " +
                            next.names(context) + "  " + state.time(next.millis) + " · " + date,
                    )
                }
                if (context.getSystemService<AlarmManager>() != null &&
                    context.getSystemService<NotificationManager>() != null
                )
                    PrayerAlerts(state)
            }
        }
    }
}

@Composable
private fun PrayerAlerts(state: TvState) {
    val context = LocalContext.current
    val prefs = state.prefs
    var enabled by remember(prefs) { mutableStateOf(prefs.getStringSet(PRAYER_ALERTS, null).orEmpty()) }
    var open by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf<Prayer?>(null) }
    var error by remember { mutableStateOf<Int?>(null) }
    val title = stringResource(R.string.tools_alerts)
    val message =
        error ?: if (enabled.isNotEmpty() && !context.canShowPrayerAlerts()) {
            R.string.tools_alert_blocked
        } else {
            R.string.tools_alert_timing
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TvAction("$title (${state.format(enabled.size)})") { open = true }
        TvText(stringResource(message), Modifier.weight(1f), muted = true)
    }

    fun toggle(prayer: Prayer) {
        val turningOn = prayer.name !in enabled
        val updated = if (turningOn) enabled + prayer.name else enabled - prayer.name
        prefs.edit { putStringSet(PRAYER_ALERTS, updated) }
        if (!schedulePrayerAlerts(context) && turningOn) {
            prefs.edit { putStringSet(PRAYER_ALERTS, enabled) }
            error =
                if (context.canShowPrayerAlerts())
                    R.string.tools_alert_failed
                else
                    R.string.tools_alert_blocked
        } else {
            enabled = updated
            error = null
        }
    }

    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            if (allowed) pending?.let(::toggle) else error = R.string.tools_alert_blocked
            pending = null
        }
    if (open)
        TvDialog(title, onDismiss = { open = false }) {
            TvText(stringResource(message))
            Prayer.entries.filter { it.canAlert }.forEach { prayer ->
                val selected = prayer.name in enabled
                TvAction(
                    stringResource(prayer.label) + if (selected) "  ✓" else "",
                    Modifier.fillMaxWidth(),
                    selected = selected,
                ) {
                    if (!selected && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        pending = prayer
                        runCatching { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }
                            .onFailure {
                                Log.w("PrayerScreen", "Cannot request notification access", it)
                                pending = null
                                error = R.string.tools_alert_blocked
                            }
                    } else {
                        toggle(prayer)
                    }
                }
            }
        }
}
