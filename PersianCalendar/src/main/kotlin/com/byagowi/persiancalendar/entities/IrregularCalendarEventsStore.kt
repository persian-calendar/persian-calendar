package com.byagowi.persiancalendar.entities

import androidx.core.util.lruCache
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.generated.irregularRecurringEvents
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

    // Create actually usable irregular event of a year based on defined rules and enabled holidays
    private fun generateEntry(year: Int, type: Calendar): List<CalendarEvent<*>> {
        return irregularRecurringEvents.filter { event ->
            if (type != eventCalendar(event)) return@filter false
            val isHoliday = (event["holiday"] as? Boolean).debugAssertNotNull == true
            when {
                event["type"] == "International" && eventsRepository.international -> true
                event["type"] == "Iran" && eventsRepository.iranHolidays && isHoliday -> true
                event["type"] == "Iran" && eventsRepository.iranOthers -> true
                event["type"] == "Afghanistan" && eventsRepository.afghanistanHolidays && isHoliday -> true
                event["type"] == "Afghanistan" && eventsRepository.afghanistanOthers -> true
                event["type"] == "Nepal" && eventsRepository.nepalHolidays && isHoliday -> true
                event["type"] == "Nepal" && eventsRepository.nepalOthers -> true
                event["type"] == "AncientIran" && eventsRepository.iranAncient -> true
                else -> false
            }
        }.mapNotNull { event ->
            val date = getDateInstance(event, year, type) ?: return@mapNotNull null
            val originalTitle =
                (event["title"] as? String).debugAssertNotNull ?: return@mapNotNull null
            val title = "$originalTitle (${numeral.format(year)})"
            val source = EventSource.entries.firstOrNull { it.name == event["type"] }
            val isHoliday = eventsRepository.determineIsHoliday(source, event["holiday"] == true)
            val metadata = event + (EventsRepository.ORIGINAL_TITLE to originalTitle)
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

                else -> null
            }.debugAssertNotNull
        }
    }
}
