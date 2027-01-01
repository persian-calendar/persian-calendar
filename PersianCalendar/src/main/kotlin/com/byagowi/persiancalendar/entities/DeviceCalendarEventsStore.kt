package com.byagowi.persiancalendar.entities

import io.github.persiancalendar.calendar.CivilDate

/** Provider instances are occurrences, and can occupy several dates. No annual-event hashing. */
class DeviceCalendarEventsStore(events: List<CalendarEvent.DeviceCalendarEvent>) {
    private val occurrences = events.sortedBy { it.interval.beginMillis }

    fun getEvents(date: CivilDate): List<CalendarEvent.DeviceCalendarEvent> =
        occurrences.filter { it.interval.occupies(date) }

    fun getAllEvents(): List<CalendarEvent.DeviceCalendarEvent> = occurrences

    // CalendarEvent equality intentionally ignores provider timing and identity.
    internal fun occurrenceKeys() =
        occurrences.map {
            OccurrenceKey(
                it.id, it.interval.beginMillis, it.interval.endMillis, it.isAllDay,
                it.title, it.time, it.isHoliday, it.color,
            )
        }

    internal data class OccurrenceKey(
        val id: Long,
        val begin: Long,
        val end: Long,
        val allDay: Boolean,
        val title: String,
        val time: String?,
        val holiday: Boolean,
        val color: String,
    )

    companion object {
        fun empty() = DeviceCalendarEventsStore(emptyList())
    }
}
