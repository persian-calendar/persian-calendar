package com.byagowi.persiancalendar.ui.settings.locationathan

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.app.ActivityCompat
import androidx.core.content.edit
import com.byagowi.persiancalendar.DEFAULT_ATHAN_VIBRATION
import com.byagowi.persiancalendar.PREF_ASR_HANAFI_JURISTIC
import com.byagowi.persiancalendar.PREF_ATHAN_ALARM
import com.byagowi.persiancalendar.PREF_ATHAN_NAME
import com.byagowi.persiancalendar.PREF_ATHAN_VIBRATION
import com.byagowi.persiancalendar.PREF_HIGH_LATITUDES_METHOD
import com.byagowi.persiancalendar.PREF_MIDNIGHT_METHOD
import com.byagowi.persiancalendar.PREF_PRAY_TIME_METHOD
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.global.asrMethod
import com.byagowi.persiancalendar.global.calculationMethod
import com.byagowi.persiancalendar.global.highLatitudesMethod
import com.byagowi.persiancalendar.global.updateStoredPreference
import com.byagowi.persiancalendar.service.invalidateAthanChannel
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.athan_alarm
import com.byagowi.persiancalendar.shared.generated.resources.athan_alarm_summary
import com.byagowi.persiancalendar.shared.generated.resources.athan_gap
import com.byagowi.persiancalendar.shared.generated.resources.athan_gap_summary
import com.byagowi.persiancalendar.shared.generated.resources.athan_notification_permission
import com.byagowi.persiancalendar.shared.generated.resources.athan_vibration_summary
import com.byagowi.persiancalendar.shared.generated.resources.custom_athan
import com.byagowi.persiancalendar.shared.generated.resources.default_athan
import com.byagowi.persiancalendar.shared.generated.resources.notification_athan_help
import com.byagowi.persiancalendar.shared.generated.resources.preview
import com.byagowi.persiancalendar.shared.generated.resources.reinstallation_may_is_needed
import com.byagowi.persiancalendar.shared.generated.resources.vibration
import com.byagowi.persiancalendar.ui.booleanPreference
import com.byagowi.persiancalendar.ui.preferencesUpdateToken
import com.byagowi.persiancalendar.ui.settings.PrayerPreferences
import com.byagowi.persiancalendar.ui.settings.SettingsClickable
import com.byagowi.persiancalendar.ui.settings.SettingsHelp
import com.byagowi.persiancalendar.ui.settings.SettingsSwitch
import com.byagowi.persiancalendar.ui.settings.locationathan.athan.AthanGapDialog
import com.byagowi.persiancalendar.ui.settings.locationathan.athan.AthanSelectDialog
import com.byagowi.persiancalendar.ui.settings.locationathan.athan.PrayerSelectDialog
import com.byagowi.persiancalendar.ui.settings.locationathan.athan.PrayerSelectPreviewDialog
import com.byagowi.persiancalendar.ui.theme.appSwitchColors
import com.byagowi.persiancalendar.ui.utils.performLongPress
import com.byagowi.persiancalendar.utils.getEnabledAlarms
import com.byagowi.persiancalendar.utils.isHighLatitude
import com.byagowi.persiancalendar.utils.preferences
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.MidnightMethod
import org.jetbrains.compose.resources.stringResource

@Composable
fun AthanSettings(
    destination: String?,
    modifier: Modifier = Modifier,
) {
    val coordinates = LocalContext.current.appSettings.location.coordinates
    Column(modifier = modifier) {
        val context = LocalContext.current
        val isLocationSet = coordinates != null
        val feedback = LocalHapticFeedback.current
        val saved = context.preferences.getString(PREF_MIDNIGHT_METHOD, null)
        var midnight by remember(saved) { mutableStateOf(MidnightMethod.entries.find { it.name == saved }) }
        PrayerPreferences(
            isLocationSet, coordinates?.isHighLatitude == true, calculationMethod, highLatitudesMethod,
            asrMethod == AsrMethod.Hanafi, midnight,
            onMethod = { context.preferences.edit { putString(PREF_PRAY_TIME_METHOD, it.name) } },
            onHighLatitudes = { context.preferences.edit { putString(PREF_HIGH_LATITUDES_METHOD, it.name) } },
            onHanafi = {
                feedback.performLongPress()
                context.preferences.edit { putBoolean(PREF_ASR_HANAFI_JURISTIC, it) }
            },
            onMidnight = { option ->
                context.preferences.edit {
                    if (option == null)
                        remove(PREF_MIDNIGHT_METHOD)
                    else
                        putString(PREF_MIDNIGHT_METHOD, option.name)
                }
                midnight = option
            },
            colors = appSwitchColors(),
        ) {
            AnimatedVisibility(isLocationSet) {
                SettingsClickable(
                    title = stringResource(Res.string.athan_gap),
                    summary = stringResource(Res.string.athan_gap_summary),
                ) { onDismissRequest -> AthanGapDialog(onDismissRequest = onDismissRequest) }
            }

            @Composable
            fun ensureNotificationPermissionIsGrantedBeforeDialog(onDismissRequest: () -> Unit): Boolean {
                var result by remember {
                    mutableStateOf(
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ActivityCompat.checkSelfPermission(
                                context, Manifest.permission.POST_NOTIFICATIONS,
                            ) == PackageManager.PERMISSION_GRANTED,
                    )
                }
                if (result) return true
                val reinstallationMayIsNeededText =
                    stringResource(Res.string.reinstallation_may_is_needed)
                val launcher =
                    rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission(),
                    ) { isGranted ->
                        if (!isGranted) {
                            Toast
                                .makeText(context, reinstallationMayIsNeededText, Toast.LENGTH_LONG)
                                ?.show()
                            onDismissRequest()
                        }
                        result = true
                        updateStoredPreference(context)
                    }
                val athanNotificationPermissionText =
                    stringResource(Res.string.athan_notification_permission)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    LaunchedEffect(Unit) {
                        Toast.makeText(context, athanNotificationPermissionText, Toast.LENGTH_LONG)?.show()
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                return false
            }

            AnimatedVisibility(isLocationSet) {
                SettingsClickable(
                    title = stringResource(Res.string.athan_alarm),
                    summary = stringResource(Res.string.athan_alarm_summary),
                    defaultOpen = destination == PREF_ATHAN_ALARM,
                ) { onDismissRequest ->
                    if (ensureNotificationPermissionIsGrantedBeforeDialog(onDismissRequest)) {
                        PrayerSelectDialog(onDismissRequest = onDismissRequest)
                    }
                }
            }
            AnimatedVisibility(isLocationSet) {
                val athanSoundName =
                    remember(context, preferencesUpdateToken) {
                        context.preferences.getString(PREF_ATHAN_NAME, null)
                    }
                SettingsClickable(
                    title = stringResource(Res.string.custom_athan),
                    summary =
                        athanSoundName?.takeIf { it.isNotBlank() }
                            ?: stringResource(Res.string.default_athan),
                ) { onDismissRequest -> AthanSelectDialog(onDismissRequest = onDismissRequest) }
            }
            AnimatedVisibility(isLocationSet) {
                SettingsClickable(stringResource(Res.string.preview)) { onDismissRequest ->
                    if (ensureNotificationPermissionIsGrantedBeforeDialog(onDismissRequest)) {
                        PrayerSelectPreviewDialog(onDismissRequest = onDismissRequest)
                    }
                }
            }
            AnimatedVisibility(
                preferencesUpdateToken.let { getEnabledAlarms(context).isNotEmpty() } && isLocationSet,
            ) { SettingsHelp(stringResource(Res.string.notification_athan_help)) }
            AnimatedVisibility(isLocationSet) {
                SettingsSwitch(
                    key = PREF_ATHAN_VIBRATION,
                    value = booleanPreference(PREF_ATHAN_VIBRATION, DEFAULT_ATHAN_VIBRATION),
                    title = stringResource(Res.string.vibration),
                    summary = stringResource(Res.string.athan_vibration_summary),
                    onBeforeToggle = {
                        invalidateAthanChannel(context)
                        it
                    },
                )
            }
        }
    }
}
