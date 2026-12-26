package com.byagowi.persiancalendar.web

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.generated.citiesStore
import com.byagowi.persiancalendar.shared.generated.resources.*
import com.byagowi.persiancalendar.ui.settings.*
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.praytimes.*
import kotlinx.browser.localStorage
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val keys = listOf("lat", "lon", "zone")
private val limits = listOf(89.0, 180.0, 14.0)
internal val defaultLocation = listOf(35.6892, 51.389, 3.5)

internal fun readLocation(): List<Double>? {
    return keys.mapIndexed { i, key ->
        localStorage.getItem(key)?.toDoubleOrNull()?.takeIf { it in -limits[i]..limits[i] } ?: return null
    }
}

fun CalendarState.timesAt(date: Jdn): PrayTimes {
    val (year, month, day) = date.toCivilDate()
    val (lat, lon, zone) = location
    return PrayTimes(method, year, month, day, zone, Coordinates(lat, lon, 0.0),
        if (hanafi && !method.isJafari) AsrMethod.Hanafi else AsrMethod.Standard, highLatitudes, midnight)
}

fun hourLabel(hour: Double): String {
    if (!hour.isFinite()) return "—"
    val minutes = (hour * 60).roundToInt().mod(1440)
    return "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}".num()
}

fun prayerTimes(state: CalendarState): String = with(state.timesAt(state.selected)) {
    listOf("اذان صبح" to fajr, "طلوع" to sunrise, "ظهر" to dhuhr, "عصر" to asr,
        "غروب" to sunset, "مغرب" to maghrib, "عشاء" to isha, "نیمه‌شب" to midnight)
        .joinToString("　") { (title, hour) -> "$title ${hourLabel(hour)}" }
}

@Composable
private fun <T> Choice(title: String, value: T, options: Map<T, String>, change: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SettingsLayout(title, options[value], Modifier.clickable { open = true })
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (key, label) ->
                    Row(Modifier.fillMaxWidth().clickable { change(key); open = false }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(value == key, null, Modifier.padding(end = 12.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = { TextButton({ open = false }) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun <T> MultiChoice(title: String, summary: String, value: Set<T>, options: Map<T, String>, change: (Set<T>) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SettingsLayout(title, summary, Modifier.clickable { open = true })
    if (!open) return
    var pending by remember { mutableStateOf(value) }
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (key, label) ->
                    val checked = key in pending
                    Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) {
                        pending = if (it) pending + key else pending - key
                    }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, null, Modifier.padding(end = 12.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = { TextButton({ change(pending); open = false }) { Text(stringResource(Res.string.accept)) } },
        dismissButton = { TextButton({ open = false }) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun Option(title: String, summary: String?, checked: Boolean, change: (Boolean) -> Unit) {
    SettingsLayout(
        title, summary, Modifier.toggleable(checked, role = Role.Switch, onValueChange = change),
        widget = { Switch(checked, onCheckedChange = null) },
    )
}

private val categories = listOf(SettingsCategory.InterfaceCalendar, SettingsCategory.LocationAthan)

@Composable
fun Settings(state: CalendarState) {
    val size = LocalWindowInfo.current.containerDpSize
    val index = if (state.locationSettings) 1 else 0
    val select: (Int) -> Unit = { state.locationSettings = it == 1 }
    val expanded = size.width >= 840.dp
    Row(Modifier.fillMaxSize()) {
        if (expanded) Box(Modifier.width(288.dp)) { SettingsCategories(categories, index, select) }
        Column(Modifier.weight(1f)) {
            if (!expanded) SettingsTabs(categories, index, size.width > size.height, select)
            Panel(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().verticalScroll(key(index) { rememberScrollState() })) {
                    if (state.locationSettings) LocationSettings(state) else InterfaceSettings(state)
                }
            }
        }
    }
}

@Composable
private fun InterfaceSettings(state: CalendarState) {
    SettingsSectionLayout(Res.string.pref_ui)
    Choice(stringResource(Res.string.select_skin), state.theme, mapOf(
        "system" to stringResource(Res.string.theme_default),
        "dark" to stringResource(Res.string.theme_dark),
        "light" to stringResource(Res.string.theme_light),
    ), state::setAppearance)
    Choice(stringResource(Res.string.language), state.language, languages, state::selectLanguage)
    if (state.language == "fa") Option("ماه‌های میلادی با نام انگلیسی", "جون، جولای، آگوست، …", englishMonths) {
        englishMonths = it
        localStorage.setItem("englishMonths", it.toString())
    }
    Option(stringResource(Res.string.native_digits), stringResource(Res.string.enable_native_digits), numeral == Numeral.PERSIAN) {
        numeral = if (it) Numeral.PERSIAN else Numeral.ARABIC
        localStorage.setItem("digits", it.toString())
    }
    SettingsSectionLayout(Res.string.calendar)
    MultiChoice(stringResource(Res.string.events), stringResource(Res.string.events_summary),
        state.eventGroups, EventGroup.entries.associateWith { it.title }) { groups ->
        state.eventGroups = groups
        state.updateIslamicCalendar()
        localStorage.setItem("eventGroups", groups.joinToString(",") { it.name })
    }
    Option(stringResource(Res.string.show_device_calendar_events), "نمایش یادداشت‌های این مرورگر", state.showNotes) {
        state.showNotes = it
        localStorage.setItem("showNotes", it.toString())
    }
    Choice(stringResource(Res.string.calendars_priority), state.calendarOrder,
        calendars.flatMap { first ->
            val rest = calendars - first
            listOf(listOf(first) + rest, listOf(first) + rest.reversed())
        }.associateWith { order -> order.map { stringResource(it.title) }.joinToString("، ") },
    ) { order ->
        state.calendarOrder = order
        state.calendar = order.first()
        localStorage.setItem("calendarOrder", order.joinToString(",") { it.name })
    }
    Option(stringResource(Res.string.astronomy), stringResource(Res.string.astronomical_info_summary), state.zodiac) {
        state.zodiac = it
        localStorage.setItem("zodiac", it.toString())
    }
    if (state.zodiac) Option(stringResource(Res.string.moon_in_scorpio),
        stringResource(Res.string.show_moon_in_scorpio_summary), state.scorpio) {
        state.scorpio = it
        localStorage.setItem("scorpio", it.toString())
    }
    Choice(stringResource(Res.string.hijri_offset), state.hijriOffset, (-2..2).associateWith { it.num() }) {
        state.hijriOffset = it
        IslamicDate.islamicOffset = it
        localStorage.setItem("hijri", it.toString())
    }
    Choice(stringResource(Res.string.week_start), state.weekStart, WeekDay.entries.associateWith { weekdays[it.ordinal] }) {
        state.weekStart = it
        localStorage.setItem("weekStart", it.name)
    }
    MultiChoice(stringResource(Res.string.week_ends), WeekDay.entries.filter { it in state.weekends }
        .joinToString("، ") { weekdays[it.ordinal] }, state.weekends, WeekDay.entries.associateWith { weekdays[it.ordinal] }) { days ->
        state.weekends = days
        localStorage.setItem("weekends", days.joinToString(",") { it.name })
    }
    Option(stringResource(Res.string.week_number), stringResource(Res.string.week_number_summary), state.weekNumbers) {
        state.weekNumbers = it
        localStorage.setItem("weeks", it.toString())
    }
}

@Composable
private fun LocationSettings(state: CalendarState) {
    SettingsSectionLayout(Res.string.location)
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val fields = remember { state.location.map { it.toString() }.toMutableStateList() }
        var picking by remember { mutableStateOf(false) }
        TextButton({ picking = true }) { Text("انتخاب شهر") }
        if (picking) {
            var query by remember { mutableStateOf("") }
            val cities = remember(query) {
                citiesStore.values.filter { it.key != "CUSTOM" && (query in it.fa || it.en.contains(query, true)) }
            }
            AlertDialog(
                onDismissRequest = { picking = false },
                title = { TextField(query, { query = it }, singleLine = true, label = { Text("جستجوی شهر") }) },
                text = {
                    LazyColumn {
                        items(cities) { city ->
                            Text(city.fa + "، " + city.countryFa, Modifier.fillMaxWidth().clickable {
                                fields[0] = city.coordinates.latitude.toString()
                                fields[1] = city.coordinates.longitude.toString()
                                if (city.countryCode == "ir") fields[2] = "3.5"
                                picking = false
                            }.padding(vertical = 10.dp))
                        }
                    }
                },
                confirmButton = { TextButton({ picking = false }) { Text(stringResource(Res.string.cancel)) } },
            )
        }
        LocationFields(state, fields)
    }
    SettingsSectionLayout(Res.string.athan)
    Choice(stringResource(Res.string.pray_methods), state.method, CalculationMethod.entries.associateWith {
        stringResource(it.titleStringRes)
    }) {
        state.method = it
        state.midnight = it.defaultMidnight
        localStorage.setItem("method", it.name)
        localStorage.removeItem("midnight")
    }
    Choice(stringResource(Res.string.high_latitudes_method), state.highLatitudes, HighLatitudesMethod.entries.associateWith {
        stringResource(it.titleStringRes)
    }) {
        state.highLatitudes = it
        localStorage.setItem("high", it.name)
    }
    if (!state.method.isJafari) Option(stringResource(Res.string.asr_hanafi_juristic), null, state.hanafi) {
        state.hanafi = it
        localStorage.setItem("hanafi", it.toString())
    }
    Choice(stringResource(Res.string.midnight), state.midnight, mapOf(
        MidnightMethod.MidSunsetToSunrise to "غروب تا طلوع",
        MidnightMethod.MidSunsetToFajr to "غروب تا اذان صبح",
        MidnightMethod.MidMaghribToSunrise to "مغرب تا طلوع",
        MidnightMethod.MidMaghribToFajr to "مغرب تا اذان صبح",
    ).filterKeys { state.method.isJafari || !it.isJafariOnly }) {
        state.midnight = it
        localStorage.setItem("midnight", it.name)
    }
    Text(prayerTimes(state), Modifier.padding(24.dp))
}

@Composable
internal fun LocationFields(
    state: CalendarState,
    fields: MutableList<String>,
    mark: ((Double, Double) -> Unit)? = null,
) {
    val values = fields.mapIndexed { i, text ->
        numeral.parseDouble(text)?.takeIf { it in -limits[i]..limits[i] }
    }
    listOf("عرض جغرافیایی", "طول جغرافیایی", "اختلاف ساعت با UTC").forEachIndexed { index, label ->
        OutlinedTextField(fields[index], { fields[index] = it }, Modifier.fillMaxWidth(),
            label = { Text(label) }, isError = values[index] == null, singleLine = true)
    }
    Button(onClick = {
        state.savedLocation = values.filterNotNull()
        state.location.forEachIndexed { i, v -> localStorage.setItem(keys[i], v.toString()) }
        mark?.invoke(state.location[0], state.location[1])
    }, enabled = null !in values) { Text("ذخیرهٔ موقعیت") }
    if (mark != null) {
        val lat = values[0]
        val lon = values[1]
        TextButton({ if (lat != null && lon != null) mark(lat, lon) }, enabled = lat != null && lon != null) {
            Text("فقط روی نقشه نشان بده")
        }
    }
}
