package com.byagowi.persiancalendar.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Jdn
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.time.Duration.Companion.minutes
import com.byagowi.persiancalendar.shared.R as SharedR

internal fun changeZoneDate(millis: Long, zone: TimeZone, day: Jdn): Long {
    val (year, month, date) = day.toCivilDate()
    return GregorianCalendar(zone)
        .apply {
            timeInMillis = millis
            set(year, month - 1, date)
        }.timeInMillis
}

@Composable
internal fun TimeZones(state: TvState) {
    var millis by rememberSaveable { mutableLongStateOf(state.now) }
    var first by rememberSaveable { mutableStateOf(state.zone.id) }
    var second by rememberSaveable { mutableStateOf(if (first == "UTC") "Asia/Tehran" else "UTC") }
    val from = remember(first) { TimeZone.getTimeZone(first) }
    val to = remember(second) { TimeZone.getTimeZone(second) }
    val difference = abs(from.getOffset(millis) - to.getOffset(millis)) / 60_000
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(from, to).forEachIndexed { index, zone ->
            val clock = remember(millis, zone) { GregorianCalendar(zone).apply { timeInMillis = millis } }
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ZonePicker(zone) { if (index == 0) first = it else second = it }
                val minutes = clock[Calendar.MINUTE].toString().padStart(2, '0')
                TvTitle(state.format("${clock[Calendar.HOUR_OF_DAY]}:$minutes"))
                TvDateAction(
                    state, dayInZone(millis, zone), Modifier.fillMaxWidth(),
                    today = dayInZone(state.now, zone),
                ) {
                    millis = changeZoneDate(millis, zone, it)
                }
            }
        }
    }
    TvText(
        stringResource(SharedR.string.days_distance) + "  " +
            stringResource(
                SharedR.string.n_hours_minutes, state.format(difference / 60), state.format(difference % 60),
            ),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (step in listOf(-60, -15, -1, 0, 1, 15, 60)) {
            val label =
                when (step) {
                    0 -> {
                        stringResource(R.string.tools_now)
                    }
                    else -> {
                        (if (step < 0) "−" else "+") +
                            state.format(
                                if (abs(step) == 60) "1:00" else "0:" + abs(step).toString().padStart(2, '0'),
                            )
                    }
                }
            TvAction(label, Modifier.weight(1f)) {
                millis = if (step == 0) state.now else millis + step.minutes.inWholeMilliseconds
            }
        }
    }
}

@Composable
private fun ZonePicker(zone: TimeZone, select: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    TvAction(zone.id.replace('_', ' '), Modifier.fillMaxWidth()) { open = true }
    if (!open) return
    TvDialog(stringResource(SharedR.string.time_zones), onDismiss = { open = false }) {
        var query by remember { mutableStateOf("") }
        val zones = remember { TimeZone.getAvailableIDs().sorted() }
        val matches =
            remember(query) {
                zones.filter { it.replace('_', ' ').contains(query.trim(), ignoreCase = true) }
            }
        TvInput(
            stringResource(R.string.tools_zone_search), query, { query = it },
            Modifier.fillMaxWidth(),
        )
        if (matches.isEmpty())
            TvText(stringResource(R.string.tools_zone_empty))
        else
            LazyColumn(Modifier.height(180.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(matches, key = { it }) { id ->
                    TvAction(id.replace('_', ' '), Modifier.fillMaxWidth(), selected = id == zone.id) {
                        select(id)
                        open = false
                    }
                }
            }
    }
}
