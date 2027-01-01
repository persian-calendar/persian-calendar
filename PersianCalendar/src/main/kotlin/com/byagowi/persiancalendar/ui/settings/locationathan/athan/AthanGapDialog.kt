package com.byagowi.persiancalendar.ui.settings.locationathan.athan

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.edit
import com.byagowi.persiancalendar.PREF_ATHAN_GAP
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.athan_gap_summary
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.validAthanGap
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
fun AthanGapDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val numeral = LocalCalendarText.current.numeral
    val context = LocalContext.current
    var minutes by rememberSaveable {
        mutableStateOf(
            context.preferences.getString(PREF_ATHAN_GAP, null)?.let {
                val numeral = numeral.parseDouble(it).validAthanGap() ?: return@let "0"
                if (numeral % 1.0 == 0.0) "${numeral.roundToInt()}" else it
            } ?: "0",
        )
    }
    val gap = numeral.parseDouble(minutes).validAthanGap()
    AppDialog(
        modifier = modifier,
        title = { Text(stringResource(Res.string.athan_gap_summary)) },
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = gap != null,
                onClick = {
                    onDismissRequest()
                    if (gap != null)
                        context.preferences.edit {
                            putString(PREF_ATHAN_GAP, "$gap")
                        }
                },
            ) { Text(stringResource(Res.string.accept)) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            TextField(
                modifier = Modifier.fillMaxWidth(),
                isError = gap == null,
                value = numeral.format(minutes, isInEdit = true),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                onValueChange = { minutes = it },
            )
        }
    }
}
