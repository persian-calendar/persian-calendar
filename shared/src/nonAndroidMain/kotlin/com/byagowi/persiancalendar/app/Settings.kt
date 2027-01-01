package com.byagowi.persiancalendar.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.generated.citiesStore
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.asr
import com.byagowi.persiancalendar.shared.generated.resources.asr_hanafi_juristic
import com.byagowi.persiancalendar.shared.generated.resources.astronomical_info_summary
import com.byagowi.persiancalendar.shared.generated.resources.astronomy
import com.byagowi.persiancalendar.shared.generated.resources.athan
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.calendars_priority
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.coordinates
import com.byagowi.persiancalendar.shared.generated.resources.dhuhr
import com.byagowi.persiancalendar.shared.generated.resources.enable_native_digits
import com.byagowi.persiancalendar.shared.generated.resources.english_month_examples
import com.byagowi.persiancalendar.shared.generated.resources.english_months
import com.byagowi.persiancalendar.shared.generated.resources.events
import com.byagowi.persiancalendar.shared.generated.resources.events_summary
import com.byagowi.persiancalendar.shared.generated.resources.fajr
import com.byagowi.persiancalendar.shared.generated.resources.gps_failed
import com.byagowi.persiancalendar.shared.generated.resources.gps_location
import com.byagowi.persiancalendar.shared.generated.resources.gps_location_help
import com.byagowi.persiancalendar.shared.generated.resources.hide_prayer_times
import com.byagowi.persiancalendar.shared.generated.resources.high_latitudes_method
import com.byagowi.persiancalendar.shared.generated.resources.hijri_offset
import com.byagowi.persiancalendar.shared.generated.resources.isha
import com.byagowi.persiancalendar.shared.generated.resources.language
import com.byagowi.persiancalendar.shared.generated.resources.latitude
import com.byagowi.persiancalendar.shared.generated.resources.location
import com.byagowi.persiancalendar.shared.generated.resources.location_help
import com.byagowi.persiancalendar.shared.generated.resources.longitude
import com.byagowi.persiancalendar.shared.generated.resources.maghrib
import com.byagowi.persiancalendar.shared.generated.resources.map_only
import com.byagowi.persiancalendar.shared.generated.resources.midnight
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.native_digits
import com.byagowi.persiancalendar.shared.generated.resources.pray_methods
import com.byagowi.persiancalendar.shared.generated.resources.prayer_athan
import com.byagowi.persiancalendar.shared.generated.resources.pref_ui
import com.byagowi.persiancalendar.shared.generated.resources.save_location
import com.byagowi.persiancalendar.shared.generated.resources.search_city
import com.byagowi.persiancalendar.shared.generated.resources.select_skin
import com.byagowi.persiancalendar.shared.generated.resources.show_device_calendar_events
import com.byagowi.persiancalendar.shared.generated.resources.show_device_calendar_events_summary
import com.byagowi.persiancalendar.shared.generated.resources.show_moon_in_scorpio_summary
import com.byagowi.persiancalendar.shared.generated.resources.sunrise
import com.byagowi.persiancalendar.shared.generated.resources.sunset
import com.byagowi.persiancalendar.shared.generated.resources.theme_dark
import com.byagowi.persiancalendar.shared.generated.resources.theme_default
import com.byagowi.persiancalendar.shared.generated.resources.theme_light
import com.byagowi.persiancalendar.shared.generated.resources.utc_offset
import com.byagowi.persiancalendar.shared.generated.resources.week_ends
import com.byagowi.persiancalendar.shared.generated.resources.week_number
import com.byagowi.persiancalendar.shared.generated.resources.week_number_summary
import com.byagowi.persiancalendar.shared.generated.resources.week_start
import com.byagowi.persiancalendar.ui.settings.SettingsCategories
import com.byagowi.persiancalendar.ui.settings.SettingsCategory
import com.byagowi.persiancalendar.ui.settings.SettingsChoiceRow
import com.byagowi.persiancalendar.ui.settings.SettingsGroup
import com.byagowi.persiancalendar.ui.settings.SettingsLayout
import com.byagowi.persiancalendar.ui.settings.SettingsSectionLayout
import com.byagowi.persiancalendar.ui.settings.SettingsSplitLayout
import com.byagowi.persiancalendar.ui.settings.SettingsSwitchRow
import com.byagowi.persiancalendar.ui.settings.SettingsTabs
import com.byagowi.persiancalendar.ui.settings.useSettingsPanes
import com.byagowi.persiancalendar.utils.prayerHourLabel
import com.byagowi.persiancalendar.utils.prayerTimesAt
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.MidnightMethod
import io.github.persiancalendar.praytimes.PrayTimes
import org.jetbrains.compose.resources.stringResource

private val keys = listOf("lat", "lon", "zone")
private val limits = listOf(89.0, 180.0, 14.0)
internal val defaultLocation = listOf(35.6892, 51.389, 3.5)

internal fun readLocation(): List<Double>? {
    return keys.mapIndexed { i, key ->
        getItem(key)?.toDoubleOrNull()?.takeIf { it in -limits[i]..limits[i] } ?: return null
    }
}

fun CalendarState.timesAt(date: Jdn): PrayTimes {
    val (lat, lon, zone) = location
    return date.prayerTimesAt(method, zone, Coordinates(lat, lon, 0.0), hanafi, highLatitudes, midnight)
}

fun hourLabel(hour: Double): String = prayerHourLabel(hour).num()

@Composable
internal fun prayerLabels() = listOf(
    stringResource(Res.string.prayer_athan, stringResource(Res.string.fajr)),
    stringResource(Res.string.sunrise), stringResource(Res.string.dhuhr), stringResource(Res.string.asr),
    stringResource(Res.string.sunset), stringResource(Res.string.maghrib), stringResource(Res.string.isha),
    stringResource(Res.string.midnight),
)

@Composable
fun prayerTimes(state: CalendarState): String = with(state.timesAt(state.selected)) {
    prayerLabels().zip(listOf(fajr, sunrise, dhuhr, asr, sunset, maghrib, isha, midnight))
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
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                options.forEach { (key, label) ->
                    SettingsChoiceRow(label, key == value, multiple = false) {
                        change(key)
                        open = false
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
                    SettingsChoiceRow(label, checked, multiple = true) {
                        pending = if (checked) pending - key else pending + key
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
    SettingsSwitchRow(title, summary, checked, onChange = change)
}

private val categories = listOf(SettingsCategory.InterfaceCalendar, SettingsCategory.LocationAthan)

@Composable
fun Settings(state: CalendarState) {
    val size = LocalWindowInfo.current.containerDpSize
    val index = if (state.locationSettings) 1 else 0
    val select: (Int) -> Unit = { state.locationSettings = it == 1 }
    @Composable
    fun Options() {
        Panel(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(key(index) { rememberScrollState() })) {
                if (state.locationSettings) LocationSettings(state) else InterfaceSettings(state)
            }
        }
    }
    if (useSettingsPanes()) SettingsSplitLayout(
        categories = { SettingsCategories(categories, index, select) },
        options = { Options() },
    ) else Column(Modifier.fillMaxSize()) {
        SettingsTabs(categories, index, size.width > size.height, select)
        Options()
    }
}

@Composable
private fun InterfaceSettings(state: CalendarState) {
    SettingsSectionLayout(Res.string.pref_ui)
    SettingsGroup {
        Choice(stringResource(Res.string.select_skin), state.theme, mapOf(
            "system" to stringResource(Res.string.theme_default),
            "dark" to stringResource(Res.string.theme_dark),
            "light" to stringResource(Res.string.theme_light),
        ), state::setAppearance)
        Choice(stringResource(Res.string.language), state.language, languages, state::selectLanguage)
        if (state.language == "fa") Option(
            stringResource(Res.string.english_months), stringResource(Res.string.english_month_examples), englishMonths,
        ) {
            englishMonths = it
            setItem("englishMonths", it.toString())
        }
        Option(stringResource(Res.string.native_digits), stringResource(Res.string.enable_native_digits), numeral == Numeral.PERSIAN) {
            numeral = if (it) Numeral.PERSIAN else Numeral.ARABIC
            setItem("digits", it.toString())
        }
    }
    SettingsSectionLayout(Res.string.calendar)
    SettingsGroup {
        MultiChoice(stringResource(Res.string.events), stringResource(Res.string.events_summary),
            state.eventGroups, EventGroup.entries.associateWith { stringResource(it.title) }) { groups ->
            state.eventGroups = groups
            state.updateIslamicCalendar()
            setItem("eventGroups", groups.joinToString(",") { it.name })
        }
        Option(stringResource(Res.string.show_device_calendar_events), stringResource(Res.string.show_device_calendar_events_summary), state.showNotes) {
            state.showNotes = it
            setItem("showNotes", it.toString())
        }
        Choice(stringResource(Res.string.calendars_priority), state.calendarOrder,
            calendars.flatMap { first ->
                val rest = calendars - first
                listOf(listOf(first) + rest, listOf(first) + rest.reversed())
            }.associateWith { order -> order.map { stringResource(it.title) }.joinToString(spacedComma) },
        ) { order ->
            state.calendarOrder = order
            state.calendar = order.first()
            setItem("calendarOrder", order.joinToString(",") { it.name })
        }
        Option(stringResource(Res.string.astronomy), stringResource(Res.string.astronomical_info_summary), state.zodiac) {
            state.zodiac = it
            setItem("zodiac", it.toString())
        }
        if (state.zodiac) Option(stringResource(Res.string.moon_in_scorpio),
            stringResource(Res.string.show_moon_in_scorpio_summary), state.scorpio) {
            state.scorpio = it
            setItem("scorpio", it.toString())
        }
        Choice(stringResource(Res.string.hijri_offset), state.hijriOffset, (-2..2).associateWith { it.num() }) {
            state.hijriOffset = it
            IslamicDate.islamicOffset = it
            setItem("hijri", it.toString())
        }
        Choice(stringResource(Res.string.week_start), state.weekStart, WeekDay.entries.associateWith { weekdays[it.ordinal] }) {
            state.weekStart = it
            setItem("weekStart", it.name)
        }
        MultiChoice(stringResource(Res.string.week_ends), WeekDay.entries.filter { it in state.weekends }
            .joinToString(spacedComma) { weekdays[it.ordinal] }, state.weekends, WeekDay.entries.associateWith { weekdays[it.ordinal] }) { days ->
            state.weekends = days
            setItem("weekends", days.joinToString(",") { it.name })
        }
        Option(stringResource(Res.string.week_number), stringResource(Res.string.week_number_summary), state.weekNumbers) {
            state.weekNumbers = it
            setItem("weeks", it.toString())
        }
    }
}

@Composable
private fun LocationSettings(state: CalendarState) {
    SettingsSectionLayout(Res.string.location)
    var picking by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<List<Double>?>(null) }
    var failed by remember { mutableStateOf(false) }
    SettingsGroup {
        if (supportsLocation) {
            var locating by remember { mutableStateOf(false) }
            SettingsLayout(
                stringResource(Res.string.gps_location), stringResource(Res.string.gps_location_help),
                Modifier.clickable(enabled = !locating) {
                    locating = true
                    locate({ lat, lon ->
                        locating = false
                        editing = listOf(lat, lon, state.location[2])
                    }, {
                        locating = false
                        failed = true
                        editing = state.location
                    })
                },
            )
        }
        SettingsLayout(
            stringResource(Res.string.location), stringResource(Res.string.location_help),
            Modifier.clickable { picking = true },
        )
        SettingsLayout(
            stringResource(Res.string.coordinates),
            state.cityName ?: state.savedLocation?.take(2)?.joinToString(spacedComma) { it.num() },
            Modifier.clickable { editing = state.location },
        )
        if (state.savedLocation != null) {
            SettingsLayout(stringResource(Res.string.hide_prayer_times), null, Modifier.clickable {
                keys.forEach(::removeItem)
                state.savedLocation = null
            })
        }
    }
    if (picking) {
        var query by remember { mutableStateOf("") }
        val cities = remember(query) {
            citiesStore.values.filter {
                it.key != "CUSTOM" && (query in it.fa || it.en.contains(query, true) ||
                    query in it.localizedName(state.language))
            }
        }
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { TextField(query, { query = it }, singleLine = true, label = { Text(stringResource(Res.string.search_city)) }) },
            text = {
                LazyColumn {
                    items(cities) { city ->
                        val country = when (state.language) {
                            "fa" -> city.countryFa
                            "ar" -> city.countryAr
                            "ckb" -> city.countryCkb
                            else -> city.countryEn
                        }.ifBlank { city.countryEn }
                        Text(city.localizedName(state.language) + spacedComma + country, Modifier.fillMaxWidth().clickable {
                            val zone = if (city.countryCode.equals("ir", ignoreCase = true)) 3.5 else state.location[2]
                            state.saveLocation(listOf(city.coordinates.latitude, city.coordinates.longitude, zone))
                            picking = false
                        }.padding(vertical = 10.dp))
                    }
                }
            },
            confirmButton = { TextButton({ picking = false }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
    editing?.let { location ->
        LocationDialog(state, location, failed, close = { editing = null; failed = false })
    }
    SettingsSectionLayout(Res.string.athan)
    SettingsGroup {
        Choice(stringResource(Res.string.pray_methods), state.method, CalculationMethod.entries.associateWith {
            stringResource(it.titleStringRes)
        }) {
            state.method = it
            state.midnight = it.defaultMidnight
            setItem("method", it.name)
            removeItem("midnight")
        }
        Choice(stringResource(Res.string.high_latitudes_method), state.highLatitudes, HighLatitudesMethod.entries.associateWith {
            stringResource(it.titleStringRes)
        }) {
            state.highLatitudes = it
            setItem("high", it.name)
        }
        if (!state.method.isJafari) Option(stringResource(Res.string.asr_hanafi_juristic), null, state.hanafi) {
            state.hanafi = it
            setItem("hanafi", it.toString())
        }
        val sunset = stringResource(Res.string.sunset)
        val sunrise = stringResource(Res.string.sunrise)
        val maghrib = stringResource(Res.string.maghrib)
        val fajr = stringResource(Res.string.prayer_athan, stringResource(Res.string.fajr))
        Choice(stringResource(Res.string.midnight), state.midnight, mapOf(
            MidnightMethod.MidSunsetToSunrise to "$sunset – $sunrise",
            MidnightMethod.MidSunsetToFajr to "$sunset – $fajr",
            MidnightMethod.MidMaghribToSunrise to "$maghrib – $sunrise",
            MidnightMethod.MidMaghribToFajr to "$maghrib – $fajr",
        ).filterKeys { state.method.isJafari || !it.isJafariOnly }) {
            state.midnight = it
            setItem("midnight", it.name)
        }
    }
    if (state.savedLocation != null) Text(prayerTimes(state), Modifier.padding(24.dp))
}

private fun CalendarState.saveLocation(values: List<Double>) {
    savedLocation = values
    values.forEachIndexed { i, v -> setItem(keys[i], v.toString()) }
}

@Composable
internal fun LocationDialog(
    state: CalendarState,
    location: List<Double>,
    gpsFailed: Boolean,
    close: () -> Unit,
    mark: ((Double, Double) -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(if (mark == null) Res.string.coordinates else Res.string.location)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (gpsFailed) Text(stringResource(Res.string.gps_failed))
                val fields = remember(location) { location.map { it.toString() }.toMutableStateList() }
                LocationFields(state, fields, close, mark)
            }
        },
        confirmButton = { TextButton(close) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun LocationFields(
    state: CalendarState,
    fields: MutableList<String>,
    close: () -> Unit,
    mark: ((Double, Double) -> Unit)?,
) {
    val values = fields.mapIndexed { i, text ->
        numeral.parseDouble(text)?.takeIf { it in -limits[i]..limits[i] }
    }
    listOf(
        stringResource(Res.string.latitude), stringResource(Res.string.longitude), stringResource(Res.string.utc_offset),
    ).forEachIndexed { index, label ->
        OutlinedTextField(fields[index], { fields[index] = it }, Modifier.fillMaxWidth(),
            label = { Text(label) }, isError = values[index] == null, singleLine = true)
    }
    Button(onClick = {
        state.saveLocation(values.filterNotNull())
        mark?.invoke(state.location[0], state.location[1])
        close()
    }, enabled = null !in values) { Text(stringResource(Res.string.save_location)) }
    if (mark != null) {
        val lat = values[0]
        val lon = values[1]
        TextButton({
            if (lat != null && lon != null) {
                mark(lat, lon)
                close()
            }
        }, enabled = lat != null && lon != null) {
            Text(stringResource(Res.string.map_only))
        }
    }
}
