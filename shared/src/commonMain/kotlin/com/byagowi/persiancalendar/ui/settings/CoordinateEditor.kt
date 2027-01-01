package com.byagowi.persiancalendar.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.altitude
import com.byagowi.persiancalendar.shared.generated.resources.altitude_praytime
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.coordinates
import com.byagowi.persiancalendar.shared.generated.resources.latitude
import com.byagowi.persiancalendar.shared.generated.resources.longitude
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.save
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.common.SwitchWithLabel
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

@Composable
fun CoordinateEditor(
    initial: List<Double>,
    numeral: Numeral,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    navigateToMap: (() -> Unit)? = null,
    saveCoordinates: Boolean = true,
    toggleSaveCoordinates: ((Boolean) -> Unit)? = null,
    utcOffsetLabel: String? = null,
    hint: String? = null,
    submit: (List<Double>, String, String) -> Unit,
    resolve: @Composable (Double?, Double?) -> Pair<String?, String?>? = { _, _ -> null },
) {
    val fields =
        listOf(
            stringResource(Res.string.latitude), stringResource(Res.string.longitude),
            utcOffsetLabel ?: stringResource(Res.string.altitude),
        )
    val state = initial.map { rememberSaveable { mutableStateOf(it.toString()) } }

    fun parseDouble(value: String): Double? = numeral.parseDouble(value.replace("°", ""))

    fun isValidPart(value: Double, i: Int): Boolean {
        return when (i) {
            0 -> abs(value) <= (if (utcOffsetLabel == null) 90 else 89) // Valid latitudes
            1 -> abs(value) <= 180 // Valid longitudes
            else -> if (utcOffsetLabel != null) abs(value) <= 14 else value in -418.0..8_849.0 // Altitude, from Dead Sea to Mount Everest
        }
    }

    val parts =
        state.mapIndexed { index, field ->
            if (index == 2 && utcOffsetLabel == null && field.value.isEmpty())
                0.0
            else
                parseDouble(field.value)?.takeIf { isValidPart(it, index) }
        }
    val address = resolve(parts[0], parts[1])
    val cityName = address?.first
    val mapOnly = utcOffsetLabel != null && !saveCoordinates
    val values = if (mapOnly) parts.take(2) else parts
    AppDialog(
        title = { Text(stringResource(Res.string.coordinates)) },
        neutralButton = {
            navigateToMap?.also {
                TextButton(
                    onClick = {
                        onDismissRequest()
                        navigateToMap()
                    },
                ) { Text(stringResource(Res.string.map)) }
            }
            if (toggleSaveCoordinates != null)
                SwitchWithLabel(
                    stringResource(Res.string.save),
                    checked = saveCoordinates,
                ) { toggleSaveCoordinates(it) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
        confirmButton = {
            TextButton(
                enabled = null !in values,
                onClick = {
                    submit(values.filterNotNull(), cityName.orEmpty(), address?.second.orEmpty())
                    onDismissRequest()
                },
            ) { Text(stringResource(Res.string.accept)) }
        },
        onDismissRequest = onDismissRequest,
        modifier = modifier.imePadding(),
    ) {
        if (hint != null) Text(hint)
        fields.forEachIndexed { i, label ->
            val fieldState = state[i]
            val uiDirection = LocalLayoutDirection.current
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                TextField(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                    label = {
                        CompositionLocalProvider(LocalLayoutDirection provides uiDirection) {
                            Text(label, modifier = Modifier.fillMaxWidth())
                        }
                    },
                    enabled = i != 2 || !mapOnly,
                    isError = i in values.indices && parts[i] == null,
                    value =
                        numeral.format(fieldState.value, isInEdit = true).let {
                            if (i == 2) it else it.replace("°", "") + "°"
                        },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    onValueChange = { fieldState.value = it },
                )
            }
        }
        if (utcOffsetLabel == null)
            Text(
                stringResource(Res.string.altitude_praytime),
                style = MaterialTheme.typography.titleSmall,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
            )
        AnimatedVisibility(
            !cityName.isNullOrBlank(),
            modifier =
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp),
        ) {
            AnimatedContent(
                targetState = cityName.orEmpty(),
                transitionSpec = appCrossfadeSpec,
            ) { state ->
                SelectionContainer { Text(state, style = MaterialTheme.typography.titleSmall) }
            }
        }
    }
}
