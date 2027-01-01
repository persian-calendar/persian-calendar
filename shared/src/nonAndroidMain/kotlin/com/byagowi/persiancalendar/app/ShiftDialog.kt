package com.byagowi.persiancalendar.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.ShiftPlan
import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import com.byagowi.persiancalendar.entities.abbreviatedShiftTitle
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.leave
import com.byagowi.persiancalendar.shared.generated.resources.recurs
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_evening
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_morning
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_night
import com.byagowi.persiancalendar.shared.generated.resources.spaced_colon
import com.byagowi.persiancalendar.ui.calendar.shiftwork.ShiftEditor
import com.byagowi.persiancalendar.ui.common.DialogSurface
import org.jetbrains.compose.resources.stringResource

internal fun ShiftPlan.title(day: Jdn, abbreviated: Boolean = false): String? {
    val type = shift(day) ?: return null
    if (abbreviated && recurs && type == shiftOff) return null
    return if (abbreviated) type.abbreviatedShiftTitle() else type
}

private fun ShiftPlan.save() {
    setItem("shifts",
        buildString {
            appendLine(start.value)
            appendLine(recurs)
            for (record in records) appendLine(record.length.toString() + ":" + record.type)
        }
    )
}

internal fun readShifts(): ShiftPlan? {
    val lines = getItem("shifts")?.lines() ?: return null
    val start = lines.first().toLongOrNull() ?: return null
    val recurs = lines.getOrNull(1)?.toBooleanStrictOrNull() ?: return null
    val records =
        lines.drop(2).mapNotNull { line ->
            val length = line.substringBefore(':').toIntOrNull() ?: return@mapNotNull null
            val type = line.substringAfter(':', "")
            if (length in 1..99 && type.isNotBlank()) ShiftWorkRecord(type, length) else null
        }
    return if (records.isEmpty()) null else ShiftPlan(Jdn(start), recurs, records)
}

@Composable
internal fun ShiftDialog(state: CalendarState, close: () -> Unit) {
    val original = state.calendarOptions.shifts
    val morning = stringResource(Res.string.shift_work_morning)
    val evening = stringResource(Res.string.shift_work_evening)
    val night = stringResource(Res.string.shift_work_night)
    val types =
        listOf(
            morning, shiftOff, evening, night, stringResource(Res.string.leave),
            "$morning/$night", "$morning/$evening", "$evening/$night",
        )
    // Wasm string resources may be empty until their first asynchronous load finishes.
    if (types.any { it.isBlank() }) return
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) {
        DialogSurface(Modifier.padding(8.dp).widthIn(max = 560.dp).fillMaxWidth()) {
            CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyMedium) {
                ShiftEditor(
                    state.selected, original?.start, original?.records.orEmpty(), original?.recurs ?: true,
                    types, morning, shiftOff, numeral, stringResource(Res.string.spaced_colon), spacedComma,
                    formatDate = { it.label(state.mainCalendar) },
                    shiftWorkKeyToString = { it },
                    sanitize = { it.replace("\n", "").replace("\r", "") },
                    onDismissRequest = close,
                    modifier = Modifier.padding(top = 16.dp),
                ) { start, recurs, records ->
                    val plan = if (records.isEmpty()) null else ShiftPlan(start, recurs, records)
                    if (plan == null) removeItem("shifts") else plan.save()
                    state.calendarOptions.shifts = plan
                }
            }
        }
    }
}
