package com.byagowi.persiancalendar.utils

import android.content.SharedPreferences
import androidx.compose.runtime.Stable
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_RECURS
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_SETTING
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_STARTING_JDN
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.ShiftPlan
import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import com.byagowi.persiancalendar.entities.abbreviatedShiftTitle
import com.byagowi.persiancalendar.global.shiftWorkTitles

// Older editors stored translated menu labels. Leave custom and ambiguous names intact.
internal fun normalizeShiftTitles(records: String, titles: Map<String, String>): String =
    records.split(',').joinToString(",") { record ->
        val label = record.substringBefore('=')
        val match = titles.entries.singleOrNull { it.value == label }
        if (match == null || '=' !in record || label in titles)
            record
        else
            match.key + record.substring(label.length)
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
        records =
            (preferences
                .getString(PREF_SHIFT_WORK_SETTING, null)
                .orEmpty())
                .splitFilterNotEmpty(",")
                .map { it.splitFilterNotEmpty("=") }
                .filter { it.size == 2 }
                .map { ShiftWorkRecord(type = it[0], length = it[1].toIntOrNull() ?: 1) },
    )

    private val plan = startingJdn?.let { ShiftPlan(it, recurs, records) }

    fun workTitle(jdn: Jdn, abbreviated: Boolean = false): String? {
        val type = plan?.shift(jdn) ?: return null
        // Skip rests on abbreviated mode
        if (recurs && abbreviated && (type == "r" || type == shiftWorkTitles["r"])) return null

        val title = shiftWorkTitles[type] ?: type
        return if (abbreviated) title.abbreviatedShiftTitle() else title
    }

    companion object {
        val empty = ShiftWorkSettings(true, null, emptyList())
    }
}
