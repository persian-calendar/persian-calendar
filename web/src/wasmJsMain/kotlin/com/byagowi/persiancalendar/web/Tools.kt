package com.byagowi.persiancalendar.web

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about_email_sum
import com.byagowi.persiancalendar.shared.generated.resources.app_name
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.continue_button
import com.byagowi.persiancalendar.shared.generated.resources.version
import com.byagowi.persiancalendar.shared.generated.resources.view_source
import com.byagowi.persiancalendar.shared.generated.resources.year_version
import com.byagowi.persiancalendar.ui.about.AboutActions
import com.byagowi.persiancalendar.ui.about.AboutHeader
import com.byagowi.persiancalendar.ui.about.AboutHelp
import com.byagowi.persiancalendar.ui.about.LicenseList
import com.byagowi.persiancalendar.ui.about.LicenseSidebar
import com.byagowi.persiancalendar.ui.about.drawPeriodicTable
import com.byagowi.persiancalendar.ui.about.electronConfiguration
import com.byagowi.persiancalendar.ui.about.elementInfo
import com.byagowi.persiancalendar.ui.about.hasFeedbackMessage
import com.byagowi.persiancalendar.ui.about.headerSize
import com.byagowi.persiancalendar.ui.about.periodicCell
import com.byagowi.persiancalendar.ui.about.periodicTableData
import com.byagowi.persiancalendar.utils.supportedYearOfIranCalendar
import com.byagowi.persiancalendar.web.resources.app_version
import com.byagowi.persiancalendar.web.resources.splash_icon
import com.byagowi.persiancalendar.web.resources.web_platform
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.byagowi.persiancalendar.web.resources.Res as WebRes

@Composable
fun About(licenses: Boolean, showLicenses: () -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    var periodicTable by remember { mutableStateOf(false) }
    if (periodicTable) PeriodicTable { periodicTable = false }
    val uri = LocalUriHandler.current
    val scroll = rememberScrollState()
    if (licenses) {
        Panel(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(Modifier.fillMaxSize()) {
                    LicenseList()
                    LicenseSidebar("Wasm", Modifier.align(Alignment.TopEnd).padding(end = 8.dp, top = 12.dp)) {
                        var count by remember { mutableIntStateOf(0) }
                        val click: () -> Unit = { if (++count % 10 == 0) periodicTable = true }
                        click
                    }
                }
            }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val contentHeight = (maxHeight - headerSize).coerceAtLeast(0.dp)
        Column(Modifier.verticalScroll(scroll)) {
            AboutHeader(
                stringResource(Res.string.version, numeral.format(stringResource(WebRes.string.app_version), skipSeparators = true)) +
                    " • " + stringResource(WebRes.string.web_platform) + "\n" + stringResource(
                        Res.string.year_version, (supportedYearOfIranCalendar - 1).num(), supportedYearOfIranCalendar.num(),
                    ),
                Modifier.offset { IntOffset(0, scroll.value * 3 / 4) },
            ) {
                val rotation by animateFloatAsState(taps * 360f)
                Image(painterResource(WebRes.drawable.splash_icon), stringResource(Res.string.app_name),
                    Modifier.fillMaxSize().clickable {
                        if (++taps % 10 == 0) periodicTable = true
                    }.padding(50.dp).rotate(rotation))
            }
            Panel(Modifier.fillMaxWidth().heightIn(min = contentHeight)) {
                Column(Modifier.fillMaxWidth()) {
                    AboutHelp()
                    AboutActions(navigateToLicenses = showLicenses) { dismiss -> EmailDialog(dismiss) }
                    TextButton(
                        onClick = { uri.openUri("https://github.com/persian-calendar/persian-calendar") },
                        modifier = Modifier.padding(horizontal = 24.dp),
                    ) { Text(stringResource(Res.string.view_source)) }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun encode(value: String): String = js("encodeURIComponent(value)")

@Composable
private fun EmailDialog(dismiss: () -> Unit) {
    var message by remember { mutableStateOf("") }
    val uri = LocalUriHandler.current
    val subject = stringResource(Res.string.app_name)
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(Res.string.about_email_sum)) },
        text = {
            Column {
                TextField(message, { message = it }, Modifier.fillMaxWidth().heightIn(min = 160.dp))
                Text(message.length.num())
            }
        },
        confirmButton = {
            TextButton({
                uri.openUri("mailto:persian-calendar-admin@googlegroups.com?subject=" + encode(subject) + "&body=" + encode(message))
                dismiss()
            }, enabled = hasFeedbackMessage(message)) { Text(stringResource(Res.string.continue_button)) }
        },
        dismissButton = { TextButton(dismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun PeriodicTable(dismiss: () -> Unit) {
    var title by remember { mutableStateOf(electronConfiguration) }
    var raw by remember { mutableStateOf(false) }
    Dialog(dismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.padding(16.dp).widthIn(max = 960.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                TextButton(dismiss) { Text(stringResource(Res.string.close)) }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (raw) SelectionContainer { Text(periodicTableData()) }
                    else {
                        Text(title, style = MaterialTheme.typography.bodyMedium)
                        val measure = rememberTextMeasurer(cacheSize = 360)
                        val style = LocalTextStyle.current
                        Canvas(Modifier.fillMaxWidth().aspectRatio(2f).pointerInput(Unit) {
                            detectTapGestures { point ->
                                val index = periodicCell(point.x, point.y, size.toSize())
                                if (index == 161) raw = true
                                else elementInfo(index)?.let { title = it }
                            }
                        }) { drawPeriodicTable(measure, style) }
                    }
                }
            }
        }
    }
}
