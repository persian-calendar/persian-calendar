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
import androidx.compose.runtime.mutableIntStateOf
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
import com.byagowi.persiancalendar.LRM
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.spacedColon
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
import kotlin.time.Duration.Companion.seconds

@Composable
private fun AskForLocationPermissionDialog(setGranted: (Boolean) -> Unit) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { setGranted(it.entries.any()) }

    var showDialog by rememberSaveable { mutableStateOf(true) }
    if (showDialog) AppDialog(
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
    val context = LocalContext.current
    var isGranted by remember { mutableStateOf<Boolean?>(null) }
    if (ActivityCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) != PackageManager.PERMISSION_GRANTED
    ) {
        return if (isGranted == null) AskForLocationPermissionDialog { isGranted = it }
        else onDismissRequest()
    }

    val waitForGpsString = stringResource(Res.string.wait_for_gps)
    var message by remember { mutableStateOf(waitForGpsString) }
    var coordinates by remember { mutableStateOf<Coordinates?>(null) }
    var cityName by remember { mutableStateOf<String?>(null) }
    var countryCode by remember { mutableStateOf<String?>(null) }
    var disabledProviders by remember { mutableIntStateOf(0) }
    val locationManager =
        remember { context.getSystemService<LocationManager>() } ?: return onDismissRequest()

    run {
        var showPhoneSettingsDialog by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(2.seconds)
            if (disabledProviders < 2) delay(10.seconds)
            runCatching {
                if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    showPhoneSettingsDialog = true
                }
            }.onFailure(logException)
        }
        if (showPhoneSettingsDialog) return AppDialog(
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
    DisposableEffect(Unit) {
        val locationListener = object : LocationListener {
            @Suppress("OVERRIDE_DEPRECATION")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
            }

            override fun onLocationChanged(location: Location) {
                coordinates = Coordinates(location.latitude, location.longitude, location.altitude)
            }

            override fun onProviderEnabled(provider: String) {
                --disabledProviders
                message = waitForGpsString
            }

            override fun onProviderDisabled(provider: String) {
                ++disabledProviders
                if (disabledProviders >= 2) message = enableLocationServicesMessage
            }
        }

        if (LocationManager.GPS_PROVIDER in locationManager.allProviders) {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, 0, 0f, locationListener,
            )
        }
        if (LocationManager.NETWORK_PROVIDER in locationManager.allProviders) {
            locationManager.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER, 0, 0f, locationListener,
            )
        }

        onDispose {
            @Suppress("MissingPermission") if (ActivityCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_COARSE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
            ) locationManager.removeUpdates(locationListener)
        }
    }

    LaunchedEffect(coordinates) {
        // Remove elevation/altitude even from GPS, see #1011
        val coordinates = coordinates?.copy(elevation = .0) ?: return@LaunchedEffect
        context.preferences.saveLocation(coordinates, "", "")
        // Save it once before and once after geocode, just in case
        val address = geocode(context, coordinates.latitude, coordinates.longitude)
        countryCode = address?.countryCode
        cityName = address?.friendlyName
        context.preferences.saveLocation(coordinates, cityName.orEmpty(), countryCode.orEmpty())
    }

    AppDialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        dismissButton = coordinates?.run {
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
            modifier = Modifier
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = (if (coordinates == null) 16 else 0).dp,
                )
                .fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}
