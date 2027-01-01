package com.byagowi.persiancalendar.entities

import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.generated.gregorianEvents
import com.byagowi.persiancalendar.generated.islamicEvents
import com.byagowi.persiancalendar.generated.nepaliEvents
import com.byagowi.persiancalendar.generated.persianEvents
import io.github.persiancalendar.calendar.AbstractDate

fun CalendarRecord.isHolidayFor(iranHolidays: Boolean, afghanistanHolidays: Boolean) =
    isHoliday &&
        when (source) {
            EventSource.Iran -> iranHolidays
            EventSource.Afghanistan -> afghanistanHolidays
            else -> true
        }

val Calendar.eventRecords: List<CalendarRecord>
    get() =
        when (this) {
            Calendar.SHAMSI -> persianEvents
            Calendar.ISLAMIC -> islamicEvents
            Calendar.GREGORIAN -> gregorianEvents
            Calendar.NEPALI -> nepaliEvents
        }

val eventCalendars = listOf(Calendar.SHAMSI, Calendar.ISLAMIC, Calendar.GREGORIAN)

private fun eventDayKey(month: Int, day: Int) = month * 100 + day

fun AbstractDate.yearForAnnualEvent(eventMonth: Int) = if (eventMonth < month) year + 1 else year

val AbstractDate.eventDayKey get() = eventDayKey(month, dayOfMonth)

fun List<CalendarRecord>.indexByDay() = groupBy { eventDayKey(it.month, it.day) }

val eventsByDay by lazy { eventCalendars.associateWith { it.eventRecords.indexByDay() } }
