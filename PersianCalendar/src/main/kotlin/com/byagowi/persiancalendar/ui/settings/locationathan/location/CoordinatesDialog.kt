package com.byagowi.persiancalendar.ui.settings.locationathan.location

import android.location.Address
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.altitude
import com.byagowi.persiancalendar.shared.generated.resources.altitude_praytime
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.coordinates
import com.byagowi.persiancalendar.shared.generated.resources.latitude
import com.byagowi.persiancalendar.shared.generated.resources.longitude
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.save
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.common.SwitchWithLabel
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.utils.friendlyName
import com.byagowi.persiancalendar.utils.geocode
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.saveLocation
import io.github.persiancalendar.praytimes.Coordinates
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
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
    val coordinates = inputCoordinates ?: coordinates
    val fields = listOf(Res.string.latitude, Res.string.longitude, Res.string.altitude)
    val state = (coordinates?.run { listOf(latitude, longitude, elevation) }
        ?: List(3) { .0 }).map { rememberSaveable { mutableStateOf(it.toString()) } }
    fun parseDouble(value: String): Double? = numeral.parseDouble(value.replace("°", ""))
    fun isValidPart(value: Double, i: Int): Boolean {
        return when (i) {
            0 -> abs(value) <= 90 // Valid latitudes
            1 -> abs(value) <= 180 // Valid longitudes
            else -> value in -418.0..8_849.0 // Altitude, from Dead Sea to Mount Everest
        }
    }

    val parts = state.mapIndexed { index, field ->
        if (index == 2 && field.value.isEmpty()) 0.0
        else parseDouble(field.value)?.takeIf { isValidPart(it, index) }
    }
    val context = LocalContext.current
    val address = rememberCoordinateAddress(parts[0], parts[1]) { latitude, longitude ->
        geocode(context, latitude, longitude)
    }
    val cityName = address?.friendlyName
    AppDialog(
        title = { Text(stringResource(Res.string.coordinates)) },
        neutralButton = {
            navigateToMap?.also {
                TextButton(
                    onClick = {
                        onDismissRequest()
                        navigateToMap()
                    },
                ) { Text(stringResource(Res.string.map)) }
            }
            if (isFromMap) SwitchWithLabel(
                stringResource(Res.string.save),
                checked = saveCoordinates,
            ) { toggleSaveCoordinates(it) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
        confirmButton = {
            TextButton(
                enabled = parts.all { it != null },
                onClick = {
                    val [latitude, longitude, altitude] = parts
                    if (latitude != null && longitude != null && altitude != null) {
                        val newCoordinates = Coordinates(latitude, longitude, altitude)
                        if (saveCoordinates) context.preferences.saveLocation(
                            coordinates = newCoordinates,
                            cityName = cityName.orEmpty(),
                            countryCode = address?.countryCode.orEmpty(),
                        )
                        notifyChange(newCoordinates)
                        onDismissRequest()
                    }
                },
            ) { Text(stringResource(Res.string.accept)) }
        },
        onDismissRequest = onDismissRequest,
        modifier = modifier.imePadding(),
    ) {
        fields.zip(state.withIndex()) { stringRes, [i, fieldState] ->
            val uiDirection = LocalLayoutDirection.current
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                TextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    label = {
                        CompositionLocalProvider(LocalLayoutDirection provides uiDirection) {
                            Text(stringResource(stringRes), modifier = Modifier.fillMaxWidth())
                        }
                    },
                    isError = parts[i] == null,
                    value = numeral.format(fieldState.value, isInEdit = true).let {
                        if (stringRes == Res.string.altitude) it else it.replace("°", "") + "°"
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    onValueChange = { fieldState.value = it },
                )
            }
        }.let {}
        Text(
            stringResource(Res.string.altitude_praytime),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        AnimatedVisibility(
            !cityName.isNullOrBlank(),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp),
        ) {
            AnimatedContent(
                targetState = cityName.orEmpty(),
                transitionSpec = appCrossfadeSpec,
            ) { state ->
                SelectionContainer { Text(state, style = MaterialTheme.typography.titleSmall) }
            }
        }
    }
}
