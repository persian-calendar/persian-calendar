package com.byagowi.persiancalendar.ui.converter

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.qr_input_too_long
import com.byagowi.persiancalendar.shared.generated.resources.sample_inputs
import com.byagowi.persiancalendar.ui.theme.animateColor
import io.github.persiancalendar.calculator.eval
import org.jetbrains.compose.resources.stringResource

@Composable
fun Calculator(
    landscape: Boolean,
    initialInput: String,
    saveInput: (String) -> Unit,
    onShareActionChange: ((ShareFacilitator) -> Unit) -> Unit,
    onResetActionChange: (() -> Unit) -> Unit,
    onResetButtonVisibilityChange: (Boolean) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf(initialInput.ifEmpty { "1d 2h 3m 4s + 4h 5s - 2030s + 28h" }) }
    onResetButtonVisibilityChange(input.isNotEmpty())
    DisposableEffect(Unit) { onDispose { saveInput(input) } }
    val result =
        runCatching {
            // running this inside a runCatching block is absolutely important
            eval(input)
        }.getOrElse { it.message }.orEmpty()
    LaunchedEffect(result) {
        onShareActionChange { shareFacilitator -> shareFacilitator.shareText(result) }
        onResetActionChange { input = "" }
    }
    val defaultTextFieldColors = TextFieldDefaults.colors()
    val textFieldColors =
        defaultTextFieldColors.copy(
            focusedContainerColor = animateColor(defaultTextFieldColors.focusedContainerColor).value,
            unfocusedContainerColor = animateColor(defaultTextFieldColors.unfocusedContainerColor).value,
        )
    if (landscape)
        Row(Modifier.padding(horizontal = 24.dp)) {
            TextField(
                value = input,
                onValueChange = { input = it },
                minLines = 6,
                modifier = Modifier.weight(1f),
                colors = textFieldColors,
            )
            Crossfade(targetState = result, modifier = Modifier.weight(1f)) {
                SelectionContainer {
                    Text(
                        it,
                        textAlign = TextAlign.Center,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                    )
                }
            }
        }
    else
        Column(Modifier.padding(horizontal = 24.dp)) {
            TextField(
                value = input,
                onValueChange = { input = it },
                minLines = 10,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors,
            )
            Spacer(Modifier.height(16.dp))
            Crossfade(targetState = result) {
                SelectionContainer {
                    Text(
                        it,
                        textAlign = TextAlign.Center,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                    )
                }
            }
        }
}

@Composable
fun QrCode(
    landscape: Boolean,
    onCapacityChange: (Boolean) -> Unit,
    onShareActionChange: ((ShareFacilitator) -> Unit) -> Unit,
    onResetActionChange: (() -> Unit) -> Unit,
    onResetButtonVisibilityChange: (Boolean) -> Unit,
    maxHorizontalHeight: Dp,
    originalLayoutDirection: LayoutDirection,
) {
    var input by rememberSaveable { mutableStateOf("https://example.com") }
    LaunchedEffect(key1 = Unit) { onResetActionChange { input = "" } }
    onResetButtonVisibilityChange(input.isNotEmpty())

    @Composable
    fun SampleInputButton(modifier: Modifier = Modifier) {
        var clickCount by remember { mutableIntStateOf(1) }
        OutlinedButton(
            onClick = {
                input =
                    when (clickCount++ % 4) {
                        0 -> {
                            "https://example.com"
                        }
                        1 -> {
                            "WIFI:S:MySSID;T:WPA;P:MyPassWord;;"
                        }
                        2 -> {
                            "MECARD:N:Smith,John;TEL:123123123;EMAIL:user@example.com;;"
                        }
                        else -> {
                            """BEGIN:VEVENT
SUMMARY:Event title
DTSTART:20201011T173000Z
DTEND:20201011T173000Z
LOCATION:Location name
DESCRIPTION:Event description
END:VEVENT""".trimMargin()
                        }
                    }
            },
            modifier = modifier.padding(top = 16.dp),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides originalLayoutDirection) {
                Text(stringResource(Res.string.sample_inputs))
            }
        }
    }

    @Composable
    fun Qr() {
        val fits =
            remember(input) { input.length <= 2953 && input.encodeToByteArray().size <= 2953 }
        LaunchedEffect(fits) { onCapacityChange(fits) }
        if (fits)
            Crossfade(targetState = input) { text ->
                QrView(text, onShareActionChange = onShareActionChange)
            }
        else
            CompositionLocalProvider(LocalLayoutDirection provides originalLayoutDirection) {
                Text(stringResource(Res.string.qr_input_too_long))
            }
    }

    if (landscape)
        Row(Modifier.padding(horizontal = 24.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    minLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                SampleInputButton(Modifier.align(Alignment.CenterHorizontally))
            }
            Spacer(Modifier.width(24.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(maxHorizontalHeight),
                contentAlignment = Alignment.TopCenter,
            ) { Qr() }
        }
    else
        Column(Modifier.padding(horizontal = 24.dp)) {
            TextField(
                value = input,
                onValueChange = { input = it },
                minLines = 10,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
            Qr()
            Spacer(Modifier.height(8.dp))
            SampleInputButton(Modifier.align(Alignment.CenterHorizontally))
        }
}
