package com.byagowi.persiancalendar.entities

import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.utils.calendar
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.calendar.NepaliDate
import io.github.persiancalendar.calendar.PersianDate

sealed class CalendarEvent<T : AbstractDate>(
    val title: String, val isHoliday: Boolean, val date: T, val source: EventSource?,
    val metadata: Map<String, Any>,
) {
    class GregorianCalendarEvent(
        title: String, isHoliday: Boolean, date: CivilDate, source: EventSource?,
        metadata: Map<String, Any>,
    ) : CalendarEvent<CivilDate>(title, isHoliday, date, source, metadata)

    class IslamicCalendarEvent(
        title: String, isHoliday: Boolean, date: IslamicDate, source: EventSource?,
        metadata: Map<String, Any>,
    ) : CalendarEvent<IslamicDate>(title, isHoliday, date, source, metadata)

    class PersianCalendarEvent(
        title: String, isHoliday: Boolean, date: PersianDate, source: EventSource?,
        metadata: Map<String, Any>,
    ) : CalendarEvent<PersianDate>(title, isHoliday, date, source, metadata)

    class EquinoxCalendarEvent(
        title: String, isHoliday: Boolean, date: PersianDate, source: EventSource?,
        metadata: Map<String, Any>,
        val remainingMillis: Long,
    ) : CalendarEvent<PersianDate>(title, isHoliday, date, source, metadata)

    class NepaliCalendarEvent(
        title: String, isHoliday: Boolean, date: NepaliDate, source: EventSource?,
        metadata: Map<String, Any>,
    ) : CalendarEvent<NepaliDate>(title, isHoliday, date, source, metadata)

    class DeviceCalendarEvent(
        title: String, isHoliday: Boolean, source: EventSource?,
        metadata: Map<String, Any> = emptyMap(),
        val id: Long, val description: String, val interval: DeviceEventInterval,
        val color: String, val time: String?,
    ) : CalendarEvent<CivilDate>(title, isHoliday, interval.date, source, metadata) {
        val start get() = interval.start
        val end get() = interval.end
        val isAllDay get() = interval.isAllDay
    }

    fun searchDate(today: Jdn, selectedMonthOffset: Int): Jdn {
        if (date.year != -1) return Jdn(date)
        val calendar = date.calendar
        val selectedMonth = calendar.getMonthStartFromMonthsDistance(today, selectedMonthOffset)
        val year = selectedMonth.yearForAnnualEvent(date.month)
        return Jdn(calendar, year, date.month, date.dayOfMonth)
    }

    val oneLinerTitleWithTime
        get() =
            when (this) {
                is DeviceCalendarEvent -> {
                    if (time == null) {
                        title
                    } else {
                        language.inParentheses.format(title, time)
                    }
                }

                else -> {
                    title
                }
            }

    override fun equals(other: Any?): Boolean {
        return other is CalendarEvent<*> &&
            other.title == title && other.isHoliday == isHoliday && other.date == date && (!(this is EquinoxCalendarEvent && other is EquinoxCalendarEvent) || remainingMillis == other.remainingMillis)
        // Let's not get into details of device calendar
    }

    override fun hashCode(): Int {
        var result = title.hashCode()
        result = 31 * result + isHoliday.hashCode()
        result = 31 * result + date.hashCode()
        if (this is EquinoxCalendarEvent) result = 31 * result + remainingMillis.hashCode()
        return result
    }
}
