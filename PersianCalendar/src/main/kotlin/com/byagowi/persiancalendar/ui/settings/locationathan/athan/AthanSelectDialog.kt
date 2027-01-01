package com.byagowi.persiancalendar.ui.settings.locationathan.athan

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.system.Os
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.core.content.edit
import com.byagowi.persiancalendar.PREF_ATHAN_NAME
import com.byagowi.persiancalendar.PREF_ATHAN_URI
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.service.invalidateAthanChannel
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.abdulbasit
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.custom_athan
import com.byagowi.persiancalendar.shared.generated.resources.custom_notification_is_set
import com.byagowi.persiancalendar.shared.generated.resources.default_athan
import com.byagowi.persiancalendar.shared.generated.resources.entezar
import com.byagowi.persiancalendar.shared.generated.resources.moazzenzadeh
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.shared.generated.resources.select_audio_file
import com.byagowi.persiancalendar.shared.generated.resources.theme_default
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import com.byagowi.persiancalendar.ui.utils.SettingsItemHeight
import com.byagowi.persiancalendar.ui.utils.getFileName
import com.byagowi.persiancalendar.utils.getRawUri
import com.byagowi.persiancalendar.utils.importFileAtomically
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.showUnsupportedActionToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import java.io.File

@Composable
fun AthanSelectDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    val customNotificationIsSetTitle by rememberUpdatedState(
        stringResource(Res.string.custom_notification_is_set),
    )

    fun saveSound(title: String, uri: Uri) {
        onDismissRequest()
        invalidateAthanChannel(context)
        context.preferences.edit {
            putString(PREF_ATHAN_NAME, title)
            putString(PREF_ATHAN_URI, uri.toString())
        }
        Toast.makeText(context, customNotificationIsSetTitle, Toast.LENGTH_SHORT)?.show()
    }

    val deviceRingtone =
        rememberLauncherForActivityResult(PickRingtoneContract()) { uri ->
            if (uri == null)
                onDismissRequest()
            else
                scope.launch {
                    val title =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val ringtone = RingtoneManager.getRingtone(context, uri) ?: return@runCatching null
                                ringtone.getTitle(context).orEmpty()
                            }.onFailure(logException).getOrNull()
                        }
                    if (title == null)
                        showUnsupportedActionToast(context)
                    else
                        saveSound(title, uri)
                }
        }
    val soundFilePicker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null)
                scope.launch {
                    val result =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val directory =
                                    context.getExternalFilesDir(Environment.DIRECTORY_ALARMS)
                                        ?: return@runCatching null
                                val target = File(directory, "custom-athan.audio")
                                val title = getFileName(context, uri).orEmpty()
                                val storedUri =
                                    FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.provider",
                                        target,
                                    )
                                val input =
                                    context.contentResolver.openInputStream(uri) ?: return@runCatching null
                                input.use {
                                    importFileAtomically(
                                        it, target, 32L * 1024 * 1024,
                                        replace = { staged, destination ->
                                            Os.rename(
                                                staged.path,
                                                destination.path,
                                            )
                                        },
                                        validate = { staged -> staged.length() > 0 },
                                    ).getOrThrow()
                                }
                                title to storedUri
                            }.onFailure(logException).getOrNull()
                        }
                    if (result == null)
                        showUnsupportedActionToast(context)
                    else
                        saveSound(result.first, result.second)
                }
        }

    AppDialog(
        onDismissRequest = onDismissRequest,
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
        title = { Text(stringResource(Res.string.custom_athan)) },
        modifier = modifier,
    ) {
        val resources = LocalResources.current
        val selectAudioString = stringResource(Res.string.select_audio_file)
        (listOf(
            Res.string.default_athan to R.raw.special,
            Res.string.abdulbasit to R.raw.abdulbasit,
            Res.string.moazzenzadeh to R.raw.moazzenzadeh,
            Res.string.entezar to R.raw.entezar,
        ).map { [stringRes, rawId] ->
            val title = stringResource(stringRes)
            stringRes to {
                invalidateAthanChannel(context)
                context.preferences.edit {
                    putString(PREF_ATHAN_URI, resources.getRawUri(rawId))
                    putString(PREF_ATHAN_NAME, title)
                }
                onDismissRequest()
            }
        } +
            listOf(
                Res.string.theme_default to {
                    runCatching {
                        deviceRingtone.launch(Unit)
                    }.onFailure(logException)
                        .onFailure {
                            showUnsupportedActionToast(context)
                        }.onFailure { onDismissRequest() }
                        .let {}
                },
                Res.string.more to {
                    runCatching {
                        soundFilePicker.launch(
                            arrayOf(
                                "audio/mpeg", // mpga mpega mp1 mp2 mp3
                                "audio/aac", // adts aac ass
                                "audio/midi", // midi
                                "audio/ac3", // ac3
                                "audio/flac", // flac
                                "audio/ogg", // oga ogg opus spx
                                "audio/mp4", // m4a
                                "audio/x-wav", // wav
                            ),
                        )
                        Toast.makeText(context, selectAudioString, Toast.LENGTH_LONG)?.show()
                    }.onFailure(logException)
                        .onFailure {
                            showUnsupportedActionToast(context)
                        }.onFailure { onDismissRequest() }
                        .let {}
                },
            )
        ).forEach { [stringId, callback] ->
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier =
                    Modifier
                        .clickable(onClick = callback)
                        .padding(horizontal = SettingsHorizontalPaddingItem.dp)
                        .defaultMinSize(minHeight = SettingsItemHeight.dp)
                        .fillMaxWidth(),
            ) { Text(stringResource(stringId)) }
        }
    }
}

private class PickRingtoneContract : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit): Intent {
        return Intent(RingtoneManager.ACTION_RINGTONE_PICKER).also {
            it.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
            it.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            it.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            it.putExtra(
                RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI,
                Settings.System.DEFAULT_NOTIFICATION_URI,
            )
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (resultCode == Activity.RESULT_OK)
            IntentCompat.getParcelableExtra(
                intent ?: return null,
                RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                Uri::class.java,
            )
        else
            null
    }
}
