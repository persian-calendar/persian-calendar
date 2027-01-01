@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.byagowi.persiancalendar.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.update_checking
import com.byagowi.persiancalendar.shared.generated.resources.update_current
import com.byagowi.persiancalendar.shared.generated.resources.update_downloading
import com.byagowi.persiancalendar.shared.generated.resources.update_failed
import com.byagowi.persiancalendar.shared.generated.resources.update_ready
import com.byagowi.persiancalendar.shared.generated.resources.update_restart
import com.byagowi.persiancalendar.ui.icons.material.filled.checkIcon
import org.jetbrains.compose.resources.stringResource

private fun checkUpdate(callback: ((JsString) -> Unit)?): Unit = js("window.checkCalendarUpdate?.(callback)")

private fun restart(): Unit = js("window.restartCalendar()")

@Composable
internal actual fun AppUpdateStatus(version: @Composable () -> Unit) {
    var status by remember { mutableStateOf("") }
    DisposableEffect(Unit) {
        checkUpdate { status = it.toString() }
        onDispose { checkUpdate(null) }
    }
    val label = when (status) {
        "checking" -> Res.string.update_checking
        "current" -> Res.string.update_current
        "downloading" -> Res.string.update_downloading
        "ready" -> Res.string.update_ready
        "failed" -> Res.string.update_failed
        else -> return version()
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val icon = Modifier.padding(top = 4.dp).size(16.dp)
        when (status) {
            "checking", "downloading" -> CircularProgressIndicator(icon, color = LocalContentColor.current, strokeWidth = 2.dp)
            "current", "ready" -> Icon(
                checkIcon, null, icon.background(LocalContentColor.current, CircleShape).padding(2.dp),
                tint = MaterialTheme.colorScheme.background,
            )
        }
        Column {
            Text(
                stringResource(label),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
            version()
            if (status == "ready") {
                FilledTonalButton(onClick = ::restart, contentPadding = PaddingValues(horizontal = 12.dp)) {
                    Text(stringResource(Res.string.update_restart))
                }
            }
        }
    }
}
