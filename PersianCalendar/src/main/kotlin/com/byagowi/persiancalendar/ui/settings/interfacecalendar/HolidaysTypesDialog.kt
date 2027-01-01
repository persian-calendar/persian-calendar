package com.byagowi.persiancalendar.ui.settings.interfacecalendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.edit
import com.byagowi.persiancalendar.AFGHANISTAN_TIMEZONE_ID
import com.byagowi.persiancalendar.PREF_HOLIDAY_TYPES
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.utils.preferences
import java.util.TimeZone

@Composable
fun HolidaysTypesDialog(
    modifier: Modifier = Modifier,
    destinationItem: String? = null,
    onDismissRequest: () -> Unit,
) {
    val language = LocalCalendarText.current.language
    val context = LocalContext.current
    EventTypesDialog(
        initial = EventsRepository.getEnabledTypes(context.preferences, language),
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        destinationItem = destinationItem,
        nepal = language.showNepaliCalendar,
        afghanistan = language.isAfghanistanExclusive,
        afghanistanFirst = language.isAfghanistanExclusive || TimeZone.getDefault()?.id == AFGHANISTAN_TIMEZONE_ID,
    ) { context.preferences.edit { putStringSet(PREF_HOLIDAY_TYPES, it) } }
}

@Preview
@Composable
internal fun HolidaysTypesDialogPreview() = HolidaysTypesDialog {}
