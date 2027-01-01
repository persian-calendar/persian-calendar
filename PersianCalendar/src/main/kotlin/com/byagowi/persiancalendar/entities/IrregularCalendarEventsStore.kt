package com.byagowi.persiancalendar.entities

import androidx.core.util.lruCache
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.utils.calendar
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.calendar.NepaliDate
import io.github.persiancalendar.calendar.PersianDate

class IrregularCalendarEventsStore(private val eventsRepository: EventsRepository) {
    private fun createCache(type: Calendar) =
        lruCache(32, create = { year: Int -> generateEntry(year, type) })

    private val persianEvents = createCache(Calendar.SHAMSI)
    private val islamicEvents = createCache(Calendar.ISLAMIC)
    private val gregorianEvents = createCache(Calendar.GREGORIAN)
    private val nepaliEvents = createCache(Calendar.NEPALI)

    @Suppress("UNCHECKED_CAST")
    fun <T : CalendarEvent<*>> getEventsList(year: Int, type: Calendar): List<T> {
        return when (type) {
            Calendar.SHAMSI -> persianEvents[year]
            Calendar.ISLAMIC -> islamicEvents[year]
            Calendar.GREGORIAN -> gregorianEvents[year]
            Calendar.NEPALI -> nepaliEvents[year]
        } as? List<T> ?: emptyList()
    }

    fun <T : CalendarEvent<out AbstractDate>> getEvents(date: AbstractDate): List<T> =
        getEventsList<T>(date.year, date.calendar).filter { it.date == date }

    private fun enabled(source: EventSource, holiday: Boolean) =
        when (source) {
            EventSource.International -> eventsRepository.international
            EventSource.Iran -> eventsRepository.iranOthers || (holiday && eventsRepository.iranHolidays)
            EventSource.Afghanistan -> eventsRepository.afghanistanOthers || (holiday && eventsRepository.afghanistanHolidays)
            EventSource.Nepal -> eventsRepository.nepalOthers || (holiday && eventsRepository.nepalHolidays)
            EventSource.AncientIran -> eventsRepository.iranAncient
            EventSource.IranFormer -> false
        }

    private fun generateEntry(year: Int, type: Calendar): List<CalendarEvent<*>> =
        buildList {
            type.forEachRecurringEvent(year, ::enabled) { record, date ->
                val title = "${record.title} (${numeral.format(year)})"
                val source = record.source
                val isHoliday = record.isHolidayFor(eventsRepository.iranHolidays, eventsRepository.afghanistanHolidays)
                val metadata = record.metadata + (EventsRepository.ORIGINAL_TITLE to record.title)
                when (date) {
                    is PersianDate -> {
                        CalendarEvent.PersianCalendarEvent(title, isHoliday, date, source, metadata)
                    }

                    is IslamicDate -> {
                        CalendarEvent.IslamicCalendarEvent(title, isHoliday, date, source, metadata)
                    }

                    is CivilDate -> {
                        CalendarEvent.GregorianCalendarEvent(title, isHoliday, date, source, metadata)
                    }

                    is NepaliDate -> {
                        CalendarEvent.NepaliCalendarEvent(title, isHoliday, date, source, metadata)
                    }

                    else -> {
                        null
                    }
                }.debugAssertNotNull?.let(::add)
            }
        }
}
