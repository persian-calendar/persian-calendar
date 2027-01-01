package com.byagowi.persiancalendar.ui.calendar.reports

import android.content.Context
import androidx.annotation.CheckResult
import com.byagowi.persiancalendar.EN_DASH
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.ui.utils.isRtl
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.calendar
import com.byagowi.persiancalendar.utils.calendarText
import com.byagowi.persiancalendar.utils.createMonthEventsList
import com.byagowi.persiancalendar.utils.getEventsTitle
import com.byagowi.persiancalendar.utils.getSecondaryCalendarNumeral
import com.byagowi.persiancalendar.utils.monthFormatForSecondaryCalendar
import com.byagowi.persiancalendar.utils.monthLength
import com.byagowi.persiancalendar.utils.monthName
import io.github.persiancalendar.calendar.AbstractDate
import kotlinx.html.DIV
import kotlinx.html.body
import kotlinx.html.div
import kotlinx.html.h1
import kotlinx.html.head
import kotlinx.html.html
import kotlinx.html.meta
import kotlinx.html.script
import kotlinx.html.small
import kotlinx.html.span
import kotlinx.html.stream.createHTML
import kotlinx.html.style
import kotlinx.html.sub
import kotlinx.html.sup
import kotlinx.html.table
import kotlinx.html.td
import kotlinx.html.th
import kotlinx.html.tr
import kotlinx.html.unsafe

@CheckResult
fun monthHtmlReport(
    context: Context, date: AbstractDate, wholeYear: Boolean,
    deviceEvents: Map<Jdn, DeviceCalendarEventsStore>,
) = createHTML().html {
    attributes["lang"] = context.calendarText.language.language
    attributes["dir"] = if (context.resources.isRtl(context.calendarText.language)) "rtl" else "ltr"
    head {
        meta(charset = "utf8")
        style {
            unsafe {
                val calendarColumnsPercent = 100 / if (context.appSettings.week.showWeekNumbers) 8 else 7
                +"""
body { font-family: system-ui }
td { vertical-align: top }
table.calendar td, table.calendar th {
    width: $calendarColumnsPercent%;
    text-align: center;
    height: 2em;
}
.holiday { color: red; font-weight: bold }
.hasEvents { border-bottom: 1px dotted; }
table.events { padding: 1em 0; font-size: 95% }
table.events td { width: 50%; padding: 0 1em }
table { width: 100% }
h1 { text-align: center }
.page { break-after: page }
sup { font-size: x-small; position: absolute }
"""
            }
        }
    }
    body {
        (if (wholeYear) {
            val calendar = date.calendar
            (1..calendar.getYearMonths(date.year)).map { calendar.createDate(date.year, it, 1) }
        } else {
            listOf(date)
        }).forEach {
            div("page") {
                generateMonthPage(
                    context, it,
                    deviceEvents[Jdn(it)] ?: DeviceCalendarEventsStore.empty(),
                )
            }
        }
        script { unsafe { +"print()" } }
    }
}

private fun DIV.generateMonthPage(context: Context, date: AbstractDate, deviceEvents: DeviceCalendarEventsStore) {
    val [language, numeral] = context.calendarText
    val calendarSettings = context.appSettings.calendars
    val mainCalendar = calendarSettings.mainCalendar
    val secondaryCalendar = calendarSettings.secondaryCalendar
    val week = context.appSettings.week
    val events = context.createMonthEventsList(date, deviceEvents)

    fun generateDayClasses(jdn: Jdn, weekEndsAsHoliday: Boolean): String {
        val dayEvents = events[jdn] ?: emptyList()
        return listOf(
            "holiday" to ((jdn.weekDay in week.weekends && weekEndsAsHoliday) || dayEvents.any { it.isHoliday }),
            "hasEvents" to dayEvents.isNotEmpty(),
        ).filter { it.second }.joinToString(" ") { it.first }
    }
    h1 {
        +language.my.format(date.monthName(context.calendarText), numeral.format(date.year))
        val title = context.calendarText.monthFormatForSecondaryCalendar(date, secondaryCalendar ?: return@h1)
        small { +" ($title)" }
    }
    table("calendar") {
        tr {
            if (week.showWeekNumbers) th {}
            repeat(7) { th { +(week.start + it).title(context.calendarText) } }
        }
        val monthStartJdn = Jdn(date)
        val fixedStartingWeekDay = monthStartJdn.weekDay - week.start
        val startOfYearJdn = Jdn(date.calendar, date.year, 1, 1)
        (0..<6 * 7)
            .map {
                val index = it - fixedStartingWeekDay
                if (index !in (0..<date.monthLength)) return@map null
                (index + 1) to (monthStartJdn + index)
            }.chunked(7)
            .forEach { row ->
                val firstJdnInWeek = row.firstNotNullOfOrNull { it?.second/*jdn*/ } ?: return@forEach
                tr {
                    if (week.showWeekNumbers) {
                        val weekOfYear = firstJdnInWeek.getWeekOfYear(startOfYearJdn, week.start)
                        th { sub { small { +numeral.format(weekOfYear) } } }
                    }
                    row.forEach { pair ->
                        td {
                            val [dayOfMonth, jdn] = pair ?: return@td
                            span(generateDayClasses(jdn, true)) {
                                +numeral.format(dayOfMonth)
                            }
                            listOfNotNull(
                                secondaryCalendar?.let {
                                    val secondaryDateDay = (jdn on it).dayOfMonth
                                    val numeral = context.calendarText.getSecondaryCalendarNumeral(it)
                                    numeral.format(secondaryDateDay)
                                },
                                context.appSettings.shiftWork.workTitle(jdn),
                            ).joinToString(" ").takeIf { it.isNotEmpty() }?.let { sup { +" $it" } }
                        }
                    }
                }
            }
    }
    table("events") {
        tr {
            val titles = context.calendarText.formatPrintEventsList(events)
            if (titles.isEmpty()) return@tr
            val sizes = titles.map { it.second.length }.runningFold(0) { acc, it -> acc + it }
            val halfOfTotal = sizes.last() / 2
            val center = sizes.indexOfFirst { it > halfOfTotal }
            listOf(titles.take(center), titles.drop(center)).forEach {
                td {
                    it.forEach { [jdn, title] ->
                        div {
                            span(generateDayClasses(jdn, false)) {
                                +numeral.format((jdn on mainCalendar).dayOfMonth)
                            }
                            +context.calendarText.spacedColon
                            +title
                        }
                    }
                }
            }
        }
    }
}

private fun CalendarText.formatPrintEventsList(events: Map<Jdn, List<CalendarEvent<*>>>): List<Pair<Jdn, String>> {
    return events
        .toList()
        .sortedBy { [jdn, _] -> jdn.value }
        .mapNotNull { [jdn, events] ->
            val holidays =
                getEventsTitle(
                    events,
                    holiday = true,
                    showDeviceCalendarEvents = true,
                    insertRLM = false,
                    addIsHoliday = true,
                )
            val nonHolidays =
                getEventsTitle(
                    events,
                    holiday = false,
                    showDeviceCalendarEvents = true,
                    insertRLM = false,
                    addIsHoliday = true,
                )
            if (holidays.isEmpty() && nonHolidays.isEmpty())
                null
            else
                jdn to
                    buildString {
                        if (holidays.isNotEmpty()) append(holidays)
                        if (nonHolidays.isNotEmpty()) {
                            if (holidays.isNotEmpty()) appendLine()
                            append(nonHolidays)
                        }
                    }
        }.map { [jdn, title] -> jdn to title.replace("\n", " $EN_DASH ") }
}
