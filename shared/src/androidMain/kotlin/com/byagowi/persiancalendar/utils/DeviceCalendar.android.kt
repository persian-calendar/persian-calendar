package com.byagowi.persiancalendar.utils

import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import kotlin.time.Duration.Companion.days

// Include the adjacent UTC dates so all-day events survive local time zone offsets.
fun calendarInstancesUri(startMillis: Long, endExclusiveMillis: Long): Uri? {
    val builder = CalendarContract.Instances.CONTENT_URI.buildUpon() ?: return null
    ContentUris.appendId(builder, startMillis - 1.days.inWholeMilliseconds)
    ContentUris.appendId(builder, endExclusiveMillis + 1.days.inWholeMilliseconds)
    return builder.build()
}

fun Intent.withEventTimes(beginMillis: Long, endMillis: Long, allDay: Boolean): Intent =
    putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, allDay)
