package com.byagowi.persiancalendar.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import com.byagowi.persiancalendar.shared.R as SharedR

internal const val shiftPreference = "cal.shifts"

internal data class ShiftPlan(
    val start: Jdn,
    val recurs: Boolean,
    val records: List<ShiftWorkRecord>,
) {
    private val period = records.sumOf { it.length }

    fun shift(day: Jdn): String? {
        val elapsed = day - start
        if (elapsed < 0 || period <= 0 || (!recurs && elapsed >= period)) return null
        var offset = elapsed % period
        return records.firstOrNull {
            offset -= it.length
            offset < 0
        }?.type
    }

    fun encode(types: List<String>): String = buildString {
        appendLine(start.value)
        append(recurs)
        for ((type, length) in records) {
            val preset = types.indexOf(type)
            append("\n$length")
            append(if (preset < 0) ":$type" else "@$preset")
        }
    }

    companion object {
        fun decode(value: String?, types: List<String>): ShiftPlan? {
            val lines = value?.lines() ?: return null
            val start = lines.first().toLongOrNull()?.takeIf { it in supportedDates } ?: return null
            val recurs = lines.getOrNull(1)?.toBooleanStrictOrNull() ?: return null
            val records = lines.drop(2).map { line ->
                val separator = line.indexOfAny(charArrayOf(':', '@'))
                if (separator <= 0) return null
                val length = line.take(separator).toIntOrNull() ?: return null
                val name = line.drop(separator + 1)
                val type = if (line[separator] == ':') name
                else types.getOrNull(name.toIntOrNull() ?: return null) ?: return null
                if (length !in 1..99 || type.isBlank()) return null
                ShiftWorkRecord(type, length)
            }
            return if (records.isEmpty()) null else ShiftPlan(Jdn(start), recurs, records)
        }
    }
}

@Composable
internal fun shiftTitles() = listOf(
    stringResource(SharedR.string.shift_work_morning),
    stringResource(SharedR.string.shift_work_evening),
    stringResource(SharedR.string.shift_work_night),
    stringResource(SharedR.string.shift_work_off),
)

@Composable
internal fun ShiftDialog(
    state: TvState,
    original: ShiftPlan?,
    types: List<String>,
    close: () -> Unit,
    save: (ShiftPlan?) -> Unit,
) {
    val records = rememberSaveable {
        (original?.records ?: listOf(ShiftWorkRecord(types.first(), 1))).toMutableStateList()
    }
    var start by rememberSaveable { mutableStateOf(original?.start ?: state.selected) }
    var recurs by rememberSaveable { mutableStateOf(original?.recurs ?: true) }
    val startFocus = remember { FocusRequester() }
    TvDialog(stringResource(SharedR.string.shift_work_settings), close) {
        TvText(stringResource(R.string.cal_shift_start))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TvDateAction(state, start, Modifier.weight(1f).focusRequester(startFocus)) {
                start = it
            }
            val marker = if (recurs) "✓" else "○"
            TvAction("$marker  " + stringResource(SharedR.string.recurs), selected = recurs) {
                recurs = !recurs
            }
        }
        records.forEachIndexed { index, record ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TvAction(stringResource(R.string.cal_preset)) {
                    val type = types[(types.indexOf(record.type) + 1) % types.size]
                    records[index] = record.copy(type = type)
                }
                TvInput(
                    stringResource(R.string.cal_shift), record.type,
                    { name ->
                        if (name.length <= 40 && '\n' !in name && '\r' !in name) {
                            records[index] = record.copy(type = name)
                        }
                    },
                    Modifier.weight(1f),
                )
                val down = stringResource(R.string.cal_shorter)
                val up = stringResource(R.string.cal_longer)
                val length = record.length
                TvAction(
                    "−", Modifier.semantics { contentDescription = down }, enabled = length > 1,
                ) { records[index] = record.copy(length = length - 1) }
                TvText(pluralStringResource(SharedR.plurals.days, length, state.format(length)))
                TvAction(
                    "+", Modifier.semantics { contentDescription = up }, enabled = length < 99,
                ) { records[index] = record.copy(length = length + 1) }
                TvAction(stringResource(SharedR.string.remove)) {
                    startFocus.requestFocus()
                    records.removeAt(index)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TvAction(stringResource(SharedR.string.add)) {
                records.add(ShiftWorkRecord(types.last(), 1))
            }
            TvAction(stringResource(SharedR.string.shift_work_reset_button)) {
                records.clear()
                start = state.selected
            }
            val valid = records.none { it.type.isBlank() }
            TvAction(stringResource(SharedR.string.save), enabled = valid) {
                val plan = if (records.isEmpty()) null
                else ShiftPlan(start, recurs, records.toList())
                state.prefs.edit { putString(shiftPreference, plan?.encode(types)) }
                save(plan)
                close()
            }
        }
    }
}
