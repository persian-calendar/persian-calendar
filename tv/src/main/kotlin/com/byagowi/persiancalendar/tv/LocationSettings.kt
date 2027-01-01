package com.byagowi.persiancalendar.tv

import android.Manifest
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.location.LocationManagerCompat
import com.byagowi.persiancalendar.generated.citiesStore
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import com.byagowi.persiancalendar.shared.R as SharedR

private enum class LocationDialog { City, Coordinates, Zone }

@Composable
internal fun LocationSettings(state: TvState, modifier: Modifier) {
    var dialog by rememberSaveable { mutableStateOf<LocationDialog?>(null) }
    val close = { dialog = null }
    val wide = Modifier.fillMaxWidth()
    TvText(state.city.ifBlank { stringResource(R.string.tv_no_location) })
    TvListItem(stringResource(R.string.tv_city), modifier) { dialog = LocationDialog.City }
    TvListItem(stringResource(SharedR.string.coordinates), wide) { dialog = LocationDialog.Coordinates }
    AutomaticLocation(state)
    val zone = gmtOffset(state.zone.getOffset(state.now) / 60_000)
    TvListItem(stringResource(R.string.tv_zones) + " · " + state.format(zone), wide) { dialog = LocationDialog.Zone }
    if (state.coordinates != null) {
        TvListItem(stringResource(R.string.tv_remove_location), wide) { state.setLocation(null, null, null) }
    }
    when (dialog) {
        LocationDialog.City -> CityPicker(state, close)
        LocationDialog.Coordinates -> CoordinatePicker(state, close)
        LocationDialog.Zone -> ZonePicker(state, close)
        null -> Unit
    }
}

@Composable
private fun CityPicker(state: TvState, close: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    val cities =
        remember(query) {
            val term = query.trim()
            citiesStore.values.filter {
                it.key != "CUSTOM" && (it.en.contains(term, true) || term in it.fa ||
                    it.countryEn.contains(term, true) || term in it.countryFa)
            }
        }
    LaunchedEffect(query) { list.scrollToItem(0) }
    TvDialog(stringResource(R.string.tv_city), close) {
        TvInput(stringResource(R.string.tv_search_city), query, { query = it }, Modifier.fillMaxWidth())
        if (cities.isEmpty())
            TvText(stringResource(R.string.tv_no_city))
        else
            LazyColumn(
                Modifier.height(206.dp).focusRestorer().padding(4.dp),
                state = list,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(cities, key = { it.key }) { city ->
                    val label = if (state.persian) "${city.fa}، ${city.countryFa}" else "${city.en}, ${city.countryEn}"
                    TvAction(label, Modifier.fillMaxWidth(), selected = state.coordinates == city.coordinates) {
                        val zone =
                            when (city.countryCode) {
                                "ir" -> "Asia/Tehran"
                                "af" -> "Asia/Kabul"
                                "iq" -> "Asia/Baghdad"
                                "tr" -> "Europe/Istanbul"
                                else -> null
                            }
                        state.setLocation(city.coordinates, city.key, zone?.let(TimeZone::getTimeZone))
                        close()
                    }
                }
            }
    }
}

internal fun parseCoordinate(value: String): Double? =
    buildString {
        value.trim().forEach { char ->
            append(
                when (char) {
                    '٫', ',' -> '.'
                    '−' -> '-'
                    else -> char.digitToIntOrNull()?.digitToChar() ?: char
                }
            )
        }
    }.toDoubleOrNull()

@Composable
private fun CoordinatePicker(state: TvState, close: () -> Unit) {
    var lat by rememberSaveable {
        mutableStateOf(
            state.coordinates
                ?.latitude
                ?.toString()
                .orEmpty()
        )
    }
    var lon by rememberSaveable {
        mutableStateOf(
            state.coordinates
                ?.longitude
                ?.toString()
                .orEmpty()
        )
    }
    val point = validCoordinates(parseCoordinate(lat), parseCoordinate(lon))
    TvDialog(stringResource(SharedR.string.coordinates), close) {
        TvInput(stringResource(SharedR.string.latitude), lat, { lat = it }, Modifier.fillMaxWidth())
        TvInput(stringResource(SharedR.string.longitude), lon, { lon = it }, Modifier.fillMaxWidth())
        if (point == null)
            TvText(stringResource(R.string.tv_bad_position), muted = true)
        else
            TvAction(stringResource(SharedR.string.save)) {
                state.setLocation(point, null)
                close()
            }
    }
}

internal fun gmtOffset(minutes: Int) =
    String.format(
        Locale.ROOT, "GMT%s%02d:%02d", if (minutes < 0) "-" else "+", abs(minutes) / 60, abs(minutes) % 60,
    )

@Composable
private fun ZonePicker(state: TvState, close: () -> Unit) {
    var minutes by rememberSaveable { mutableIntStateOf(state.zone.getOffset(state.now) / 60_000) }

    fun save(zone: TimeZone?) {
        state.setLocation(state.coordinates, state.prefs.getString("city", null), zone)
        close()
    }
    TvDialog(stringResource(R.string.tv_zones), close) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TvAction("−", enabled = minutes > -720) { minutes -= 15 }
            TvText(state.format(gmtOffset(minutes)))
            TvAction("+", enabled = minutes < 840) { minutes += 15 }
        }
        TvAction(stringResource(SharedR.string.save)) { save(TimeZone.getTimeZone(gmtOffset(minutes))) }
        TvAction(stringResource(R.string.tv_device_zone)) { save(null) }
    }
}

@Composable
private fun AutomaticLocation(state: TvState) {
    val context = LocalContext.current
    if (!remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION) }) return
    val manager = remember { context.getSystemService<LocationManager>() } ?: return
    val provider =
        remember {
            val providers = runCatching { manager.allProviders }.getOrNull().orEmpty()
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocationManager.FUSED_PROVIDER in providers -> LocationManager.FUSED_PROVIDER
                LocationManager.NETWORK_PROVIDER in providers -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
        } ?: return
    var message by remember { mutableIntStateOf(0) }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            state.locating = allowed
            message = if (allowed) 0 else R.string.tv_no_access
        }
    if (state.locating)
        DisposableEffect(manager, provider) {
            val signal = CancellationSignal()
            val started =
                runCatching {
                    if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                        manager.isProviderEnabled(provider)
                    ) {
                        LocationManagerCompat.getCurrentLocation(
                            manager, provider, signal, ContextCompat.getMainExecutor(context),
                        ) { location ->
                            if (!signal.isCanceled && state.locating) {
                                val point = validCoordinates(location?.latitude, location?.longitude)
                                if (point == null)
                                    message = R.string.tv_location_error
                                else
                                    state.setLocation(point, null, null)
                                state.locating = false
                            }
                        }
                        true
                    } else {
                        false
                    }
                }.getOrDefault(false)
            if (!started) {
                state.locating = false
                message = R.string.tv_location_error
            }
            onDispose {
                signal.cancel()
                state.locating = false
            }
        }
    TvListItem(
        stringResource(if (state.locating) R.string.tv_now else R.string.tv_find_location),
        Modifier.fillMaxWidth(), enabled = !state.locating,
    ) {
        runCatching { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
            .onFailure { message = R.string.tv_location_error }
    }
    if (message != 0) TvText(stringResource(message))
}
