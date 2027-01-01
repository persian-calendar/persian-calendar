package com.byagowi.persiancalendar.ui.converter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.ui.common.CalendarPickerContent
import kotlin.math.abs
import kotlin.time.Clock

@Composable
fun DateConversion(
    calendar: Calendar,
    calendars: List<Calendar>,
    selectCalendar: (Calendar) -> Unit,
    selected: Jdn,
    other: Jdn,
    today: Jdn,
    distance: Boolean,
    landscape: Boolean,
    isGradient: Boolean,
    distanceLabel: @Composable () -> String,
    datePicker: @Composable (Boolean) -> Unit,
    overview: @Composable (Modifier, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    shortName: Boolean = false,
    compatibility: (@Composable () -> String)? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    Column(modifier.padding(horizontal = 24.dp)) {
        ConverterPanes(
            landscape = landscape,
            distance = distance,
            isGradient = isGradient,
            toggleExpanded = { expanded = !expanded },
            controls = {
                CalendarPickerContent(
                    value = calendar, items = calendars, onValueChange = selectCalendar,
                    backgroundColor = MaterialTheme.colorScheme.surface,
                    isGradient = isGradient, betterToUseShortCalendarName = shortName,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
                datePicker(false)
            },
            overview = { overview(it, expanded) },
            distancePicker = {
                Column {
                    TextWithSlideAnimation(distanceLabel())
                    datePicker(true)
                }
            },
        )
        if (compatibility != null)
            AnimatedVisibility(distance && (selected != today || other != today)) {
                TextWithSlideAnimation(compatibility())
            }
    }
}

@Composable
fun TimeZoneConverter(
    zones: List<String>,
    localZone: String,
    numeral: Numeral,
    landscape: Boolean,
    pendingConfirms: SnapshotStateList<() -> Unit>,
    offsetMinutes: (String, Long) -> Int,
    formatZone: (String, Long, Int) -> String,
    updateActions: (Boolean, () -> Unit, (ShareFacilitator) -> Unit) -> Unit,
    feedback: () -> Unit = {},
    setTime: (String, Long, Int, Int) -> Long = { _, millis, before, after -> millis + (after - before) * 60_000L },
    formatDifference: @Composable (Int) -> String,
) {
    var millis by rememberSaveable { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    var first by rememberSaveable { mutableStateOf(localZone) }
    var second by rememberSaveable { mutableStateOf("UTC") }
    val offsets = remember(millis, zones) { mutableMapOf<String, Int>() }

    fun offset(zone: String) = offsets.getOrPut(zone) { offsetMinutes(zone, millis) }

    fun minutes(zone: String) = (millis.floorDiv(60_000L) + offset(zone)).mod(1440)

    @Composable
    fun Wheels(zone: String, modifier: Modifier, select: (String) -> Unit) {
        val time = minutes(zone)

        fun adjust(after: Int) {
            feedback()
            millis = setTime(zone, millis, minutes(zone), after)
        }
        TimeZoneWheels(
            numeral, zones.size, zones.indexOf(zone).coerceAtLeast(0),
            zoneLabel = { timeZoneLabel(zones[it], offset(zones[it])) },
            hour = time / 60, minute = time % 60,
            onZone = {
                feedback()
                select(zones[it])
            },
            onHour = { adjust(it * 60 + minutes(zone) % 60) },
            onMinute = { adjust(minutes(zone) / 60 * 60 + it) },
            pendingConfirms = pendingConfirms,
            modifier = modifier,
        )
    }
    val difference = formatDifference(abs(offset(first) - offset(second)))
    val changed = timeZonesNeedReset(millis, Clock.System.now().toEpochMilliseconds(), first != localZone || second != "UTC")
    val reset =
        remember(localZone) {
            {
                first = localZone
                second = "UTC"
                millis = Clock.System.now().toEpochMilliseconds()
            }
        }
    val share =
        remember(first, second, millis, numeral) {
            { facilitator: ShareFacilitator ->
                facilitator.shareText(listOf(first, second).joinToString("\n") { formatZone(it, millis, minutes(it)) })
            }
        }
    SideEffect { updateActions(changed, reset, share) }
    TimeZonePanes(landscape, difference, { Wheels(first, it) { first = it } }, { Wheels(second, it) { second = it } })
}
