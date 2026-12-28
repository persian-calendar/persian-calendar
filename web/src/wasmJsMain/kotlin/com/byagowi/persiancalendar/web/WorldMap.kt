package com.byagowi.persiancalendar.web

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.shared.generated.resources.days
import com.byagowi.persiancalendar.shared.generated.resources.hours
import com.byagowi.persiancalendar.shared.generated.resources.location
import com.byagowi.persiancalendar.shared.generated.resources.navigate_up
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.today
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.icons.material.filled.arrowBackIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowLeftIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowRightIcon
import com.byagowi.persiancalendar.ui.map.MapToolbar
import com.byagowi.persiancalendar.ui.map.MapType
import com.byagowi.persiancalendar.ui.map.mapMenuHeight
import com.byagowi.persiancalendar.web.resources.destination
import com.byagowi.persiancalendar.web.resources.gps_failed
import com.byagowi.persiancalendar.web.resources.layers
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import com.byagowi.persiancalendar.web.resources.Res as WebRes

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun locate(found: (Double, Double) -> Unit, failed: () -> Unit): Unit = js(
    """navigator.geolocation ? navigator.geolocation.getCurrentPosition(
        p => found(p.coords.latitude, p.coords.longitude), () => failed(), {timeout: 15000}
    ) : failed()"""
)

@Composable
internal fun WorldMap(state: CalendarState, initial: Long, offset: Long) {
    var millis by remember { mutableLongStateOf(initial) }
    var layer by remember { mutableStateOf(MapType.DAY_NIGHT) }
    var globe by remember { mutableStateOf(false) }
    var grid by remember { mutableStateOf(false) }
    var direct by remember { mutableStateOf(false) }
    var marker by remember { mutableStateOf(true) }
    var layers by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var destination by remember { mutableStateOf<EarthPosition?>(null) }
    var editing by remember { mutableStateOf<EarthPosition?>(null) }
    var locating by remember { mutableStateOf(false) }
    var gpsFailed by remember { mutableStateOf(false) }
    val here = EarthPosition(state.location[0], state.location[1])
    var origin by remember { mutableStateOf(here.takeIf { state.savedLocation != null }) }
    val start = origin
    val local = millis + offset
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            millis += 60_000
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (!globe) Panel(Modifier.fillMaxSize().padding(top = (mapMenuHeight + 32).dp)) {}
        MapCanvas(layer, millis, local.date(), globe, grid, start, marker, destination) {
            if (direct) destination = it else editing = it
        }
        MapToolbar(
            globe, direct, grid, marker && start != null, layer != MapType.NONE,
            onGlobe = { globe = !globe },
            onDirect = {
                if (start == null) editing = here else {
                    direct = !direct
                    destination = null
                }
            },
            onGrid = { grid = !grid },
            onGps = {
                if (!locating) {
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
            },
            onMarker = { if (start == null) editing = here else marker = !marker },
            onLayers = { layers = true },
            content = {
                AppIconButton(arrowBackIcon, stringResource(Res.string.navigate_up)) {
                    if (globe) globe = false else state.closePage()
                }
            },
        )
        if (locating) CircularProgressIndicator(Modifier.align(Alignment.Center))
        Column(Modifier.align(Alignment.BottomCenter).padding(8.dp, 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (direct && !globe && destination == null) {
                Surface(shape = CircleShape) {
                    Text(stringResource(WebRes.string.destination), Modifier.padding(12.dp, 4.dp))
                }
            }
            if (layer != MapType.NONE && layer != MapType.TECTONIC_PLATES && layer != MapType.TIME_ZONES) {
                @Composable
                fun Arrow(previous: Boolean) {
                    val amount = if (previous) -1 else 1
                    val label = if (previous) Res.string.previous_x else Res.string.next_x
                    Icon(
                        if (previous) keyboardArrowLeftIcon else keyboardArrowRightIcon,
                        stringResource(label, if (layer.isCrescentVisibility) stringResource(Res.string.day)
                            else pluralStringResource(Res.plurals.hours, 1, 1.num())),
                        Modifier.combinedClickable(
                            onClick = { millis += amount * if (layer.isCrescentVisibility) dayMillis else 3600000L },
                            onLongClick = { millis += amount * 10 * dayMillis },
                            onLongClickLabel = stringResource(label, pluralStringResource(Res.plurals.days, 10, 10.num())),
                        ).padding(12.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = .75f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(Modifier.height(46.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Arrow(previous = true)
                        Text(if (layer.isCrescentVisibility) local.date().label(state.mainCalendar)
                            else local.labelWithTime(calendar = state.mainCalendar),
                            Modifier.weight(1f).combinedClickable(
                                onClick = { picking = true },
                                onClickLabel = stringResource(Res.string.select_date),
                                onLongClickLabel = stringResource(Res.string.today),
                                onLongClick = { millis = Clock.System.now().toEpochMilliseconds() },
                            ).padding(8.dp), textAlign = TextAlign.Center)
                        Arrow(previous = false)
                    }
                }
            }
        }
    }
    if (picking) DateDialog(state, local.date(), { picking = false }) {
        millis += (it - local.date()) * dayMillis
    }
    if (layers) AlertDialog(
        onDismissRequest = { layers = false },
        title = { Text(stringResource(WebRes.string.layers)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                MapType.entries.forEach { type ->
                    Row(Modifier.fillMaxWidth().clickable {
                        layer = type
                        layers = false
                    }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(type == layer, null, Modifier.padding(end = 12.dp))
                        Text(stringResource(type.title))
                    }
                }
            }
        },
        confirmButton = { TextButton({ layers = false }) { Text(stringResource(Res.string.close)) } },
    )
    editing?.let { point ->
        val close = { editing = null; gpsFailed = false }
        AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(Res.string.location)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (gpsFailed) Text(stringResource(WebRes.string.gps_failed))
                    val fields = remember(point) {
                        listOf(point.latitude, point.longitude, state.location[2]).map { it.toString() }.toMutableStateList()
                    }
                    LocationFields(state, fields) { lat, lon ->
                        origin = EarthPosition(lat, lon)
                        marker = true
                        close()
                    }
                }
            },
            confirmButton = { TextButton(close) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}
