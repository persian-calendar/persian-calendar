package com.byagowi.persiancalendar.ui.settings.locationathan

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.generated.citiesStore
import com.byagowi.persiancalendar.ui.settings.LocationPreferences
import com.byagowi.persiancalendar.ui.settings.locationathan.location.CoordinatesDialog
import com.byagowi.persiancalendar.ui.settings.locationathan.location.GPSLocationDialog
import com.byagowi.persiancalendar.ui.settings.locationathan.location.LocationDialog
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.saveCity

@Composable
fun LocationSettings(
    modifier: Modifier = Modifier,
    navigateToMap: (() -> Unit)? = null,
) {
    val [coordinates, cityName] = LocalContext.current.appSettings.location
    val context = LocalContext.current
    LocationPreferences(
        summary = cityName,
        hasLocation = coordinates != null,
        gps = { GPSLocationDialog(onDismissRequest = it) },
        city = { LocationDialog(onDismissRequest = it) },
        edit = { CoordinatesDialog(navigateToMap = navigateToMap, onDismissRequest = it) },
        hide = { citiesStore["CUSTOM"]?.let { context.preferences.saveCity(it) } },
        modifier = modifier,
    )
}
