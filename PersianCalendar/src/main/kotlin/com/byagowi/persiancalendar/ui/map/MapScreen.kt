package com.byagowi.persiancalendar.ui.map

import android.widget.Toast
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.PREF_SHOW_QIBLA_IN_COMPASS
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.today
import com.byagowi.persiancalendar.ui.FixStatusBarIconsColor
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.booleanPreference
import com.byagowi.persiancalendar.ui.common.DatePickerDialog
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.settings.locationathan.location.CoordinatesDialog
import com.byagowi.persiancalendar.ui.settings.locationathan.location.GPSLocationDialog
import com.byagowi.persiancalendar.utils.millisOn
import com.byagowi.persiancalendar.utils.shiftCalendarDays
import com.byagowi.persiancalendar.utils.toCivilDate
import com.byagowi.persiancalendar.utils.toEarthPosition
import com.byagowi.persiancalendar.utils.toGregorianCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import java.util.Date
import kotlin.math.abs

@Composable
fun SharedTransitionScope.MapScreen(
    navigateUp: () -> Unit,
    fromSettings: Boolean,
    initialTime: Long,
    today: Jdn,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    val zone = LocalContext.current.calendarTimeZone
    val mainCalendar = LocalCalendars.current.mainCalendar
    val coordinates = LocalContext.current.appSettings.location.coordinates
    val resources = LocalResources.current
    var mapDraw by remember(resources, calendarText, mainCalendar) { mutableStateOf(MapDraw(calendarText, mainCalendar, resources)) }

    var saveCoordinates by rememberSaveable { mutableStateOf(fromSettings) }
    MapScreenContent(
        initialTime, coordinates?.toEarthPosition(), numeral, navigateUp,
        shiftDays = { millis, days -> millis.shiftCalendarDays(days, zone) },
        navigation = { back -> NavigationNavigateUpIcon { back() } },
        datePicker = { millis, close, select ->
            val current = Date(millis).toGregorianCalendar(zone)
            DatePickerDialog(
                initialJdn = Jdn(current.toCivilDate()),
                onDismissRequest = close,
                today = today,
            ) { select(current.millisOn(it)) }
        },
        locationPicker = { point, close, mark ->
            if (point == null)
                GPSLocationDialog { close() }
            else
                CoordinatesDialog(
                    inputCoordinates = point.toCoordinates(),
                    isFromMap = true,
                    onDismissRequest = close,
                    saveCoordinates = saveCoordinates,
                    toggleSaveCoordinates = { saveCoordinates = it },
                    notifyChange = { mark(it.toEarthPosition()) },
                )
        },
        modifier = modifier,
        sheetAppearance = { FixStatusBarIconsColor() },
    ) { frame, tap, closeGlobe ->
        val [millis, mapType, showGlobeView, displayGrid, markedCoordinates, displayLocation, directPathDestination] = frame
        LaunchedEffect(resources, millis, mapType, calendarText, mainCalendar) {
            val requestedTime = millis
            val requestedType = mapType
            // The displayed renderer stays untouched until a complete replacement is ready.
            // withContext also prevents a canceled request from publishing a stale result.
            mapDraw =
                withContext(Dispatchers.Default) {
                    MapDraw(calendarText, mainCalendar, resources).apply { updateMapAsync(requestedTime, requestedType) }
                }
        }

        val context = LocalContext.current
        ScreenSurface(
            modifier =
                Modifier.padding(
                    top =
                        WindowInsets.systemBars
                            .asPaddingValues(LocalDensity.current)
                            .calculateTopPadding() + (16 + mapMenuHeight + 16).dp,
                ),
        ) { Box(Modifier.fillMaxSize()) }
        val kaaba = coordinates != null && displayLocation && booleanPreference(PREF_SHOW_QIBLA_IN_COMPASS, true)
        MapViewport(
            mapDraw, showGlobeView, stringResource(Res.string.map),
            onTap = { point ->
                if (abs(point.latitude) < 2 && abs(point.longitude) < 2 && displayGrid) {
                    Toast.makeText(context, "Null Island!", Toast.LENGTH_SHORT)?.show()
                } else {
                    tap(point)
                }
            },
            drawMap = { renderer, scale ->
                renderer.drawKaaba = kaaba
                renderer.drawMap(this, scale, displayLocation, markedCoordinates, directPathDestination, displayGrid)
            },
            // The legacy GL renderer expects a square texture.
            textureHeight = 2048,
            closeGlobe = closeGlobe,
        ) { GlobeView(it.asAndroidBitmap()) { closeGlobe() } }

        mapDraw.maskFormattedTime
    }
}
