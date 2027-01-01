package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.eventDayKey
import com.byagowi.persiancalendar.entities.eventsByDay
import com.byagowi.persiancalendar.entities.forEachRecurringEvent
import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.utils.calendar
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.calendar.PersianDate

sealed interface EntryType {
    object Date : EntryType

    class NonHoliday(val source: EventSource?) : EntryType

    class Holiday(val source: EventSource?) : EntryType
}

class Entry(val title: String, val type: EntryType, val jdn: Jdn? = null)

private const val spacedComma = "، "

fun generateEntries(
    localeUtils: LocaleUtils,
    startingDay: Jdn,
    enabledEvents: Set<String>,
    days: Int,
    withYear: Boolean,
): List<Entry> {
    var previousYear = 0
    return (0..<days).flatMap { day ->
        val jdn = startingDay + day
        val civilDate = jdn.toCivilDate()
        val persianDate = jdn.toPersianDate()
        if (previousYear == 0) previousYear = persianDate.year
        val events = getEventsOfDay(enabledEvents, civilDate)
        if (events.isNotEmpty() || day == 0) {
            var dateTitle =
                localeUtils.weekDayName(jdn) + spacedComma +
                    localeUtils.format(persianDate.dayOfMonth) + " " +
                    localeUtils.persianMonth(persianDate)
            if (withYear && (previousYear != persianDate.year || day == 0)) {
                dateTitle += " " + localeUtils.format(persianDate.year)
            }
            previousYear = persianDate.year
            listOf(
                Entry(dateTitle, EntryType.Date, jdn),
            ) +
                events.ifEmpty {
                    listOf(Entry("رویدادی یافت نشد", EntryType.NonHoliday(null)))
                }
        } else {
            emptyList()
        }
    }
}

private fun isEnabled(source: EventSource, holiday: Boolean, enabled: Set<String>): Boolean =
    when (source) {
        EventSource.Iran -> holiday || iranNonHolidaysKey in enabled
        EventSource.International -> internationalKey in enabled
        EventSource.AncientIran -> ancientIranKey in enabled
        else -> false
    }

const val iranNonHolidaysKey = "iranNonHolidays"
const val internationalKey = "international"
const val ancientIranKey = "ancientIran"

fun getEventsOfDay(enabledEvents: Set<String>, civilDate: CivilDate): List<Entry> {
    val jdn = civilDate.toJdn()
    val persianDate = PersianDate(jdn)
    val islamicDate = IslamicDate(jdn)
    val events =
        buildList {
            fun addEvent(record: CalendarRecord) {
                val type = if (record.isHoliday) EntryType.Holiday(record.source) else EntryType.NonHoliday(record.source)
                add(Entry(record.title, type))
            }

            fun addFixed(date: AbstractDate) {
                eventsByDay.getValue(date.calendar)[date.eventDayKey]?.forEach {
                    if (isEnabled(it.source, it.isHoliday, enabledEvents)) addEvent(it)
                }
            }
            addFixed(persianDate)
            addFixed(islamicDate)
            Jdn(jdn).forEachRecurringEvent({ source, holiday -> isEnabled(source, holiday, enabledEvents) }, ::addEvent)
            addFixed(civilDate)
        }
    return events.filter { it.type is EntryType.Holiday } + events.filter { it.type is EntryType.NonHoliday }
}
