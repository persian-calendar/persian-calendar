package com.byagowi.persiancalendar.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.ui.common.MapTimeArrow
import kotlinx.coroutines.delay
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

data class MapFrame(
    val millis: Long,
    val layer: MapType,
    val globe: Boolean,
    val grid: Boolean,
    val origin: EarthPosition?,
    val marker: Boolean,
    val destination: EarthPosition?,
)

@Composable
fun MapScreenContent(
    initialTime: Long,
    location: EarthPosition?,
    numeral: Numeral,
    navigateUp: () -> Unit,
    shiftDays: (Long, Int) -> Long,
    navigation: @Composable (() -> Unit) -> Unit,
    datePicker: @Composable (Long, () -> Unit, (Long) -> Unit) -> Unit,
    locationPicker: @Composable (EarthPosition?, () -> Unit, (EarthPosition) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    destinationHint: String? = null,
    sheetAppearance: @Composable () -> Unit = {},
    render: @Composable (MapFrame, (EarthPosition) -> Unit, () -> Unit) -> String,
) {
    val timeInMillis = rememberSaveable { mutableLongStateOf(initialTime) }
    var mapType by rememberSaveable { mutableStateOf(MapType.DAY_NIGHT) }
    var displayLocation by rememberSaveable { mutableStateOf(true) }
    var displayGrid by rememberSaveable { mutableStateOf(false) }
    var isDirectPathMode by rememberSaveable { mutableStateOf(false) }
    var markedCoordinates by rememberSaveable(location) {
        mutableStateOf(location)
    }
    var dialogInputCoordinates by rememberSaveable { mutableStateOf<EarthPosition?>(null) }
    var directPathDestination by rememberSaveable { mutableStateOf<EarthPosition?>(null) }

    LaunchedEffect(Unit) {
        val interval = 1.minutes.inWholeMilliseconds
        while (true) {
            delay(timeMillis = interval)
            timeInMillis.longValue += interval
        }
    }

    var showGlobeView by rememberSaveable { mutableStateOf(false) }
    var showLocationPicker by rememberSaveable { mutableStateOf(false) }

    fun pickLocation(point: EarthPosition? = null) {
        dialogInputCoordinates = point
        showLocationPicker = true
    }
    if (showLocationPicker)
        locationPicker(dialogInputCoordinates, { showLocationPicker = false }) {
            markedCoordinates = it
            displayLocation = true
        }

    var showMapTypesDialog by rememberSaveable { mutableStateOf(false) }
    if (showMapTypesDialog)
        @OptIn(ExperimentalMaterial3Api::class) ModalBottomSheet(
            sheetState =
                rememberBottomSheetState(
                    initialValue = Hidden,
                    enabledValues = setOf(Hidden, Expanded),
                ),
            onDismissRequest = { showMapTypesDialog = false },
        ) {
            sheetAppearance()
            MapLayerOptions {
                showMapTypesDialog = false
                mapType = it
            }
        }

    val frame =
        MapFrame(
            timeInMillis.longValue, mapType, showGlobeView, displayGrid,
            markedCoordinates, displayLocation, directPathDestination,
        )
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val formattedTime =
            render(frame, { point ->
                if (isDirectPathMode) directPathDestination = point else pickLocation(point)
            }, { showGlobeView = false })

        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            MapToolbar(
                showGlobeView, isDirectPathMode, displayGrid,
                markedCoordinates != null && displayLocation, mapType != MapType.NONE,
                onGlobe = { showGlobeView = !showGlobeView },
                onDirect = {
                    if (markedCoordinates == null) {
                        pickLocation()
                    } else {
                        directPathDestination = directPathDestination.takeIf { !isDirectPathMode }
                        isDirectPathMode = !isDirectPathMode
                    }
                },
                onGrid = { displayGrid = !displayGrid },
                onGps = { pickLocation() },
                onMarker = {
                    if (markedCoordinates == null) {
                        pickLocation()
                    } else {
                        displayLocation = !displayLocation
                    }
                },
                onLayers = {
                    if (mapType == MapType.NONE) {
                        showMapTypesDialog = true
                    } else {
                        mapType = MapType.NONE
                    }
                },
                content = {
                    navigation { if (showGlobeView) showGlobeView = false else navigateUp() }
                },
            )
        }
        var showDatePickerDialog by rememberSaveable { mutableStateOf(false) }
        if (showDatePickerDialog)
            datePicker(timeInMillis.longValue, { showDatePickerDialog = false }) {
                timeInMillis.longValue = it
            }
        Column(Modifier.align(Alignment.BottomCenter).safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (destinationHint != null && isDirectPathMode && !showGlobeView && directPathDestination == null) {
                Surface(Modifier.padding(8.dp, 16.dp), shape = CircleShape) {
                    Text(destinationHint, Modifier.padding(12.dp, 4.dp))
                }
            }
            MapTimeBar(
                formattedTime = formattedTime,
                onPickDate = { showDatePickerDialog = true },
                onReset = { timeInMillis.longValue = Clock.System.now().toEpochMilliseconds() },
            ) { previous ->
                MapTimeArrow(
                    previous, mapType.isCrescentVisibility, numeral,
                    shiftDays = { timeInMillis.longValue = shiftDays(timeInMillis.longValue, it) },
                    shiftHours = { timeInMillis.longValue += it.hours.inWholeMilliseconds },
                )
            }
        }
    }
}
