package com.byagowi.persiancalendar.web

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.above_ground
import com.byagowi.persiancalendar.shared.generated.resources.below_ground
import com.byagowi.persiancalendar.shared.generated.resources.calibrate_compass_summary
import com.byagowi.persiancalendar.shared.generated.resources.compass
import com.byagowi.persiancalendar.shared.generated.resources.compass_not_found
import com.byagowi.persiancalendar.shared.generated.resources.compass_traditional_directions
import com.byagowi.persiancalendar.shared.generated.resources.compass_traditional_directions_result
import com.byagowi.persiancalendar.shared.generated.resources.east
import com.byagowi.persiancalendar.shared.generated.resources.help
import com.byagowi.persiancalendar.shared.generated.resources.ic_level
import com.byagowi.persiancalendar.shared.generated.resources.level
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.north
import com.byagowi.persiancalendar.shared.generated.resources.north_east
import com.byagowi.persiancalendar.shared.generated.resources.north_west
import com.byagowi.persiancalendar.shared.generated.resources.qibla
import com.byagowi.persiancalendar.shared.generated.resources.set_location
import com.byagowi.persiancalendar.shared.generated.resources.show_sun_and_moon_path_in_24_hours
import com.byagowi.persiancalendar.shared.generated.resources.south
import com.byagowi.persiancalendar.shared.generated.resources.south_east
import com.byagowi.persiancalendar.shared.generated.resources.south_west
import com.byagowi.persiancalendar.shared.generated.resources.true_north
import com.byagowi.persiancalendar.shared.generated.resources.west
import com.byagowi.persiancalendar.ui.RailDestination
import com.byagowi.persiancalendar.ui.common.AppBottomAppBar
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuCheckableItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.OverflowMenu
import com.byagowi.persiancalendar.ui.compass.CompassCanvas
import com.byagowi.persiancalendar.ui.icons.in24HoursIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.infoIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.mapIcon
import com.byagowi.persiancalendar.web.resources.denied
import com.byagowi.persiancalendar.web.resources.enable_sensor
import com.byagowi.persiancalendar.web.resources.kaaba
import io.github.cosinekitty.astronomy.Observer
import kotlinx.browser.localStorage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Clock
import com.byagowi.persiancalendar.web.resources.Res as WebRes

internal val kaabaLocation = EarthPosition(21.422522, 39.826181)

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
    if (state.levelOpen) return Level(state::closePage)
    val (latitude, longitude, zone) = state.location
    val offset = (zone * 3600000).toLong()
    if (state.mapOpen) return WorldMap(state, remember { Clock.System.now().toEpochMilliseconds() }, offset)

    val position = remember(state.savedLocation) {
        if (state.savedLocation != null) EarthPosition(latitude, longitude) else null
    }
    val observer = remember(position) { position?.let { Observer(latitude, longitude, 0.0) } }
    val bearing = remember(position) { position?.toEarthHeading(kaabaLocation) }
    var trueNorth by remember { mutableStateOf(localStorage.getItem("trueNorth") != "false") }
    var qibla by remember { mutableStateOf(localStorage.getItem("qibla") != "false") }
    var stopped by remember { mutableStateOf(false) }
    val orientation = rememberOrientation(stopped)
    val now = state.now
    val declination = remember(position, now) {
        if (position == null) 0f else magneticDeclination(latitude, longitude, now)
    }
    val angle = orientation?.heading?.toFloat() ?: 0f
    val scope = rememberCoroutineScope()
    var animation by remember { mutableStateOf<Job?>(null) }
    val slider = remember { SliderState(value = 0f, trackRange = 0f..24f) }
    val hours = slider.value
    val instant = now + (hours * 60).roundToInt() * 60000L
    val local = instant + offset
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        navigationIcon()
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                if (hours == 0f) stringResource(Res.string.compass) else local.timeLabel(),
                style = MaterialTheme.typography.titleLarge,
            )
            if (position != null) SelectionContainer {
                Text(state.cityName ?: remember(position) { position.label() }, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            }
        }
        if (position != null) {
            AppIconButton(
                in24HoursIcon, stringResource(Res.string.show_sun_and_moon_path_in_24_hours),
                Modifier.rotate(hours * 15),
            ) {
                animation?.cancel()
                if (hours != 0f) slider.value = 0f else animation = scope.launch {
                    animate(0f, 24f, animationSpec = tween(10000)) { value, _ -> slider.value = value }
                    slider.value = 0f
                }
            }
            OverflowMenu { close ->
                AppDropdownMenuCheckableItem({ Text(stringResource(Res.string.true_north)) }, trueNorth) {
                    trueNorth = it
                    localStorage.setItem("trueNorth", it.toString())
                    close()
                }
                AppDropdownMenuCheckableItem({ Text(stringResource(Res.string.qibla)) }, qibla) {
                    qibla = it
                    localStorage.setItem("qibla", it.toString())
                    close()
                }
                if (state.zodiac) TraditionalDirections(state.current.toIslamicDate().dayOfMonth)
            }
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val missingSensor = orientation?.heading == null
    val help = stringResource(if (missingSensor) Res.string.compass_not_found else Res.string.calibrate_compass_summary)
    LaunchedEffect(missingSensor, position, help) {
        if (missingSensor && position != null && help.isNotEmpty()) {
            delay(1000)
            if (snackbar.currentSnackbarData == null) snackbar.showSnackbar(help)
        }
    }
    Panel(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            var zoom by remember { mutableFloatStateOf(1f) }
            val scale = rememberTransformableState { _, factor, _, _ -> zoom = (zoom * factor).coerceIn(1f, 2f) }
            CompassCanvas(
                angle = { angle }, declination = declination, trueNorth = trueNorth,
                qibla = bearing.takeIf { qibla }, observer = observer, timeInMillis = instant,
                sunProgress = local.mod(dayMillis).toFloat() / dayMillis, numeral = numeral,
                kaaba = painterResource(WebRes.drawable.kaaba), zoom = zoom,
                modifier = Modifier.fillMaxSize().transformable(scale).pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll) {
                                zoom = (zoom - event.changes.first().scrollDelta.y * .1f).coerceIn(1f, 2f)
                            }
                        }
                    }
                },
            )
            androidx.compose.animation.AnimatedVisibility(hours != 0f) {
                Slider(
                    state = slider, onValueChange = { animation?.cancel(); slider.value = it },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        AppBottomAppBar(overlay = {
            AngleDisplay((angle + if (trueNorth) declination else 0f).roundToInt().mod(360).toString())
        }) {
            AppIconButton(vectorResource(Res.drawable.ic_level), stringResource(Res.string.level)) {
                state.openPage("level")
            }
            AppIconButton(mapIcon, stringResource(Res.string.map)) { state.openPage("map") }
            Spacer(Modifier.weight(1f))
            val enableSensor = stringResource(WebRes.string.enable_sensor)
            val setLocation = stringResource(Res.string.set_location)
            val denied = stringResource(WebRes.string.denied)
            AppIconButton(infoIcon, stringResource(Res.string.help)) {
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    val enable = missingSensor && !stopped && canRequestOrientation()
                    val action = when {
                        enable -> enableSensor
                        position == null -> setLocation
                        else -> null
                    }
                    if (snackbar.showSnackbar(help, action, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
                        if (enable) requestOrientation {
                            scope.launch { snackbar.showSnackbar(denied) }
                        } else {
                            state.locationSettings = true
                            state.navigate(RailDestination.Settings)
                        }
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            StopButton(stopped) { stopped = it }
        }
    }
}

@Composable
private fun TraditionalDirections(day: Int) {
    var show by remember { mutableStateOf(false) }
    AppDropdownMenuItem(text = {
        val directions = listOf(
            Res.string.east, Res.string.north_east, Res.string.north, Res.string.north_west,
            Res.string.west, Res.string.south_west, Res.string.south, Res.string.south_east,
        )
        val second = when (val index = (day - 1) % 10) {
            8 -> Res.string.below_ground
            9 -> Res.string.above_ground
            else -> directions[(8 - index) % 8]
        }
        Text(if (show) stringResource(
            Res.string.compass_traditional_directions_result, stringResource(directions[(day - 1) % 8]),
            stringResource(second),
        ) else stringResource(Res.string.compass_traditional_directions))
    }) { show = !show }
}
