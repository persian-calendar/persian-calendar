package com.byagowi.persiancalendar.utils

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_RECURS
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_SETTING
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_STARTING_JDN
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.shiftWorkTitles
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.days
import com.byagowi.persiancalendar.shared.generated.resources.days_distance
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Older editors stored translated menu labels. Leave custom and ambiguous names intact.
internal fun normalizeShiftTitles(records: String, titles: Map<String, String>): String =
    records.split(',').joinToString(",") { record ->
        val label = record.substringBefore('=')
        val match = titles.entries.singleOrNull { it.value == label }
        if (match == null || '=' !in record || label in titles) record
        else match.key + record.substring(label.length)
    }

@Stable
data class ShiftWorkSettings(
    val recurs: Boolean,
    val startingJdn: Jdn?,
    val records: List<ShiftWorkRecord>,
) {
    constructor(preferences: SharedPreferences) : this(
        recurs = preferences.getBoolean(PREF_SHIFT_WORK_RECURS, true),
        startingJdn = preferences.getJdnOrNull(PREF_SHIFT_WORK_STARTING_JDN),
        records = (preferences.getString(PREF_SHIFT_WORK_SETTING, null)
            .orEmpty()).splitFilterNotEmpty(",").map { it.splitFilterNotEmpty("=") }
            .filter { it.size == 2 }
            .map { ShiftWorkRecord(type = it[0], length = it[1].toIntOrNull() ?: 1) },
    )

    private val totalDays: Int = records.sumOf { it.length }

    fun workTitle(jdn: Jdn, abbreviated: Boolean = false): String? {
        val shiftWorkStartingJdn = startingJdn ?: return null
        if (jdn < shiftWorkStartingJdn || totalDays == 0) return null

        val passedDays = jdn - shiftWorkStartingJdn
        if (!recurs && passedDays >= totalDays) return null

        val dayInPeriod = passedDays % totalDays

        var accumulation = 0
        val type = records.firstOrNull {
            accumulation += it.length
            accumulation > dayInPeriod
        }?.type ?: return null

        // Skip rests on abbreviated mode
        if (recurs && abbreviated && (type == "r" || type == shiftWorkTitles["r"])) return null

        val title = shiftWorkTitles[type] ?: type
        return if (abbreviated && title.length > 2) {
            title.split('/').mapNotNull { it.trim().firstOrNull() }.joinToString("/")
        } else title
    }

    @Composable
    fun getShiftWorksInDaysDistance(today: Jdn, jdn: Jdn): String? {
        if (records.isEmpty()) return null
        if ((jdn - today) !in 1..365) return null
        val shiftWorksInDaysDistance = (today + 1..jdn).groupBy(::workTitle)
        if (shiftWorksInDaysDistance.size < 2 || null in shiftWorksInDaysDistance) return null
        @Suppress("SimplifiableCallChain") return stringResource(Res.string.days_distance) + spacedColon + shiftWorksInDaysDistance.entries.map { [title, days] ->
            pluralStringResource(
                Res.plurals.days, days.size, numeral.format(days.size),
            ) + " " + title
        }.joinToString(spacedComma)
    }

    companion object {
        val empty = ShiftWorkSettings(true, null, emptyList())
    }
}
