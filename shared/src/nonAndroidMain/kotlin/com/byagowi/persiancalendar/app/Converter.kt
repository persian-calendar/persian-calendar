package com.byagowi.persiancalendar.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.visible
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.days
import com.byagowi.persiancalendar.shared.generated.resources.n_hours_minutes
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.common.CalendarPickerContent
import com.byagowi.persiancalendar.ui.common.DatePickerContent
import com.byagowi.persiancalendar.ui.converter.ConverterContent
import com.byagowi.persiancalendar.ui.converter.ConverterPanes
import com.byagowi.persiancalendar.ui.converter.ConverterScreenMode
import com.byagowi.persiancalendar.ui.converter.TextWithSlideAnimation
import com.byagowi.persiancalendar.ui.converter.TimeZonePanes
import com.byagowi.persiancalendar.ui.converter.TimeZoneWheels
import com.byagowi.persiancalendar.ui.converter.timeZoneLabel
import com.byagowi.persiancalendar.ui.converter.timeZonesNeedReset
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.Clock

@Composable
internal fun CalendarState.distanceLabel(): String {
    val days = abs(selected - otherDay)
    return pluralStringResource(Res.plurals.days, days, days.num())
}

@Composable
private fun DateWheels(
    state: CalendarState,
    type: Calendar,
    day: Jdn,
    pendingConfirms: SnapshotStateList<() -> Unit>,
    select: (Jdn) -> Unit,
) {
    DatePickerContent(
        numeral = numeral,
        weekDayTitle = { weekdays[it.ordinal] },
        monthLabel = { calendar, month -> "${monthNames(calendar)[month - 1]} (${month.num()})" },
        today = state.current,
        calendar = type,
        pendingConfirms = pendingConfirms,
        value = day,
        onValueChange = select,
    )
}

@Composable
fun DateDialog(
    state: CalendarState,
    initial: Jdn = state.selected,
    close: () -> Unit = { state.picking = false },
    select: (Jdn) -> Unit = { state.selected = it },
) {
    var day by remember { mutableStateOf(initial) }
    val pending = remember { mutableStateListOf<() -> Unit>() }
    AppDialog(
        onDismissRequest = close,
        title = { Text(day.label(state.mainCalendar)) },
        confirmButton = {
            val focusManager = LocalFocusManager.current
            TextButton({
                focusManager.clearFocus()
                select(day)
                close()
            }) { Text(stringResource(Res.string.accept)) }
        },
        dismissButton = { TextButton(close) { Text(stringResource(Res.string.cancel)) } },
    ) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            DateWheels(state, state.mainCalendar, day, pending) { day = it }
        }
    }
}

@Composable
fun Converter(state: CalendarState) {
    val size = LocalWindowInfo.current.containerDpSize
    var expanded by remember { mutableStateOf(true) }
    val mode = state.mode
    val landscape = size.width > size.height
    var visible by remember(mode) { mutableStateOf(false) }
    var fits by remember(mode) { mutableStateOf(true) }
    var reset by remember(mode) { mutableStateOf<(() -> Unit)?>(null) }
    var share by remember(mode) { mutableStateOf<((ShareFacilitator) -> Unit)?>(null) }
    if (mode.backspaceReset) {
        SideEffect {
            state.resetConverter = if (visible) reset else null
            state.shareConverter = if (fits) share else null
        }
    } else if (mode != ConverterScreenMode.TIME_ZONES) {
        val distance = mode == ConverterScreenMode.DISTANCE
        val showReset = state.selected != state.current || (distance && state.otherDay != state.current)
        val resetDates = remember(state, distance) {
            {
                state.selected = state.current
                if (distance) state.otherDay = state.current
            }
        }
        val label = if (distance) state.distanceLabel() else ""
        val shareDates = remember(state, distance, label) {
            { facilitator: ShareFacilitator ->
                val text = if (distance) listOf(
                    label, (state.selected on state.calendar).numeric(), (state.otherDay on state.calendar).numeric(),
                ).joinToString("\n") else state.calendarOrder.joinToString("\n") { (state.selected on it).numeric() }
                facilitator.shareText(text)
            }
        }
        SideEffect {
            state.resetConverter = if (showReset) resetDates else null
            state.shareConverter = shareDates
        }
    }
    DisposableEffect(state) {
        onDispose {
            state.resetConverter = null
            state.shareConverter = null
        }
    }
    Panel(Modifier.fillMaxSize()) {
        // Dispose input handlers immediately when switching tools, including rapid switches back.
        key(mode.takeIf { it.backspaceReset }) {
            ConverterContent(
                mode = mode,
                landscape = landscape,
                loadInput = { getItem("calculator").orEmpty() },
                saveInput = { setItem("calculator", it) },
                onShareActionChange = { share = it },
                onResetActionChange = { reset = it },
                onResetButtonVisibilityChange = { visible = it },
                onCapacityChange = { fits = it },
                timeZones = { active -> TimeZones(state, landscape, active) },
                dates = {
                    val controls: @Composable () -> Unit = {
                        CalendarPickerContent(
                            value = state.calendar,
                            items = state.calendarOrder,
                            onValueChange = { state.calendar = it },
                            backgroundColor = MaterialTheme.colorScheme.surface,
                            isGradient = true,
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        )
                        DateWheels(state, state.calendar, state.selected, state.converterConfirms) { state.selected = it }
                    }
                    Column(Modifier.padding(horizontal = 24.dp)) {
                        ConverterPanes(
                            landscape = landscape,
                            distance = mode == ConverterScreenMode.DISTANCE,
                            isGradient = true,
                            toggleExpanded = { expanded = !expanded },
                            controls = controls,
                            overview = { modifier ->
                                Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    DateDetails(state, state.calendar, expanded)
                                }
                            },
                            distancePicker = {
                                TextWithSlideAnimation(state.distanceLabel())
                                DateWheels(state, state.calendar, state.otherDay, state.converterConfirms) { state.otherDay = it }
                            },
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun TimeZones(state: CalendarState, landscape: Boolean, active: Boolean) {
    var millis by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    val zones = remember {
        val now = millis.toDouble()
        (zones().split(",") + listOf("UTC", localZone())).distinct()
            .associateWith { offsetMinutes(it, now) }.entries.sortedBy { it.value }.map { it.key }
    }
    val defaults = remember { listOf(zones.indexOf(localZone()), zones.indexOf("UTC")) }
    val selected = remember { mutableStateListOf(defaults[0], defaults[1]) }
    val offsets = remember(millis) { mutableMapOf<Int, Int>() }
    fun offset(index: Int) = offsets.getOrPut(index) { offsetMinutes(zones[index], millis.toDouble()) }
    fun Int.pad() = toString().padStart(2, '0')

    @Composable
    fun Wheels(which: Int, modifier: Modifier) {
        val index = selected[which]
        val minutes = (millis / 60000 + offset(index)).mod(1440)
        TimeZoneWheels(
            numeral, zones.size, index,
            zoneLabel = { timeZoneLabel(zones[it], offset(it)) },
            hour = minutes / 60, minute = minutes % 60,
            onZone = { selected[which] = it },
            onHour = { millis += (it - minutes / 60) * 3600000L },
            onMinute = { millis += (it - minutes % 60) * 60000L },
            pendingConfirms = state.converterConfirms,
            modifier = modifier,
        )
    }
    val difference = abs(offset(selected[0]) - offset(selected[1]))
    val text = stringResource(Res.string.n_hours_minutes, (difference / 60).num(), (difference % 60).num())
    val summary = selected.joinToString("\n") {
        val minutes = (millis / 60000 + offset(it)).mod(1440)
        "${zones[it]}: ${minutes / 60}:${(minutes % 60).pad()}".num()
    }
    val reset = remember {
        {
            selected[0] = defaults[0]
            selected[1] = defaults[1]
            millis = Clock.System.now().toEpochMilliseconds()
        }
    }
    val share = remember(summary) { { facilitator: ShareFacilitator -> facilitator.shareText(summary) } }
    val changed = timeZonesNeedReset(millis, Clock.System.now().toEpochMilliseconds(), selected != defaults)
    if (active) SideEffect {
        state.resetConverter = if (changed) reset else null
        state.shareConverter = share
    }
    TimeZonePanes(landscape, text, { Wheels(0, it) }, { Wheels(1, it) })
}
