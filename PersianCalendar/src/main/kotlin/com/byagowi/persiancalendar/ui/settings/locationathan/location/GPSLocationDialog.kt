package com.byagowi.persiancalendar.ui.settings.locationathan.location

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.byagowi.persiancalendar.LRM
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.continue_button
import com.byagowi.persiancalendar.shared.generated.resources.enable_location_services
import com.byagowi.persiancalendar.shared.generated.resources.gps_internet_description
import com.byagowi.persiancalendar.shared.generated.resources.latitude
import com.byagowi.persiancalendar.shared.generated.resources.location_access
import com.byagowi.persiancalendar.shared.generated.resources.longitude
import com.byagowi.persiancalendar.shared.generated.resources.phone_location_required
import com.byagowi.persiancalendar.shared.generated.resources.wait_for_gps
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import com.byagowi.persiancalendar.utils.friendlyName
import com.byagowi.persiancalendar.utils.geocode
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.saveLocation
import io.github.persiancalendar.praytimes.Coordinates
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal data class LocationFix(
    val coordinates: Coordinates,
    val accuracy: Float,
    val elapsedNanos: Long,
) {
    fun improves(previous: LocationFix?): Boolean {
        if (previous == null) return true
        val age = elapsedNanos - previous.elapsedNanos
        if (age < 0) return false
        return age >= 2.minutes.inWholeNanoseconds || accuracy < previous.accuracy ||
            (accuracy == previous.accuracy && age > 0 && coordinates != previous.coordinates)
    }
}

@Composable
private fun AskForLocationPermissionDialog(setGranted: (Boolean) -> Unit) {
    val launcher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { setGranted(it.entries.any()) }

    var showDialog by rememberSaveable { mutableStateOf(true) }
    if (showDialog)
        AppDialog(
            title = { Text(stringResource(Res.string.location_access)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                        launcher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
                    },
                ) { Text(stringResource(Res.string.continue_button)) }
            },
            dismissButton = {
                TextButton(onClick = { setGranted(false) }) { Text(stringResource(Res.string.cancel)) }
            },
            onDismissRequest = { setGranted(false) },
        ) {
            Text(
                stringResource(Res.string.phone_location_required),
                Modifier.padding(horizontal = SettingsHorizontalPaddingItem.dp),
            )
        }
}

@Composable
fun GPSLocationDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val numeral = LocalCalendarText.current.numeral
    val spacedColon = LocalCalendarText.current.spacedColon
    val context = LocalContext.current
    var isGranted by remember { mutableStateOf<Boolean?>(null) }
    if (ActivityCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) != PackageManager.PERMISSION_GRANTED
    ) {
        return if (isGranted == null)
            AskForLocationPermissionDialog { isGranted = it }
        else
            onDismissRequest()
    }

    val waitForGpsString = stringResource(Res.string.wait_for_gps)
    var message by remember { mutableStateOf(waitForGpsString) }
    var fix by remember { mutableStateOf<LocationFix?>(null) }
    val coordinates = fix?.coordinates
    var savedCoordinates by remember { mutableStateOf<Coordinates?>(null) }
    var disabledProviders by remember { mutableStateOf(emptySet<String>()) }
    val locationManager =
        remember { context.getSystemService<LocationManager>() } ?: return onDismissRequest()

    run {
        var showPhoneSettingsDialog by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(2.seconds)
            if (disabledProviders.size < 2) delay(10.seconds)
            if (fix != null) return@LaunchedEffect
            runCatching {
                if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    showPhoneSettingsDialog = true
                }
            }.onFailure(logException)
        }
        if (showPhoneSettingsDialog)
            return AppDialog(
                onDismissRequest = onDismissRequest,
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDismissRequest()
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }.onFailure(logException)
                        },
                    ) { Text(stringResource(Res.string.accept)) }
                },
            ) {
                Text(
                    stringResource(Res.string.gps_internet_description),
                    modifier = Modifier.padding(horizontal = SettingsHorizontalPaddingItem.dp),
                )
            }
    }

    val enableLocationServicesMessage = stringResource(Res.string.enable_location_services)
    LifecycleResumeEffect(locationManager) {
        disabledProviders = emptySet()
        var active = true
        val locationListener =
            object : LocationListener {
                @Suppress("OVERRIDE_DEPRECATION")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
                }

                override fun onLocationChanged(location: Location) {
                    if (!active) return
                    // GPS elevation is deliberately ignored, see #1011.
                    val candidate =
                        LocationFix(
                            Coordinates(location.latitude, location.longitude, .0),
                            if (location.hasAccuracy()) location.accuracy else Float.POSITIVE_INFINITY,
                            location.elapsedRealtimeNanos,
                        )
                    if (candidate.improves(fix)) fix = candidate
                }

                override fun onProviderEnabled(provider: String) {
                    disabledProviders -= provider
                    message = waitForGpsString
                }

                override fun onProviderDisabled(provider: String) {
                    disabledProviders += provider
                    if (disabledProviders.size >= 2) message = enableLocationServicesMessage
                }
            }

        for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            runCatching {
                if (provider in locationManager.allProviders) {
                    // Allow a stationary device to receive a more accurate fix.
                    locationManager.requestLocationUpdates(
                        provider, 5.seconds.inWholeMilliseconds, 0f, locationListener,
                    )
                }
            }.onFailure(logException)
        }

        onPauseOrDispose {
            active = false
            runCatching { locationManager.removeUpdates(locationListener) }.onFailure(logException)
        }
    }

    LaunchedEffect(coordinates) {
        if (coordinates == null || coordinates == savedCoordinates) return@LaunchedEffect
        val address = geocode(context, coordinates.latitude, coordinates.longitude)
        if (coordinates != fix?.coordinates) return@LaunchedEffect
        context.preferences.saveLocation(
            coordinates, address?.friendlyName.orEmpty(), address?.countryCode.orEmpty(),
        )
        savedCoordinates = coordinates
    }
    DisposableEffect(context) {
        onDispose {
            // Closing the dialog can cancel a lookup before its first save.
            val latest = fix?.coordinates
            if (latest != null && latest != savedCoordinates) {
                context.preferences.saveLocation(latest, "", "")
            }
        }
    }

    AppDialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        dismissButton =
            coordinates?.run {
                {
                    TextButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(Res.string.close)) }
                }
            },
    ) {
        Text(
            coordinates?.let {
                "%s$spacedColon$LRM%s°%s%s$spacedColon$LRM%s°".format(
                    stringResource(Res.string.latitude),
                    numeral.format("%.2f".format(Locale.ENGLISH, it.latitude)),
                    "\n",
                    stringResource(Res.string.longitude),
                    numeral.format("%.2f".format(Locale.ENGLISH, it.longitude)),
                )
            } ?: message,
            modifier =
                Modifier
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = (if (coordinates == null) 16 else 0).dp,
                    ).fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}
