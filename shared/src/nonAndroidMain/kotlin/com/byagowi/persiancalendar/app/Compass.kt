package com.byagowi.persiancalendar.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Jdn.Companion.dayMillis
import com.byagowi.persiancalendar.entities.kaabaLocation
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.calibrate_compass_summary
import com.byagowi.persiancalendar.shared.generated.resources.compass
import com.byagowi.persiancalendar.shared.generated.resources.compass_not_found
import com.byagowi.persiancalendar.shared.generated.resources.denied
import com.byagowi.persiancalendar.shared.generated.resources.enable_sensor
import com.byagowi.persiancalendar.shared.generated.resources.help
import com.byagowi.persiancalendar.shared.generated.resources.kaaba
import com.byagowi.persiancalendar.shared.generated.resources.level
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.qibla
import com.byagowi.persiancalendar.shared.generated.resources.set_location
import com.byagowi.persiancalendar.ui.RailDestination
import com.byagowi.persiancalendar.ui.common.AngleDisplay
import com.byagowi.persiancalendar.ui.compass.CompassPage
import com.byagowi.persiancalendar.ui.compass.CompassPath
import io.github.cosinekitty.astronomy.Observer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

private fun EarthPosition.label(): String {
    fun dms(value: Double): String {
        val full = abs(value)
        val fraction = full - full.toInt()

        fun two(v: Double) = v.toInt().toString().padStart(2, '0')
        return "${full.toInt()}°${two(fraction * 60)}′${two(fraction * 3600 % 60)}″"
    }
    return dms(latitude) + (if (latitude >= 0) "N " else "S ") + dms(longitude) + if (longitude >= 0) "E" else "W"
}

@Composable
internal fun Compass(state: CalendarState, navigationIcon: @Composable () -> Unit) {
    val (latitude, longitude, zone) = state.location
    val offset = (zone * 3600000).toLong()

    val position =
        remember(state.savedLocation) {
            if (state.savedLocation != null) EarthPosition(latitude, longitude) else null
        }
    val observer = remember(position) { position?.let { Observer(latitude, longitude, 0.0) } }
    val bearing = remember(position) { position?.toEarthHeading(kaabaLocation) }
    var trueNorth by remember { mutableStateOf(getItem("trueNorth") != "false") }
    var qibla by remember { mutableStateOf(getItem("qibla") != "false") }
    var stopped by remember { mutableStateOf(false) }
    val orientation = rememberOrientation(stopped)
    val now = state.now
    val declination =
        remember(position, now) {
            if (position == null) 0f else magneticDeclination(latitude, longitude, now)
        }
    val angle = orientation?.heading?.toFloat() ?: 0f
    val scope = rememberCoroutineScope()
    val path = remember { CompassPath() }
    val hours = path.slider.value
    val instant = now + (hours * 60).roundToInt() * 60000L
    val local = instant + offset
    val snackbar = remember { SnackbarHostState() }
    val missingSensor = orientation?.heading == null
    val help = stringResource(if (missingSensor) Res.string.compass_not_found else Res.string.calibrate_compass_summary)
    LaunchedEffect(missingSensor, position, help) {
        if (missingSensor && position != null && help.isNotEmpty()) {
            delay(1000)
            if (snackbar.currentSnackbarData == null) snackbar.showSnackbar(help)
        }
    }
    val enableSensor = stringResource(Res.string.enable_sensor)
    val setLocation = stringResource(Res.string.set_location)
    val denied = stringResource(Res.string.denied)
    CompassPage(
        path = path,
        title = if (hours == 0f) stringResource(Res.string.compass) else local.timeLabel(),
        subtitle = position?.let { state.cityName ?: remember(it) { it.label() } },
        trueNorth = trueNorth,
        qibla = qibla,
        onTrueNorthChange = {
            trueNorth = it
            setItem("trueNorth", it.toString())
        },
        onQiblaChange = {
            qibla = it
            setItem("qibla", it.toString())
        },
        traditionalDay = if (state.zodiac) state.current.toIslamicDate().dayOfMonth else null,
        stopped = stopped,
        onStoppedChange = { stopped = it },
        snackbar = snackbar,
        openLevel = { state.openPage("level") },
        openMap = { state.openPage("map") },
        showHelp = {
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val enable = missingSensor && !stopped && canRequestOrientation()
                val action =
                    when {
                        enable -> enableSensor
                        position == null -> setLocation
                        else -> null
                    }
                if (snackbar.showSnackbar(help, action, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
                    if (enable) {
                        requestOrientation {
                            scope.launch { snackbar.showSnackbar(denied) }
                        }
                    } else {
                        state.locationSettings = true
                        state.navigate(RailDestination.Settings)
                    }
                }
            }
        },
        navigationIcon = navigationIcon,
        surface = { modifier, content -> Panel(modifier.fillMaxSize()) { content() } },
        angleDisplay = { AngleDisplay((angle + if (trueNorth) declination else 0f).roundToInt().mod(360).toString(), angleFont) },
        heading = { angle },
        declination = declination,
        bearing = bearing,
        observer = observer,
        instant = instant,
        sunProgress = local.mod(dayMillis).toFloat() / dayMillis,
        numeral = numeral,
        kaaba = painterResource(Res.drawable.kaaba),
    )
}
