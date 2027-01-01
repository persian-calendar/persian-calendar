package com.byagowi.persiancalendar.ui.settings.interfacecalendar

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.language
import com.byagowi.persiancalendar.ui.common.AppDialogWithLazyColumn
import com.byagowi.persiancalendar.ui.settings.SettingsChoiceRow
import org.jetbrains.compose.resources.stringResource

@Composable
fun <T> LanguagePicker(
    languages: Map<T, String>,
    current: T,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    select: (T) -> Unit,
) {
    AppDialogWithLazyColumn(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(Res.string.language)) },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
        modifier = modifier,
    ) {
        val ordered = listOf(current) + (languages.keys - current)
        items(ordered, key = { it.toString() }) { item ->
            SettingsChoiceRow(languages.getValue(item), item == current, multiple = false) {
                if (item != current) select(item)
                onDismissRequest()
            }
        }
    }
}
