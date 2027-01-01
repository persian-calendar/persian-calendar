package com.byagowi.persiancalendar.ui.compass

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.ui.calendar.detectZoom
import com.byagowi.persiancalendar.ui.common.OverflowMenu
import com.byagowi.persiancalendar.ui.common.StopButton
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import io.github.cosinekitty.astronomy.Observer

@Composable
fun CompassPage(
    path: CompassPath,
    title: String,
    subtitle: String?,
    trueNorth: Boolean,
    qibla: Boolean,
    onTrueNorthChange: (Boolean) -> Unit,
    onQiblaChange: (Boolean) -> Unit,
    traditionalDay: Int?,
    stopped: Boolean,
    onStoppedChange: (Boolean) -> Unit,
    snackbar: SnackbarHostState,
    openLevel: () -> Unit,
    openMap: () -> Unit,
    showHelp: () -> Unit,
    navigationIcon: @Composable () -> Unit,
    surface: @Composable (Modifier, @Composable () -> Unit) -> Unit,
    angleDisplay: @Composable () -> Unit,
    heading: () -> Float,
    declination: Float,
    bearing: EarthPosition.EarthHeading?,
    observer: Observer?,
    instant: Long,
    sunProgress: Float,
    numeral: Numeral,
    kaaba: Painter,
    modifier: Modifier = Modifier,
    isGradient: Boolean = true,
    sliderColors: SliderColors = SliderDefaults.colors(),
    extraOptions: @Composable (() -> Unit) -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                title = { CompassTitle(title, subtitle) },
                navigationIcon = navigationIcon,
                actions = {
                    if (observer != null) {
                        CompassPathButton(path)
                        OverflowMenu { close ->
                            CompassOptions(trueNorth, qibla, onTrueNorthChange, onQiblaChange, traditionalDay, close)
                            extraOptions(close)
                        }
                    }
                },
            )
        },
    ) { padding ->
        surface(Modifier.padding(top = padding.calculateTopPadding())) {
            CompassContent(
                path = path,
                snackbar = snackbar,
                openLevel = openLevel,
                openMap = openMap,
                showHelp = showHelp,
                angle = angleDisplay,
                sliderColors = sliderColors,
                stop = { StopButton(stopped, isGradient = isGradient, onIsStoppedChange = onStoppedChange) },
            ) {
                var zoom by rememberSaveable { mutableFloatStateOf(1f) }
                CompassCanvas(
                    angle = heading, declination = declination, trueNorth = trueNorth,
                    qibla = bearing.takeIf { qibla }, observer = observer, timeInMillis = instant,
                    sunProgress = sunProgress, numeral = numeral, kaaba = kaaba, zoom = zoom,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .detectZoom { zoom = (zoom * it).coerceIn(1f, 2f) }
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.type == PointerEventType.Scroll) {
                                            zoom =
                                                (zoom - event.changes
                                                    .first()
                                                    .scrollDelta.y * .1f).coerceIn(1f, 2f)
                                        }
                                    }
                                }
                            },
                )
            }
        }
    }
}
