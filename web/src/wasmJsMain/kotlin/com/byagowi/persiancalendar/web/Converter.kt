package com.byagowi.persiancalendar.web

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.visible
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.days
import com.byagowi.persiancalendar.shared.generated.resources.n_hours_minutes
import com.byagowi.persiancalendar.ui.common.DatePickerContent
import com.byagowi.persiancalendar.ui.common.SegmentedButtonItemsPicker
import com.byagowi.persiancalendar.ui.common.calendarPickerHeight
import com.byagowi.persiancalendar.ui.converter.Calculator
import com.byagowi.persiancalendar.ui.converter.ConverterPanes
import com.byagowi.persiancalendar.ui.converter.ConverterScreenMode
import com.byagowi.persiancalendar.ui.converter.QrCode
import com.byagowi.persiancalendar.ui.converter.TextWithSlideAnimation
import com.byagowi.persiancalendar.ui.converter.TimeZonePanes
import com.byagowi.persiancalendar.ui.converter.TimeZoneWheels
import kotlinx.browser.localStorage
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
private fun DateWheels(state: CalendarState, type: Calendar, day: Jdn, select: (Jdn) -> Unit) {
    DatePickerContent(
        numeral = numeral,
        weekDayTitle = { weekdays[it.ordinal] },
        monthLabel = { "${monthNames(type)[it - 1]} (${it.num()})" },
        today = state.current,
        calendar = type,
        pendingConfirms = remember { mutableStateListOf() },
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
    AlertDialog(
        onDismissRequest = close,
        title = { Text(day.label(state.mainCalendar)) },
        text = { DateWheels(state, state.mainCalendar, day) { day = it } },
        confirmButton = {
            val focusManager = LocalFocusManager.current
            TextButton({
                focusManager.clearFocus()
                select(day)
                close()
            }) { Text(stringResource(Res.string.accept)) }
        },
        dismissButton = { TextButton(close) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
fun Converter(state: CalendarState) {
    val size = LocalWindowInfo.current.containerDpSize
    var expanded by remember { mutableStateOf(true) }
    Panel(Modifier.fillMaxSize()) {
        val mode = state.mode
        if (mode == ConverterScreenMode.CONVERTER || mode == ConverterScreenMode.DISTANCE) {
            val controls: @Composable () -> Unit = {
                SegmentedButtonItemsPicker(
                    value = state.calendar,
                    items = state.calendarOrder.associateWith { stringResource(it.title) },
                    onValueChange = { state.calendar = it },
                    backgroundColor = MaterialTheme.colorScheme.surface,
                    height = calendarPickerHeight(),
                    isGradient = true,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
                DateWheels(state, state.calendar, state.selected) { state.selected = it }
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
                ConverterPanes(
                    landscape = size.width > size.height,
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
                        DateWheels(state, state.calendar, state.otherDay) { state.otherDay = it }
                    },
                )
            }
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 24.dp)) {
            val landscape = size.width > size.height
            if (mode == ConverterScreenMode.TIME_ZONES) TimeZones(state, landscape)
            else key(mode) {
                val direction = LocalLayoutDirection.current
                var visible by remember { mutableStateOf(false) }
                var fits by remember { mutableStateOf(true) }
                var reset by remember { mutableStateOf<(() -> Unit)?>(null) }
                var share by remember { mutableStateOf<((ShareFacilitator) -> Unit)?>(null) }
                val resetAction = if (visible) reset else null
                val shareAction = if (fits) share else null
                SideEffect {
                    state.resetConverter = resetAction
                    state.shareConverter = shareAction
                }
                DisposableEffect(Unit) {
                    onDispose {
                        state.resetConverter = null
                        state.shareConverter = null
                    }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (mode == ConverterScreenMode.CALCULATOR) Calculator(
                        landscape = landscape,
                        initialInput = remember { localStorage.getItem("calculator").orEmpty() },
                        saveInput = { localStorage.setItem("calculator", it) },
                        onShareActionChange = { share = it },
                        onResetActionChange = { reset = it },
                        onResetButtonVisibilityChange = { visible = it },
                    ) else QrCode(
                        landscape = landscape,
                        originalLayoutDirection = direction,
                        maxHorizontalHeight = (size.height - 112.dp).coerceAtLeast(96.dp),
                        onCapacityChange = { fits = it },
                        onShareActionChange = { share = it },
                        onResetActionChange = { reset = it },
                        onResetButtonVisibilityChange = { visible = it },
                    )
                }
            }
        }
    }
}

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun zones(): String = js("Intl.supportedValuesOf('timeZone').join(',')")

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun offsetMinutes(zone: String, millis: Double): Int = js(
    """{
        const parts = new Intl.DateTimeFormat('en-US', { timeZone: zone, timeZoneName: 'longOffset' })
            .formatToParts(new Date(millis));
        const name = parts.find(p => p.type === 'timeZoneName').value;
        return name === 'GMT' ? 0 : (name[3] === '-' ? -1 : 1) * (Number(name.slice(4,6)) * 60 + Number(name.slice(7)));
    }"""
)

@Composable
private fun TimeZones(state: CalendarState, landscape: Boolean) {
    var millis by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    val zones = remember {
        val now = millis.toDouble()
        (zones().split(",") + listOf("UTC", localZone())).distinct()
            .associateWith { offsetMinutes(it, now) }.entries.sortedBy { it.value }.map { it.key }
    }
    val selected = remember { mutableStateListOf(zones.indexOf(localZone()), zones.indexOf("UTC")) }
    val offsets = remember(millis) { mutableMapOf<Int, Int>() }
    fun offset(index: Int) = offsets.getOrPut(index) { offsetMinutes(zones[index], millis.toDouble()) }
    fun Int.pad() = toString().padStart(2, '0')

    @Composable
    fun Wheels(which: Int, modifier: Modifier) {
        val index = selected[which]
        val minutes = (millis / 60000 + offset(index)).mod(1440)
        TimeZoneWheels(
            numeral, zones.size, index,
            zoneLabel = {
                val value = offset(it)
                val sign = if (value < 0) "-" else "+"
                val name = zones[it].substringAfterLast('/').replace('_', ' ')
                "$name ($sign${(abs(value) / 60).pad()}:${(abs(value) % 60).pad()})"
            },
            hour = minutes / 60, minute = minutes % 60,
            onZone = { selected[which] = it },
            onHour = { millis += (it - minutes / 60) * 3600000L },
            onMinute = { millis += (it - minutes % 60) * 60000L },
            pendingConfirms = remember { mutableStateListOf() },
            modifier = modifier,
        )
    }
    val difference = abs(offset(selected[0]) - offset(selected[1]))
    val text = stringResource(Res.string.n_hours_minutes, (difference / 60).num(), (difference % 60).num())
    val summary = selected.joinToString("\n") {
        val minutes = (millis / 60000 + offset(it)).mod(1440)
        "${zones[it]}: ${minutes / 60}:${(minutes % 60).pad()}".num()
    }
    SideEffect { state.zonesText = summary }
    TimeZonePanes(landscape, text, { Wheels(0, it) }, { Wheels(1, it) })
}
