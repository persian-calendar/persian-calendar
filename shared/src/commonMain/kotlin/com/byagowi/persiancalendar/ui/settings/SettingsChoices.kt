package com.byagowi.persiancalendar.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.utils.highlightItem
import org.jetbrains.compose.resources.stringResource

@Suppress("ComposableLambdaParameterNaming")
@Composable
fun SettingsClickable(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    defaultOpen: Boolean = false,
    dialog: @Composable (onDismissRequest: () -> Unit) -> Unit,
) {
    var showDialog by rememberSaveable { mutableStateOf(defaultOpen) }
    SettingsLayout(
        modifier =
            modifier
                .clickable { showDialog = true }
                .highlightItem(defaultOpen, showDialog),
        title = title,
        summary = summary,
    )
    if (showDialog) dialog { showDialog = false }
}

@Composable
fun <T> SettingsChoice(
    title: String,
    value: T,
    options: Map<T, String>,
    modifier: Modifier = Modifier,
    dialogTitle: String = title,
    summary: String? = options[value],
    change: (T) -> Unit,
) {
    SettingsClickable(title, modifier, summary) { close ->
        AppDialog(
            title = { Text(dialogTitle) },
            dismissButton = { TextButton(close) { Text(stringResource(Res.string.cancel)) } },
            onDismissRequest = close,
        ) {
            Column(Modifier.selectableGroup()) {
                options.forEach { (key, label) ->
                    SettingsChoiceRow(label, key == value, multiple = false) {
                        change(key)
                        close()
                    }
                }
            }
        }
    }
}

@Composable
fun <T> SettingsMultiChoice(
    title: String,
    summary: String,
    value: Set<T>,
    options: Map<T, String>,
    modifier: Modifier = Modifier,
    dialogTitle: String = title,
    change: (Set<T>) -> Unit,
) {
    SettingsClickable(title, modifier, summary) { close ->
        val pending = rememberSaveable { value.toMutableStateList() }
        AppDialog(
            title = { Text(dialogTitle) },
            onDismissRequest = close,
            dismissButton = { TextButton(close) { Text(stringResource(Res.string.cancel)) } },
            confirmButton = {
                TextButton(onClick = {
                    close()
                    change(pending.toSet())
                }) { Text(stringResource(Res.string.accept)) }
            },
        ) {
            options.forEach { (key, label) ->
                SettingsChoiceRow(label, key in pending, multiple = true) {
                    if (key in pending) pending.remove(key) else pending.add(key)
                }
            }
        }
    }
}
