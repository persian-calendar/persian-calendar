package com.byagowi.persiancalendar.web

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn

internal const val dayMillis = 86_400_000L
internal const val epoch = 2440588L

internal fun Long.date() = Jdn(floorDiv(dayMillis) + epoch)
internal fun Long.timeLabel(withSeconds: Boolean = false): String {
    val seconds = mod(dayMillis) / 1000
    fun twoDigits(value: Long) = (value % 60).toString().padStart(2, '0')
    val time = "${seconds / 3600}:${twoDigits(seconds / 60)}" + if (withSeconds) ":${twoDigits(seconds)}" else ""
    return time.num()
}

internal fun Long.labelWithTime(withSeconds: Boolean = false, calendar: Calendar = Calendar.SHAMSI) =
    "${timeLabel(withSeconds)}، ${date().label(calendar)}"
