package com.byagowi.persiancalendar.ui.settings.interfacecalendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.byagowi.persiancalendar.AFGHANISTAN_TIMEZONE_ID
import com.byagowi.persiancalendar.IRAN_TIMEZONE_ID
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.saveLanguage
import java.util.TimeZone

@Composable
fun LanguageDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val currentLanguage = LocalCalendarText.current.language
    val context = LocalContext.current
    val languages =
        Language.entries.let {
            if (TimeZone.getDefault()?.id in listOf(IRAN_TIMEZONE_ID, AFGHANISTAN_TIMEZONE_ID))
                it
            else
                it.sortedBy { item -> item.code }
        }
    LanguagePicker(languages.associateWith { it.nativeName }, currentLanguage, onDismissRequest, modifier) {
        context.preferences.saveLanguage(it)
    }
}

@Preview
@Composable
internal fun LanguagePreferenceDialogPreview() = LanguageDialog {}
