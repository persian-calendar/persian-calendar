package com.byagowi.persiancalendar.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.coordinates
import com.byagowi.persiancalendar.shared.generated.resources.gps_location
import com.byagowi.persiancalendar.shared.generated.resources.gps_location_help
import com.byagowi.persiancalendar.shared.generated.resources.hide_prayer_times
import com.byagowi.persiancalendar.shared.generated.resources.location
import com.byagowi.persiancalendar.shared.generated.resources.location_help
import com.byagowi.persiancalendar.ui.settings.SettingsClickable
import org.jetbrains.compose.resources.stringResource

@Composable
fun LocationPreferences(
    summary: String?,
    hasLocation: Boolean,
    gps: (@Composable (() -> Unit) -> Unit)?,
    city: @Composable (() -> Unit) -> Unit,
    edit: @Composable (() -> Unit) -> Unit,
    hide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        if (gps != null)
            SettingsClickable(
                title = stringResource(Res.string.gps_location),
                summary = stringResource(Res.string.gps_location_help),
                dialog = gps,
            )
        SettingsClickable(
            title = stringResource(Res.string.location),
            summary = stringResource(Res.string.location_help),
            dialog = city,
        )
        SettingsClickable(
            title = stringResource(Res.string.coordinates),
            summary = summary,
            dialog = edit,
        )
        AnimatedVisibility(hasLocation) {
            SettingsLayout(stringResource(Res.string.hide_prayer_times), null, Modifier.clickable(onClick = hide))
        }
    }
}
