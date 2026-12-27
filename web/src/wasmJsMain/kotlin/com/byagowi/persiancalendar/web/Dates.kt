package com.byagowi.persiancalendar.web

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.eventCalendar
import com.byagowi.persiancalendar.entities.getDateInstance
import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.generated.gregorianEvents
import com.byagowi.persiancalendar.generated.irregularRecurringEvents
import com.byagowi.persiancalendar.generated.islamicEvents
import com.byagowi.persiancalendar.generated.persianEvents
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.IslamicDate
import kotlinx.browser.localStorage

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun localDate(): String = js("new Date().toLocaleDateString('sv-SE')")

fun today(): Jdn {
    val (y, m, d) = localDate().split("-").map(String::toInt)
    return Jdn(CivilDate(y, m, d))
}

val weekdays = "شنبه یکشنبه دوشنبه سه‌شنبه چهارشنبه پنجشنبه جمعه".split(" ")
val calendars = listOf(Calendar.SHAMSI, Calendar.GREGORIAN, Calendar.ISLAMIC)
var englishMonths by mutableStateOf(localStorage.getItem("englishMonths") == "true")
private val englishNames = "جنوری فبروری مارچ اپریل می جون جولای آگوست سپتامبر اکتبر نوامبر دسامبر".split(" ")
private val months = mapOf(
    Calendar.SHAMSI to "فروردین اردیبهشت خرداد تیر مرداد شهریور مهر آبان آذر دی بهمن اسفند",
    Calendar.GREGORIAN to "ژانویه فوریه مارس آوریل مه ژوئن ژوئیه اوت سپتامبر اکتبر نوامبر دسامبر",
    Calendar.ISLAMIC to "محرم صفر ربیع‌الاول ربیع‌الثانی جمادی‌الاول جمادی‌الثانی رجب شعبان رمضان شوال ذی‌القعده ذی‌الحجه",
).mapValues { it.value.split(" ") }

var numeral by mutableStateOf(if (localStorage.getItem("digits") == "false") Numeral.ARABIC else Numeral.PERSIAN)
fun Any.num() = numeral.format(toString())
fun AbstractDate.numeric() = "$year/$month/$dayOfMonth".num()
fun monthNames(calendar: Calendar) =
    if (calendar == Calendar.GREGORIAN && englishMonths) englishNames else months.getValue(calendar)

fun AbstractDate.monthName(): String {
    val calendar = when (this) {
        is CivilDate -> Calendar.GREGORIAN
        is IslamicDate -> Calendar.ISLAMIC
        else -> Calendar.SHAMSI
    }
    return monthNames(calendar)[month - 1]
}
fun Jdn.label(calendar: Calendar = Calendar.SHAMSI) = (this on calendar).let { "${it.dayOfMonth.num()} ${it.monthName()} ${it.year.num()}" }

enum class EventGroup(val title: String) {
    Holidays("تعطیلات رسمی ایران"),
    Other("سایر مناسبت‌های ایران"),
    Ancient("مناسبت‌های ایران باستان"),
    International("مناسبت‌های جهانی"),
    AfghanHolidays("رخصتی‌های افغانستان"),
    AfghanOther("سایر مناسبت‌های افغانستان"),
}

val iranEvents = setOf(EventGroup.Holidays, EventGroup.Other)
@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
internal fun localZone(): String = js("Intl.DateTimeFormat().resolvedOptions().timeZone")

internal val inIran by lazy { localZone() == "Asia/Tehran" }

internal val records by lazy {
    mapOf(
        Calendar.SHAMSI to persianEvents,
        Calendar.ISLAMIC to islamicEvents,
        Calendar.GREGORIAN to gregorianEvents,
    ).mapValues { (_, events) -> events.groupBy { it.month * 100 + it.day } }
}

internal fun CalendarRecord.forGroups(
    calendar: Calendar, groups: Set<EventGroup>, recurring: Boolean = false,
): CalendarRecord? {
    val always = metadata["alwaysDisplayed"] == true
    val includeWithHolidays = isHoliday || (!recurring && always)
    val enabled = when (source) {
        EventSource.Iran -> EventGroup.Other in groups ||
            (includeWithHolidays && EventGroup.Holidays in groups) ||
            (!recurring && calendar == Calendar.GREGORIAN && EventGroup.International in groups)
        EventSource.IranFormer -> EventGroup.Other in groups || (isHoliday && EventGroup.Holidays in groups)
        EventSource.Afghanistan -> EventGroup.AfghanOther in groups ||
            (includeWithHolidays && EventGroup.AfghanHolidays in groups)
        EventSource.AncientIran -> EventGroup.Ancient in groups
        EventSource.International -> EventGroup.International in groups
        EventSource.Nepal -> false
    }
    if (!enabled) return null
    val holiday = isHoliday && when (source) {
        EventSource.Iran -> EventGroup.Holidays in groups
        EventSource.Afghanistan -> EventGroup.AfghanHolidays in groups
        else -> true
    }
    if (!always && !holiday && calendar == Calendar.ISLAMIC && source == EventSource.Iran && !inIran) return null
    // The title describes the official holiday even when its highlighting is disabled.
    if (!isHoliday) return this
    val displayTitle = if (recurring) title else "تعطیلی رسمی به مناسبت $title"
    return CalendarRecord(displayTitle, source, holiday, month, day, metadata)
}

private data class EventYear(
    val calendar: Calendar,
    val year: Int,
    val groups: Set<EventGroup>,
    val digits: Numeral,
    val hijriOffset: Int,
    val ummAlQura: Boolean,
)

private val recurringYears = linkedMapOf<EventYear, Map<Int, List<CalendarRecord>>>()

internal fun Calendar.recurringEvents(year: Int, groups: Set<EventGroup>): Map<Int, List<CalendarRecord>> {
    val key = EventYear(this, year, groups, numeral, IslamicDate.islamicOffset, IslamicDate.useUmmAlQura)
    recurringYears[key]?.let { return it }
    // Keep nearby years for all three calendars without retaining the entire browsing history.
    if (recurringYears.size >= 12) recurringYears.remove(recurringYears.keys.first())
    return irregularRecurringEvents.mapNotNull { rule ->
        if (eventCalendar(rule) != this) return@mapNotNull null
        val source = EventSource.entries.firstOrNull { it.name == rule["type"] } ?: return@mapNotNull null
        val date = getDateInstance(rule, year, this) ?: return@mapNotNull null
        CalendarRecord(
            "${rule["title"]} (${year.num()})", source, rule["holiday"] == true, date.month, date.dayOfMonth, rule,
        ).forGroups(this, groups, recurring = true)
    }.groupBy { it.month * 100 + it.day }.also { recurringYears[key] = it }
}

fun Jdn.events(groups: Set<EventGroup>): List<CalendarRecord> {
    if (groups.isEmpty()) return emptyList()
    val year = toPersianDate().year
    return records.flatMap { (calendar, days) ->
        val date = this on calendar
        val key = date.month * 100 + date.dayOfMonth
        days[key].orEmpty().mapNotNull { it.forGroups(calendar, groups) } +
            calendar.recurringEvents(date.year, groups)[key].orEmpty()
    }.filter {
        val begin = it.metadata["beginningPersianYear"] as? Int ?: if (it.source == EventSource.Iran) 1358 else null
        val end = it.metadata["endingPersianYear"] as? Int
        (begin == null || year >= begin) && (end == null || year <= end)
    }.sortedWith(compareBy({ !it.isHoliday }, { it.source == EventSource.Afghanistan }))
}
