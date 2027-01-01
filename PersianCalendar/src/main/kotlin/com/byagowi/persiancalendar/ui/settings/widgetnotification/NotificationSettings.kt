package com.byagowi.persiancalendar.ui.settings.widgetnotification

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.core.app.ActivityCompat
import androidx.core.content.edit
import com.byagowi.persiancalendar.DEFAULT_LARGE_ICON_ON_NOTIFICATION
import com.byagowi.persiancalendar.DEFAULT_NOTIFY_DATE
import com.byagowi.persiancalendar.DEFAULT_NOTIFY_DATE_LOCK_SCREEN
import com.byagowi.persiancalendar.PREF_LARGE_DAY_NUMBER_ON_NOTIFICATION
import com.byagowi.persiancalendar.PREF_NOTIFY_DATE
import com.byagowi.persiancalendar.PREF_NOTIFY_DATE_LOCK_SCREEN
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.enable_notify
import com.byagowi.persiancalendar.shared.generated.resources.large_day_number_on_notification
import com.byagowi.persiancalendar.shared.generated.resources.large_day_number_summary
import com.byagowi.persiancalendar.shared.generated.resources.notify_date
import com.byagowi.persiancalendar.shared.generated.resources.notify_date_lock_screen
import com.byagowi.persiancalendar.shared.generated.resources.notify_date_lock_screen_summary
import com.byagowi.persiancalendar.ui.booleanPreference
import com.byagowi.persiancalendar.ui.settings.SettingsSwitch
import com.byagowi.persiancalendar.utils.preferences
import org.jetbrains.compose.resources.stringResource

@Composable
fun NotificationSettings(modifier: Modifier = Modifier) {
    val isNotifyDate = booleanPreference(PREF_NOTIFY_DATE, DEFAULT_NOTIFY_DATE)
    Column(modifier = modifier) {
        val context = LocalContext.current
        run {
            val launcher =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { isGranted -> context.preferences.edit { putBoolean(PREF_NOTIFY_DATE, isGranted) } }
            SettingsSwitch(
                key = PREF_NOTIFY_DATE,
                value = isNotifyDate,
                title = stringResource(Res.string.notify_date),
                summary = stringResource(Res.string.enable_notify),
                onBeforeToggle = { value: Boolean ->
                    if (value && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ActivityCompat.checkSelfPermission(
                            context, Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        false
                    } else {
                        value
                    }
                },
            )
        }
        AnimatedVisibility(isNotifyDate) {
            SettingsSwitch(
                key = PREF_NOTIFY_DATE_LOCK_SCREEN,
                value = booleanPreference(PREF_NOTIFY_DATE_LOCK_SCREEN, DEFAULT_NOTIFY_DATE_LOCK_SCREEN),
                title = stringResource(Res.string.notify_date_lock_screen),
                summary = stringResource(Res.string.notify_date_lock_screen_summary),
            )
        }
        AnimatedVisibility(isNotifyDate) {
            Box(
                Modifier
                    .semantics(mergeDescendants = true) { this.hideFromAccessibility() }
                    .clearAndSetSemantics {},
            ) {
                SettingsSwitch(
                    key = PREF_LARGE_DAY_NUMBER_ON_NOTIFICATION,
                    value = booleanPreference(
                        PREF_LARGE_DAY_NUMBER_ON_NOTIFICATION, DEFAULT_LARGE_ICON_ON_NOTIFICATION,
                    ),
                    title = stringResource(Res.string.large_day_number_on_notification),
                    summary = stringResource(Res.string.large_day_number_summary),
                )
            }
        }
    }
}
