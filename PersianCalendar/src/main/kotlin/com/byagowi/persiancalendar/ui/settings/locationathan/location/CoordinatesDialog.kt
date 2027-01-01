package com.byagowi.persiancalendar.ui.settings.locationathan.location

import android.location.Address
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.shared.generated.resources.coordinates
import com.byagowi.persiancalendar.shared.generated.resources.latitude
import com.byagowi.persiancalendar.shared.generated.resources.longitude
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.settings.CoordinateEditor
import com.byagowi.persiancalendar.utils.friendlyName
import com.byagowi.persiancalendar.utils.geocode
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.saveLocation
import io.github.persiancalendar.praytimes.Coordinates
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun rememberCoordinateAddress(
    latitude: Double?,
    longitude: Double?,
    lookup: suspend (Double, Double) -> Address?,
): Address? {
    var address by remember(latitude, longitude) { mutableStateOf<Address?>(null) }
    LaunchedEffect(latitude, longitude) {
        if (latitude == null || longitude == null) return@LaunchedEffect
        delay(300.milliseconds)
        address = lookup(latitude, longitude)
    }
    return address
}

@Composable
fun CoordinatesDialog(
    modifier: Modifier = Modifier,
    navigateToMap: (() -> Unit)? = null,
    inputCoordinates: Coordinates? = null,
    notifyChange: (Coordinates) -> Unit = {},
    saveCoordinates: Boolean = true,
    isFromMap: Boolean = false,
    toggleSaveCoordinates: (Boolean) -> Unit = {},
    onDismissRequest: () -> Unit,
) {
    val numeral = LocalCalendarText.current.numeral
    val coordinates = inputCoordinates ?: LocalContext.current.appSettings.location.coordinates
    val context = LocalContext.current
    CoordinateEditor(
        initial = coordinates?.run { listOf(latitude, longitude, elevation) } ?: List(3) { 0.0 },
        numeral = numeral,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        navigateToMap = navigateToMap,
        saveCoordinates = saveCoordinates,
        toggleSaveCoordinates = toggleSaveCoordinates.takeIf { isFromMap },
        resolve = { lat, lon ->
            rememberCoordinateAddress(lat, lon) { latitude, longitude ->
                geocode(context, latitude, longitude)
            }?.let { it.friendlyName to it.countryCode }
        },
        submit = { values, city, country ->
            val point = Coordinates(values[0], values[1], values[2])
            if (saveCoordinates)
                context.preferences.saveLocation(
                    coordinates = point, cityName = city, countryCode = country,
                )
            notifyChange(point)
        },
    )
}
