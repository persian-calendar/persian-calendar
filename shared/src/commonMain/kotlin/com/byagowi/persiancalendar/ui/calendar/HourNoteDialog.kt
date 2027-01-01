package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.save
import com.byagowi.persiancalendar.ui.common.NumberPicker
import org.jetbrains.compose.resources.stringResource

@Composable
fun HourNoteDialog(
    initialHour: Int,
    title: String,
    label: String,
    numeral: Numeral,
    hint: String?,
    read: (Int) -> String,
    save: (Int, String) -> Unit,
    close: () -> Unit,
) {
    var hour by remember { mutableIntStateOf(initialHour) }
    val field = key(hour) { rememberTextFieldState(read(hour)) }
    val focus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(title) },
        text = {
            Column {
                NumberPicker(numeral, hour, 0..23, remember { mutableStateListOf() },
                    label = { numeral.format("$it:00") }, disableEdit = true) { hour = it }
                OutlinedTextField(
                    state = field,
                    modifier = Modifier.focusRequester(focus),
                    label = { Text(label) },
                    inputTransformation = InputTransformation.maxLengthTrim(160),
                )
                LaunchedEffect(Unit) { focus.requestFocus() }
                if (hint != null) Text(hint)
            }
        },
        confirmButton = {
            TextButton({
                save(hour, field.text.trim().toString())
                close()
            }) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(close) { Text(stringResource(Res.string.cancel)) } },
    )
}
