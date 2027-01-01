package com.byagowi.persiancalendar.entities

import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.generated.irregularRecurringEvents
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import io.github.persiancalendar.calendar.AbstractDate

fun EventSource?.occursInPersianYear(year: Int, metadata: Map<String, Any>): Boolean {
    val begin = metadata["beginningPersianYear"] as? Int ?: if (this == EventSource.Iran) 1358 else null
    val end = metadata["endingPersianYear"] as? Int
    return (begin == null || year >= begin) && (end == null || year <= end)
}

fun CalendarRecord.dateIn(calendar: Calendar, year: Int): Jdn? {
    val date = Jdn(calendar, year, month, day)
    // Invalid leap days can roll over into the following month.
    return date.takeIf { (it on calendar).dayOfMonth == day && source.occursInPersianYear(it.toPersianDate().year, metadata) }
}

fun Calendar.forEachRecurringEvent(
    year: Int,
    enabled: (EventSource, Boolean) -> Boolean = { _, _ -> true },
    emit: (CalendarRecord, AbstractDate) -> Unit,
) {
    forEachRecurringRule(this, enabled, { rule, calendar -> getDateInstance(rule, year, calendar) }, emit)
}

fun Jdn.forEachRecurringEvent(
    enabled: (EventSource, Boolean) -> Boolean,
    emit: (CalendarRecord) -> Unit,
) {
    // Keep the original rule order across calendars for the daily agenda.
    forEachRecurringRule(null, enabled, { rule, calendar ->
        val date = this on calendar
        date.takeIf { getDateInstance(rule, date.year, calendar) == date }
    }) { record, _ -> emit(record) }
}

private inline fun forEachRecurringRule(
    calendar: Calendar?,
    enabled: (EventSource, Boolean) -> Boolean,
    resolve: (Map<String, Any>, Calendar) -> AbstractDate?,
    emit: (CalendarRecord, AbstractDate) -> Unit,
) {
    for (rule in irregularRecurringEvents) {
        val type = eventCalendar(rule) ?: continue
        if (calendar != null && type != calendar) continue
        val source = EventSource.entries.firstOrNull { it.name == rule["type"] } ?: continue
        val holiday = (rule["holiday"] as? Boolean).debugAssertNotNull == true
        if (!enabled(source, holiday)) continue
        val date = resolve(rule, type) ?: continue
        val title = (rule["title"] as? String).debugAssertNotNull ?: continue
        emit(CalendarRecord(title, source, holiday, date.month, date.dayOfMonth, rule), date)
    }
}

fun eventCalendar(event: Map<String, Any>): Calendar? =
    when (event["calendar"]) {
        "Gregorian" -> Calendar.GREGORIAN
        "Persian" -> Calendar.SHAMSI
        "Hijri" -> Calendar.ISLAMIC
        "Nepali" -> Calendar.NEPALI
        else -> null
    }

fun getDateInstance(event: Map<String, Any>, year: Int, type: Calendar): AbstractDate? {
    return when (event["rule"]) {
        "single event" -> {
            if ((event["year"] as? Int).debugAssertNotNull != year) return null
            val month = (event["month"] as? Int).debugAssertNotNull ?: return null
            val day = (event["day"] as? Int).debugAssertNotNull ?: return null
            type.createDate(year, month, day)
        }

        "nth day from" -> {
            val nth = (event["nth"] as? Int).debugAssertNotNull ?: return null
            val day = (event["day"] as? Int).debugAssertNotNull ?: return null
            val month = (event["month"] as? Int).debugAssertNotNull ?: return null
            (Jdn(type, year, month, day) + nth - 1) on type
        }

        "end of month" -> {
            val month = (event["month"] as? Int).debugAssertNotNull ?: return null
            type.createDate(year, month, type.getMonthLength(year, month))
        }

        "last weekday of month" -> {
            val month = (event["month"] as? Int).debugAssertNotNull ?: return null
            val weekDay = (event["weekday"] as? Int).debugAssertNotNull ?: return null
            val offset = (event["offset"] as? Int) ?: 0
            type.createDate(year, month, type.getLastWeekDayOfMonth(year, month, weekDay) + offset)
        }

        "nth weekday of month" -> {
            val month = (event["month"] as? Int).debugAssertNotNull ?: return null
            val weekDay = (event["weekday"] as? Int).debugAssertNotNull ?: return null
            val nth = (event["nth"] as? Int).debugAssertNotNull ?: return null
            type.createDate(year, month, type.getNthWeekDayOfMonth(year, month, weekDay, nth))
        }

        else -> {
            null.debugAssertNotNull
        }
    }
}
