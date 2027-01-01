package com.byagowi.persiancalendar.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Jdn.Companion.dayMillis
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.destination
import com.byagowi.persiancalendar.ui.common.NavigationArrow
import com.byagowi.persiancalendar.ui.map.MapScreenContent
import com.byagowi.persiancalendar.ui.map.MapType
import com.byagowi.persiancalendar.ui.map.mapMenuHeight
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WorldMap(state: CalendarState, initial: Long, offset: Long) {
    var locating by remember { mutableStateOf(false) }
    var gpsFailed by remember { mutableStateOf(false) }
    val here = EarthPosition(state.location[0], state.location[1])
    MapScreenContent(
        initial, here.takeIf { state.savedLocation != null }, numeral, state::closePage,
        destinationHint = stringResource(Res.string.destination),
        shiftDays = { millis, days -> millis + days * dayMillis },
        navigation = { back -> NavigationArrow(1f, action = back) },
        datePicker = { millis, close, select ->
            val day = Jdn.fromUtcMillis(millis + offset)
            DateDialog(state, day, close) { select(millis + (it - day) * dayMillis) }
        },
        locationPicker = { point, dismiss, mark ->
            var editing by remember { mutableStateOf(point) }
            LaunchedEffect(point) {
                if (point == null) {
                    if (!supportsLocation) {
                        editing = here
                    } else {
                        locating = true
                        locate({ lat, lon ->
                            locating = false
                            editing = EarthPosition(lat, lon)
                        }, {
                            locating = false
                            gpsFailed = true
                            editing = here
                        })
                    }
                }
            }
            editing?.let {
                LocationDialog(
                    state, listOf(it.latitude, it.longitude, state.location[2]), gpsFailed,
                    {
                        gpsFailed = false
                        dismiss()
                    },
                ) { lat, lon -> mark(EarthPosition(lat, lon)) }
            }
        },
    ) { frame, tap, closeGlobe ->
        val [millis, layer, globe, grid, start, marker, destination] = frame
        val local = millis + offset
        if (!globe) Panel(Modifier.fillMaxSize().padding(top = (mapMenuHeight + 32).dp)) {}
        MapCanvas(layer, millis, Jdn.fromUtcMillis(local), globe, grid, start, marker, destination, tap, closeGlobe)
        if (locating) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        when (layer) {
            MapType.NONE, MapType.TECTONIC_PLATES, MapType.TIME_ZONES -> {
                ""
            }
            else -> {
                if (layer.isCrescentVisibility)
                    Jdn.fromUtcMillis(local).label(state.mainCalendar)
                else
                    local.labelWithTime(calendar = state.mainCalendar)
            }
        }
    }
}
