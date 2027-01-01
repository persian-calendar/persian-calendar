package com.byagowi.persiancalendar.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.kaabaLocation
import com.byagowi.persiancalendar.ui.astronomy.AstronomyMode
import com.byagowi.persiancalendar.ui.map.MapLayer
import com.byagowi.persiancalendar.ui.map.MapType
import com.byagowi.persiancalendar.ui.map.drawWorldMap
import com.byagowi.persiancalendar.ui.map.mapPoint
import com.byagowi.persiancalendar.ui.map.worldMapWidth
import com.byagowi.persiancalendar.utils.toEarthPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.round
import kotlin.math.roundToInt
import com.byagowi.persiancalendar.shared.R as Shared

internal fun EarthPosition.move(key: Key, zoom: Int): EarthPosition? {
    val step = 8.0 / zoom
    // A geographic eastward step always moves right, including in an RTL layout.
    return when (key) {
        Key.DirectionUp -> copy(latitude = (latitude + step).coerceAtMost(90.0))
        Key.DirectionDown -> copy(latitude = (latitude - step).coerceAtLeast(-90.0))
        Key.DirectionLeft -> copy(longitude = (longitude - step + 180).mod(360.0) - 180)
        Key.DirectionRight -> copy(longitude = (longitude + step + 180).mod(360.0) - 180)
        else -> null
    }
}

@Composable
internal fun MapScreen(state: TvState, focusRequester: FocusRequester) {
    val location = state.coordinates
    val home = location?.toEarthPosition() ?: EarthPosition(.0, .0)
    // A previous pan only applies to the location it started from.
    var center by key(home) { rememberSaveable { mutableStateOf(home) } }
    var zoom by rememberSaveable { mutableIntStateOf(1) }
    var grid by rememberSaveable { mutableStateOf(false) }
    var type by rememberSaveable { mutableStateOf(MapType.NONE) }
    var layerOpen by rememberSaveable { mutableStateOf(false) }
    var beforeMove by remember { mutableStateOf<EarthPosition?>(null) }
    val moving = beforeMove != null
    BackHandler(moving) {
        beforeMove?.let { center = it }
        beforeMove = null
    }

    val day = state.selected
    val live = type == MapType.DAY_NIGHT || type == MapType.MOON_VISIBILITY
    val millis = if (live && day == state.today) state.now / 60_000 * 60_000 else state.millis(day)
    val map by produceState<MapLayer?>(null, type, millis) {
        value = null
        value = withContext(Dispatchers.Default) { mapLayer(type, day, millis) }
    }
    val gap = Arrangement.spacedBy(8.dp)
    Column(Modifier.fillMaxSize(), verticalArrangement = gap) {
        Row(
            Modifier.background(MaterialTheme.colorScheme.surface, CircleShape).padding(6.dp),
            horizontalArrangement = gap, verticalAlignment = Alignment.CenterVertically,
        ) {
            TvAction(
                stringResource(if (moving) Shared.string.accept else R.string.sky_move),
                Modifier.weight(1f).focusRequester(focusRequester).onPreviewKeyEvent { event ->
                    if (!moving) return@onPreviewKeyEvent false
                    val next = center.move(event.key, zoom) ?: return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyDown) center = next
                    true
                },
                selected = moving,
            ) { beforeMove = if (moving) null else center }
            val zoomOut = stringResource(R.string.sky_zoom_out)
            val zoomIn = stringResource(R.string.sky_zoom_in)
            TvAction("−", Modifier.semantics { contentDescription = zoomOut }, enabled = zoom > 1) { zoom /= 2 }
            TvText(state.format(zoom) + "×")
            // The shared grid and route strokes grow with the map, so limit their width on TV.
            TvAction("+", Modifier.semantics { contentDescription = zoomIn }, enabled = zoom < 8) { zoom *= 2 }
            TvAction(stringResource(R.string.sky_layers), Modifier.weight(.85f)) { layerOpen = true }
            TvAction(stringResource(Shared.string.show_grid_label), selected = grid) { grid = !grid }
            TvAction(stringResource(R.string.sky_reset)) {
                center = home
                zoom = 1
            }
        }
        TvPanel(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                WorldMap(map ?: MapLayer(MapType.NONE), center, zoom, grid)
            }
            val heading = center.toEarthHeading(kaabaLocation)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                fun degrees(value: Double) = state.format((value * 1000).roundToInt() / 1000.0) + "°"
                TvText(stringResource(Shared.string.latitude) + " " + degrees(center.latitude))
                TvText(stringResource(Shared.string.longitude) + " " + degrees(center.longitude))
                TvText(
                    stringResource(Shared.string.qibla) + "  " + state.format(heading.heading.roundToInt() % 360) +
                        "°  ·  " + state.numeral.formatLongNumber(heading.km) + " " + stringResource(Shared.string.kilometer)
                )
            }
            Row(horizontalArrangement = gap, verticalAlignment = Alignment.CenterVertically) {
                TvDateAction(state, day) { state.selected = it }
                val status =
                    when {
                        moving -> stringResource(R.string.sky_move_hint)
                        map == null -> stringResource(R.string.sky_loading)
                        map?.type != type -> stringResource(R.string.sky_layer_error)
                        type == MapType.NONE -> stringResource(R.string.sky_north_up)
                        else -> stringResource(type.title) + if (live) "  ·  " + state.time(millis) else ""
                    }
                TvText(status, Modifier.weight(1f), muted = true)
                if (location == null) {
                    TvAction(stringResource(Shared.string.set_location)) { state.goTo(Destination.Settings) }
                }
            }
        }
    }
    if (layerOpen) {
        TvDialog(stringResource(R.string.sky_layers), { layerOpen = false }) {
            val current = remember { FocusRequester() }
            LaunchedEffect(Unit) { current.requestFocus() }
            MapType.entries.forEach { option ->
                val modifier = if (option == type) Modifier.focusRequester(current) else Modifier
                TvAction(stringResource(option.title), modifier.fillMaxWidth(), option == type) {
                    type = option
                    layerOpen = false
                }
            }
        }
    }
}

@Composable
private fun WorldMap(layer: MapLayer, point: EarthPosition, zoom: Int, grid: Boolean) {
    val sun = painterResource(AstronomyMode.SUN.icon)
    val moon = painterResource(AstronomyMode.MOON.icon)
    val description = stringResource(Shared.string.map)
    Canvas(Modifier.aspectRatio(2f).clipToBounds().semantics { contentDescription = description }) {
        val width = size.width * zoom
        val scale = width / worldMapWidth
        val origin = point.mapPoint * scale
        val top = (center.y - origin.y).coerceIn((size.height - width / 2).coerceAtMost(0f), 0f)
        // Align adjacent map tiles to whole pixels to keep the date line seamless.
        var left = round((center.x - origin.x).mod(width))
        if (left > 0) left -= width
        while (left < size.width) {
            translate(left, top) {
                scale(scale, pivot = Offset.Zero) {
                    drawWorldMap(
                        layer, scale, grid, displayLocation = false, origin = point, target = kaabaLocation,
                        markersScale = .55f * density,
                        decorations = {
                            drawCircle(Color.White, 6.dp.toPx() / scale, kaabaLocation.mapPoint)
                            drawCircle(Color.Black, 4.dp.toPx() / scale, kaabaLocation.mapPoint)
                        },
                        drawBody = { isSun, position, radius ->
                            translate(position.x - radius, position.y - radius) {
                                with(if (isSun) sun else moon) { draw(Size(radius * 2, radius * 2)) }
                            }
                        },
                        drawDistance = {},
                    )
                }
            }
            left += width
        }
        val cursor = Offset(center.x, top + origin.y)
        drawCircle(Color.Black, 9.dp.toPx(), cursor)
        drawCircle(Color.White, 7.dp.toPx(), cursor)
        drawCircle(Color(0xffc32626), 5.dp.toPx(), cursor)
    }
}
