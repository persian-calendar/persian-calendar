package com.byagowi.persiancalendar.tv

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import com.byagowi.persiancalendar.generated.credits
import kotlinx.coroutines.launch
import com.byagowi.persiancalendar.shared.R as SharedR

@Composable
internal fun AboutScreen(state: TvState, focusRequester: FocusRequester) {
    val context = LocalContext.current
    val version =
        remember {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                .orEmpty()
        }
    val sections = remember { credits.replace("\r\n", "\n").split("\n----\n").map(String::trim) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TvHeader(stringResource(SharedR.string.about))
        Row(
            Modifier.fillMaxWidth().fillMaxHeight(.25f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                TvTitle(stringResource(R.string.tv_name))
                TvText(stringResource(SharedR.string.version, state.format(version)), muted = true)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Image(painterResource(R.mipmap.ic_launcher), contentDescription = null, modifier = Modifier.size(108.dp))
            }
        }
        TvPanel(Modifier.fillMaxSize()) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f).remoteScroll(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvText(stringResource(R.string.tv_help), muted = true)
                    TvTitle(stringResource(SharedR.string.device_information))
                    TvText("${Build.MANUFACTURER} · ${Build.MODEL}")
                    TvText(stringResource(R.string.tv_system, state.format(Build.VERSION.RELEASE), state.format(Build.VERSION.SDK_INT)))
                    val window = LocalWindowInfo.current.containerSize
                    TvText(stringResource(R.string.tv_resolution, state.format(window.width), state.format(window.height)))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvTitle(stringResource(SharedR.string.licenses))
                    TvText(stringResource(SharedR.string.about_license_sum), muted = true)
                    LazyColumn(
                        Modifier.focusRequester(focusRequester).padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(sections) { index, section ->
                            TvListItem(section.substringBefore('\n'), Modifier.fillMaxWidth()) { selected = index }
                        }
                    }
                }
            }
        }
    }
    sections.getOrNull(selected)?.let { section ->
        TvDialog(section.substringBefore('\n'), { selected = -1 }) {
            TvText(stringResource(R.string.tv_read_license), muted = true)
            Box(Modifier.fillMaxWidth().heightIn(max = 244.dp).remoteScroll()) {
                TvText(section.substringAfter('\n').trim())
            }
        }
    }
}

@Composable
private fun Modifier.remoteScroll(): Modifier {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var focused by remember { mutableStateOf(false) }
    return this
        .border(2.dp, if (focused) MaterialTheme.colorScheme.primary else Color.Transparent)
        .onFocusChanged { focused = it.hasFocus }
        .onPreviewKeyEvent { key ->
            if (key.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val direction =
                when {
                    key.key == Key.DirectionUp && scroll.canScrollBackward -> -1
                    key.key == Key.DirectionDown && scroll.canScrollForward -> 1
                    else -> return@onPreviewKeyEvent false
                }
            scope.launch { scroll.animateScrollBy(scroll.viewportSize * .7f * direction) }
            true
        }.focusable(enabled = scroll.maxValue > 0)
        .padding(10.dp)
        .verticalScroll(scroll)
}
