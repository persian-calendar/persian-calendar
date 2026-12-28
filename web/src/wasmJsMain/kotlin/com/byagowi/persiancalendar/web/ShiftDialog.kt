package com.byagowi.persiancalendar.web

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.add
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.recurs
import com.byagowi.persiancalendar.shared.generated.resources.remove
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_days_head
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_evening
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_morning
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_night
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_record_title
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_reset_button
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_starting_date
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_starting_date_edit
import com.byagowi.persiancalendar.ui.common.AppDropdownMenu
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.icons.material.filled.expandMoreIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.removeCircleOutlineIcon
import com.byagowi.persiancalendar.web.resources.leave
import com.byagowi.persiancalendar.web.resources.shift_type
import kotlinx.browser.localStorage
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.byagowi.persiancalendar.web.resources.Res as WebRes

internal data class Shifts(val start: Jdn, val recurs: Boolean, val records: List<ShiftWorkRecord>) {
    private val period = records.sumOf { it.length }

    fun title(day: Jdn, abbreviated: Boolean = false): String? {
        var index = day - start
        if (period == 0 || index < 0 || (!recurs && index >= period)) return null
        index %= period
        val type = records.first {
            index -= it.length
            index < 0
        }.type
        if (abbreviated && recurs && type == shiftOff) return null
        if (!abbreviated || type.length <= 2) return type
        return type.split('/').mapNotNull { it.trim().firstOrNull() }.joinToString("/")
    }

    fun save() {
        localStorage.setItem("shifts", buildString {
            appendLine(start.value)
            appendLine(recurs)
            for (record in records) appendLine(record.length.toString() + ":" + record.type)
        })
    }
}

internal fun readShifts(): Shifts? {
    val lines = localStorage.getItem("shifts")?.lines() ?: return null
    val start = lines.first().toLongOrNull() ?: return null
    val recurs = lines.getOrNull(1)?.toBooleanStrictOrNull() ?: return null
    val records = lines.drop(2).mapNotNull { line ->
        val length = line.substringBefore(':').toIntOrNull() ?: return@mapNotNull null
        val type = line.substringAfter(':', "")
        if (length in 1..99 && type.isNotBlank()) ShiftWorkRecord(type, length) else null
    }
    return if (records.isEmpty()) null else Shifts(Jdn(start), recurs, records)
}

@Composable
internal fun ShiftDialog(state: CalendarState, close: () -> Unit) {
    val original = state.calendarOptions.shifts
    val morning = stringResource(Res.string.shift_work_morning)
    val evening = stringResource(Res.string.shift_work_evening)
    val night = stringResource(Res.string.shift_work_night)
    val types = listOf(
        morning, shiftOff, evening, night, stringResource(WebRes.string.leave),
        "$morning/$night", "$morning/$evening", "$evening/$night",
    )
    // Wasm string resources may be empty until their first asynchronous load finishes.
    if (types.any { it.isBlank() }) return
    val records = remember {
        (original?.records ?: listOf(ShiftWorkRecord(types.first(), 1))).toMutableStateList()
    }
    var recurs by remember { mutableStateOf(original?.recurs ?: true) }
    var editing by remember { mutableStateOf(original != null) }
    val start = if (editing && original != null) original.start else state.selected
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(8.dp).widthIn(max = 560.dp).fillMaxWidth(),
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
        ) {
            CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyMedium) {
                Column(Modifier.padding(vertical = 16.dp)) {
                    Column(Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
                        Text(
                            stringResource(
                                if (editing) Res.string.shift_work_starting_date_edit else Res.string.shift_work_starting_date,
                                start.label(state.mainCalendar),
                            ),
                            Modifier.padding(horizontal = 24.dp),
                        )
                        Row(
                            Modifier.fillMaxWidth().toggleable(recurs, role = Role.Checkbox) { recurs = it }
                                .height(48.dp).padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(recurs, null)
                            Spacer(Modifier.width(24.dp))
                            Text(stringResource(Res.string.recurs))
                        }
                        TextButton({
                            editing = false
                            records.clear()
                        }, Modifier.fillMaxWidth()) { Text(stringResource(Res.string.shift_work_reset_button)) }
                        val summary = records.filter { it.length != 0 }.map {
                            pluralStringResource(Res.plurals.shift_work_record_title, it.length, it.length.num(), it.type)
                        }.joinToString(spacedComma)
                        if (summary.isNotEmpty()) {
                            Text(summary, Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center)
                        }
                        records.forEachIndexed { index, record ->
                            ShiftRow(index, record, types, { records[index] = it }, { records.removeAt(index) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                        TextButton({
                            records.add(ShiftWorkRecord(types[1], 1))
                            scope.launch {
                                withFrameNanos { }
                                scroll.animateScrollTo(scroll.maxValue)
                            }
                        }) { Text(stringResource(Res.string.add)) }
                        Spacer(Modifier.weight(1f))
                        TextButton(close) { Text(stringResource(Res.string.cancel)) }
                        Spacer(Modifier.width(8.dp))
                        TextButton({
                            val active = records.filter { it.length > 0 }
                            val shifts = if (active.isEmpty()) null else Shifts(start, recurs, active)
                            if (shifts == null) localStorage.removeItem("shifts") else shifts.save()
                            state.calendarOptions.shifts = shifts
                            close()
                        }, enabled = records.none { it.type.isBlank() && it.length > 0 }) {
                            Text(stringResource(Res.string.accept))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShiftRow(
    index: Int,
    record: ShiftWorkRecord,
    types: List<String>,
    update: (ShiftWorkRecord) -> Unit,
    remove: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text((index + 1).num() + ": ")
        Box(Modifier.weight(.7f)) {
            var expanded by remember { mutableStateOf(false) }
            TextField(
                record.type, { update(record.copy(type = it.replace("\n", ""))) },
                isError = record.length != 0 && record.type.isBlank(),
                singleLine = true,
                trailingIcon = { AppIconButton(expandMoreIcon, stringResource(WebRes.string.shift_type)) { expanded = true } },
            )
            AppDropdownMenu(expanded, { expanded = false }, minWidth = 40.dp) {
                types.forEach { type ->
                    AppDropdownMenuItem({ Text(type) }) {
                        update(record.copy(type = type))
                        expanded = false
                    }
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        Box(Modifier.weight(.3f)) {
            var expanded by remember { mutableStateOf(false) }
            TextField(record.length.num(), {}, readOnly = true, singleLine = true)
            Box(Modifier.matchParentSize().clickable(
                role = Role.Button, onClickLabel = stringResource(Res.string.shift_work_days_head),
            ) { expanded = true })
            AppDropdownMenu(expanded, { expanded = false }, minWidth = 40.dp) {
                repeat(15) { length ->
                    AppDropdownMenuItem({ Text(length.num()) }) {
                        update(record.copy(length = length))
                        expanded = false
                    }
                }
            }
        }
        IconButton(onClick = remove) {
            Icon(removeCircleOutlineIcon, stringResource(Res.string.remove), tint = MaterialTheme.colorScheme.primary)
        }
    }
}
