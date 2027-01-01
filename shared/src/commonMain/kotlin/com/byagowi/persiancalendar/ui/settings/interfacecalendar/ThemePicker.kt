package com.byagowi.persiancalendar.ui.settings.interfacecalendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.shared.generated.resources.skin
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import com.byagowi.persiancalendar.ui.utils.SettingsItemHeight
import org.jetbrains.compose.resources.stringResource

@Composable
fun <T> ThemePicker(
    options: Map<T, String>,
    selected: T,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    hasMore: Boolean = false,
    summary: (T) -> String? = { null },
    advanced: @Composable (T) -> Unit = {},
    extras: @Composable ColumnScope.(Boolean) -> Unit = {},
    select: (T) -> Unit,
) {
    var showMore by rememberSaveable { mutableStateOf(false) }
    AppDialog(
        title = { Text(stringResource(Res.string.skin)) },
        onDismissRequest = onDismissRequest,
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.accept)) }
        },
        neutralButton = {
            AnimatedVisibility(visible = !showMore && hasMore) {
                TextButton(onClick = { showMore = true }) { Text(stringResource(Res.string.more)) }
            }
        },
        modifier = modifier,
    ) {
        options.forEach { (entry, title) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismissRequest()
                            select(entry)
                        }.padding(start = SettingsHorizontalPaddingItem.dp),
            ) {
                Spacer(Modifier.height(SettingsItemHeight.dp))
                RadioButton(selected = entry == selected, onClick = null)
                Spacer(Modifier.width(SettingsHorizontalPaddingItem.dp))
                Column(Modifier.padding(end = 16.dp)) {
                    Text(title)
                    if (!showMore)
                        summary(entry)?.let {
                            Text(
                                text = it,
                                color = LocalContentColor.current.copy(alpha = AppBlendAlpha),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                }
                AnimatedVisibility(visible = showMore) { advanced(entry) }
            }
        }
        extras(showMore)
    }
}
