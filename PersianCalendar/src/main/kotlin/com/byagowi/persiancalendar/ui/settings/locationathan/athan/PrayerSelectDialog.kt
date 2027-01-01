package com.byagowi.persiancalendar.ui.settings.locationathan.athan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.byagowi.persiancalendar.PREF_ATHAN_ALARM
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.athan_alarm
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.preview
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import com.byagowi.persiancalendar.ui.utils.SettingsItemHeight
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.splitFilterNotEmpty
import com.byagowi.persiancalendar.utils.startAthan
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrayerSelectDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val alarms =
        rememberSaveable {
            context.preferences
                .getString(PREF_ATHAN_ALARM, null)
                .orEmpty()
                .splitFilterNotEmpty(",")
                .mapNotNull(PrayTime::fromName)
                .toMutableStateList()
        }
    AppDialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(Res.string.athan_alarm)) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismissRequest()
                    context.preferences.edit {
                        putString(
                            PREF_ATHAN_ALARM,
                            alarms.joinToString(","),
                        )
                    }
                },
            ) { Text(stringResource(Res.string.accept)) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
    ) {
        PrayTime.athans.forEach { alarm ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = alarm in alarms, role = Role.Checkbox) {
                        if (it) alarms += alarm else alarms -= alarm
                    }.padding(horizontal = SettingsHorizontalPaddingItem.dp)
                    .defaultMinSize(minHeight = SettingsItemHeight.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = alarm in alarms, onCheckedChange = null)
                Spacer(Modifier.width(SettingsHorizontalPaddingItem.dp))
                Text(stringResource(alarm.stringRes), Modifier.weight(1f, fill = true))
            }
        }
    }
}

@Composable
fun PrayerSelectPreviewDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    AppDialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(Res.string.preview)) },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
    ) {
        val context = LocalContext.current
        PrayTime.athans.forEach {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismissRequest()
                            startAthan(context, it, null)
                        }.defaultMinSize(minHeight = SettingsItemHeight.dp)
                        .padding(horizontal = SettingsHorizontalPaddingItem.dp),
            ) { Text(stringResource(it.stringRes)) }
        }
    }
}
