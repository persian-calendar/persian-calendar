package com.byagowi.persiancalendar.ui.calendar.shiftwork

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_RECURS
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_SETTING
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_STARTING_JDN
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.shared.generated.resources.recurs
import com.byagowi.persiancalendar.shared.generated.resources.remove
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.common.DialogSurface
import com.byagowi.persiancalendar.ui.theme.appDialogProperties
import com.byagowi.persiancalendar.utils.formatDate
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.putJdn

@Composable
fun ShiftWorkDialog(
    selectedJdn: Jdn,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    BasicAlertDialog(
        properties = appDialogProperties(),
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        DialogSurface {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.bodyMedium,
            ) {
                ShiftWorkDialogContent(
                    selectedJdn = selectedJdn,
                    onDismissRequest = onDismissRequest,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
@VisibleForTesting
fun ShiftWorkDialogContent(
    selectedJdn: Jdn,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val calendarText = LocalCalendarText.current
    val shiftWorkSettings = LocalContext.current.appSettings.shiftWork
    val mainCalendar = LocalCalendars.current.mainCalendar
    val context = LocalContext.current
    ShiftEditor(
        selectedJdn, shiftWorkSettings.startingJdn, shiftWorkSettings.records, shiftWorkSettings.recurs,
        shiftWorkSettings.titles.keys.toList() + language.additionalShiftWorkTitles, "d", "r", numeral,
        spacedColon, spacedComma,
        formatDate = { calendarText.formatDate(it on mainCalendar) },
        shiftWorkKeyToString = { shiftWorkSettings.titles[it] ?: it },
        sanitize = { it.replace("=", "").replace(",", "") },
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) { startingDate, recurs, records ->
        context.preferences.edit {
            val result =
                records.joinToString(",") {
                    "${it.type.replace("=", "").replace(",", "")}=${it.length}"
                }
            if (result.isEmpty())
                remove(PREF_SHIFT_WORK_STARTING_JDN)
            else
                putJdn(PREF_SHIFT_WORK_STARTING_JDN, startingDate)
            putString(PREF_SHIFT_WORK_SETTING, result)
            putBoolean(PREF_SHIFT_WORK_RECURS, recurs)
        }
    }
}

// Returns whether any change has occurred which is used only in testing, the logic isn't used but
// was once supposed to by removal the remove button
@VisibleForTesting
fun trimEmptyRows(state: MutableList<ShiftWorkRecord>): Boolean {
    if (state.isNotEmpty() &&
        state
            .filterIndexed { index, it ->
                (it.length == 0 && it.type.isBlank()) xor (index + 1 == state.size)
            }.isEmpty()
    )
        return false
    val newState = state.filterNot { it.length == 0 && it.type.isBlank() } + ShiftWorkRecord("", 0)
    state.clear()
    state.addAll(newState)
    return true
}
