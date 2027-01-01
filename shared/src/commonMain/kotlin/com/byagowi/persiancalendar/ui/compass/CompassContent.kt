package com.byagowi.persiancalendar.ui.compass

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_COMPASS
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_LEVEL
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MAP
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_STOP
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.above_ground
import com.byagowi.persiancalendar.shared.generated.resources.below_ground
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
import com.byagowi.persiancalendar.shared.generated.resources.show_sun_and_moon_path_in_24_hours
import com.byagowi.persiancalendar.shared.generated.resources.south
import com.byagowi.persiancalendar.shared.generated.resources.south_east
import com.byagowi.persiancalendar.shared.generated.resources.south_west
import com.byagowi.persiancalendar.shared.generated.resources.true_north
import com.byagowi.persiancalendar.shared.generated.resources.west
import com.byagowi.persiancalendar.ui.common.AppBottomAppBar
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuCheckableItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.screenBounds
import com.byagowi.persiancalendar.ui.common.screenElement
import com.byagowi.persiancalendar.ui.icons.in24HoursIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.infoIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.mapIcon
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

class CompassPath {
    val slider = SliderState(value = 0f, trackRange = 0f..24f)
    private var animation: Job? = null

    fun seek(hour: Float) {
        animation?.cancel()
        slider.value = hour
    }

    fun toggle(scope: CoroutineScope) {
        if (animation?.isActive == true || slider.value != 0f) return seek(0f)
        animation =
            scope.launch {
                animate(0f, 24f, animationSpec = tween(10_000)) { value, _ -> slider.value = value }
                slider.value = 0f
            }
    }
}

@Composable
fun CompassPathButton(path: CompassPath) {
    val scope = rememberCoroutineScope()
    AppIconButton(
        icon = in24HoursIcon,
        title = stringResource(Res.string.show_sun_and_moon_path_in_24_hours),
        modifier = Modifier.rotate(path.slider.value * 15f),
    ) { path.toggle(scope) }
}

@Composable
fun CompassTitle(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (subtitle != null)
            SelectionContainer {
                Text(subtitle, style = MaterialTheme.typography.titleSmall)
            }
    }
}

@Composable
fun CompassOptions(
    trueNorth: Boolean,
    qibla: Boolean,
    onTrueNorthChange: (Boolean) -> Unit,
    onQiblaChange: (Boolean) -> Unit,
    traditionalDay: Int?,
    close: () -> Unit,
) {
    AppDropdownMenuCheckableItem({ Text(stringResource(Res.string.true_north)) }, trueNorth) {
        onTrueNorthChange(it)
        close()
    }
    AppDropdownMenuCheckableItem({ Text(stringResource(Res.string.qibla)) }, qibla) {
        close()
        onQiblaChange(it)
    }
    if (traditionalDay != null) TraditionalDirections(traditionalDay)
}

@Composable
private fun TraditionalDirections(day: Int) {
    var show by remember { mutableStateOf(false) }
    AppDropdownMenuItem(text = {
        val directions =
            listOf(
                Res.string.east, Res.string.north_east, Res.string.north, Res.string.north_west,
                Res.string.west, Res.string.south_west, Res.string.south, Res.string.south_east,
            )
        val second =
            when (val index = (day - 1) % 10) {
                8 -> Res.string.below_ground
                9 -> Res.string.above_ground
                else -> directions[(8 - index) % 8]
            }
        val label =
            if (show)
                stringResource(
                    Res.string.compass_traditional_directions_result, stringResource(directions[(day - 1) % 8]),
                    stringResource(second),
                )
            else
                stringResource(Res.string.compass_traditional_directions)
        Crossfade(label, Modifier.animateContentSize(appContentSizeAnimationSpec)) { Text(it) }
    }) { show = !show }
}

@Composable
fun CompassContent(
    path: CompassPath,
    snackbar: SnackbarHostState,
    openLevel: () -> Unit,
    openMap: () -> Unit,
    showHelp: () -> Unit,
    angle: @Composable () -> Unit,
    stop: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    sliderColors: SliderColors = SliderDefaults.colors(),
    dial: @Composable () -> Unit,
) {
    Column(modifier) {
        Box(Modifier.weight(1f, fill = false)) {
            Box(Modifier.screenBounds(SHARED_CONTENT_KEY_COMPASS)) { dial() }
            androidx.compose.animation.AnimatedVisibility(
                visible = path.slider.value != 0f,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Slider(
                    state = path.slider,
                    onValueChange = path::seek,
                    colors = sliderColors,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        AppBottomAppBar(overlay = angle) {
            AppIconButton(
                vectorResource(Res.drawable.ic_level), stringResource(Res.string.level),
                Modifier.screenBounds(SHARED_CONTENT_KEY_LEVEL),
                onClick = openLevel,
            )
            AppIconButton(mapIcon, stringResource(Res.string.map), Modifier.screenBounds(SHARED_CONTENT_KEY_MAP), onClick = openMap)
            Spacer(Modifier.weight(1f))
            AppIconButton(infoIcon, stringResource(Res.string.help), onClick = showHelp)
            Spacer(Modifier.width(4.dp))
            Box(Modifier.screenElement(SHARED_CONTENT_KEY_STOP)) { stop() }
        }
    }
}
