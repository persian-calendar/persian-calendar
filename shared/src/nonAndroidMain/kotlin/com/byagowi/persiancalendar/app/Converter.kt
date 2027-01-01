package com.byagowi.persiancalendar.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.visible
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.days
import com.byagowi.persiancalendar.shared.generated.resources.n_hours_minutes
import com.byagowi.persiancalendar.ui.common.CalendarDateDialog
import com.byagowi.persiancalendar.ui.common.DatePickerContent
import com.byagowi.persiancalendar.ui.converter.ConverterContent
import com.byagowi.persiancalendar.ui.converter.ConverterScreenMode
import com.byagowi.persiancalendar.ui.converter.DateConversion
import com.byagowi.persiancalendar.ui.converter.TimeZoneConverter
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.Clock

@Composable
internal fun CalendarState.distanceLabel(from: Jdn = otherDay): String {
    val days = abs(selected - from)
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
    CalendarDateDialog(
        initial, close, state.current, state.mainCalendar, state.calendarOrder, numeral, isGradient = true,
        distance = { day, _ ->
            val days = abs(day - state.current)
            ": " + pluralStringResource(Res.plurals.days, days, days.num())
        },
        wheels = { calendar, day, pending, change -> DateWheels(state, calendar, day, pending, change) },
        onSuccess = select,
    )
}

@Composable
fun Converter(state: CalendarState) {
    val size = LocalWindowInfo.current.containerDpSize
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
        val resetDates =
            remember(state, distance) {
                {
                    state.selected = state.current
                    if (distance) state.otherDay = state.current
                }
            }
        val label = if (distance) state.distanceLabel() else ""
        val shareDates =
            remember(state, distance, label) {
                { facilitator: ShareFacilitator ->
                    val text =
                        if (distance)
                            listOf(
                                label, (state.selected on state.calendar).numeric(), (state.otherDay on state.calendar).numeric(),
                            ).joinToString("\n")
                        else
                            state.calendarOrder.joinToString("\n") { (state.selected on it).numeric() }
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
                    DateConversion(
                        state.calendar, state.calendarOrder, { state.calendar = it },
                        state.selected, state.otherDay, state.current, mode == ConverterScreenMode.DISTANCE,
                        landscape, isGradient = true,
                        distanceLabel = { state.distanceLabel() },
                        datePicker = { second ->
                            val day = if (second) state.otherDay else state.selected
                            DateWheels(state, state.calendar, day, state.converterConfirms) {
                                if (second) state.otherDay = it else state.selected = it
                            }
                        },
                        overview = { modifier, expanded ->
                            Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                DateDetails(state, state.calendar, expanded)
                            }
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun TimeZones(state: CalendarState, landscape: Boolean, active: Boolean) {
    val local = remember { localZone() }
    val zones =
        remember {
            val now =
                Clock.System
                    .now()
                    .toEpochMilliseconds()
                    .toDouble()
            (zones().split(",") + listOf("UTC", local))
                .distinct()
                .associateWith { offsetMinutes(it, now) }
                .entries
                .sortedBy { it.value }
                .map { it.key }
        }
    TimeZoneConverter(
        zones, local, numeral, landscape, state.converterConfirms,
        offsetMinutes = { zone, millis -> offsetMinutes(zone, millis.toDouble()) },
        formatDifference = { stringResource(Res.string.n_hours_minutes, (it / 60).num(), (it % 60).num()) },
        formatZone = { zone, _, minutes ->
            "$zone: ${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}".num()
        },
        updateActions = { changed, reset, share ->
            if (active) {
                state.resetConverter = if (changed) reset else null
                state.shareConverter = share
            }
        },
    )
}
