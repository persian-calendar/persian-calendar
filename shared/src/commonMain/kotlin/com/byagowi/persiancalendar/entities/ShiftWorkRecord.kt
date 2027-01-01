package com.byagowi.persiancalendar.entities

import com.byagowi.persiancalendar.parcelize.CommonParcelable
import com.byagowi.persiancalendar.parcelize.CommonParcelize

@CommonParcelize
data class ShiftWorkRecord(val type: String, val length: Int) : CommonParcelable

data class ShiftPlan(
    val start: Jdn,
    val recurs: Boolean,
    val records: List<ShiftWorkRecord>,
) {
    private val period = records.sumOf { it.length }

    fun shift(day: Jdn): String? {
        val elapsed = day - start
        if (elapsed < 0 || period <= 0 || (!recurs && elapsed >= period)) return null
        var offset = elapsed % period
        return records
            .firstOrNull {
                offset -= it.length
                offset < 0
            }?.type
    }
}

fun String.abbreviatedShiftTitle(): String =
    if (length <= 2)
        this
    else
        split('/').mapNotNull { it.trim().firstOrNull() }.joinToString("/")
