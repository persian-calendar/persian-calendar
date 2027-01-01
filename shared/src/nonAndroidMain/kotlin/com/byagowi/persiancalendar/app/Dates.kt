package com.byagowi.persiancalendar.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.EventKeys
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.eventDayKey
import com.byagowi.persiancalendar.entities.eventsByDay
import com.byagowi.persiancalendar.entities.forEachRecurringEvent
import com.byagowi.persiancalendar.entities.indexByDay
import com.byagowi.persiancalendar.entities.isHolidayFor
import com.byagowi.persiancalendar.entities.occursInPersianYear
import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.aban
import com.byagowi.persiancalendar.shared.generated.resources.afghan_holidays
import com.byagowi.persiancalendar.shared.generated.resources.afghan_other
import com.byagowi.persiancalendar.shared.generated.resources.ancient
import com.byagowi.persiancalendar.shared.generated.resources.app_name
import com.byagowi.persiancalendar.shared.generated.resources.april
import com.byagowi.persiancalendar.shared.generated.resources.august
import com.byagowi.persiancalendar.shared.generated.resources.azar
import com.byagowi.persiancalendar.shared.generated.resources.bahman
import com.byagowi.persiancalendar.shared.generated.resources.december
import com.byagowi.persiancalendar.shared.generated.resources.dey
import com.byagowi.persiancalendar.shared.generated.resources.dhu_al_hijjah
import com.byagowi.persiancalendar.shared.generated.resources.dhu_al_qidah
import com.byagowi.persiancalendar.shared.generated.resources.esfand
import com.byagowi.persiancalendar.shared.generated.resources.farvardin
import com.byagowi.persiancalendar.shared.generated.resources.february
import com.byagowi.persiancalendar.shared.generated.resources.friday
import com.byagowi.persiancalendar.shared.generated.resources.friday_short
import com.byagowi.persiancalendar.shared.generated.resources.holiday_title
import com.byagowi.persiancalendar.shared.generated.resources.international
import com.byagowi.persiancalendar.shared.generated.resources.iran_holidays
import com.byagowi.persiancalendar.shared.generated.resources.iran_other
import com.byagowi.persiancalendar.shared.generated.resources.january
import com.byagowi.persiancalendar.shared.generated.resources.july
import com.byagowi.persiancalendar.shared.generated.resources.jumada_al_awwal
import com.byagowi.persiancalendar.shared.generated.resources.jumada_al_thani
import com.byagowi.persiancalendar.shared.generated.resources.june
import com.byagowi.persiancalendar.shared.generated.resources.khordad
import com.byagowi.persiancalendar.shared.generated.resources.march
import com.byagowi.persiancalendar.shared.generated.resources.may
import com.byagowi.persiancalendar.shared.generated.resources.mehr
import com.byagowi.persiancalendar.shared.generated.resources.monday
import com.byagowi.persiancalendar.shared.generated.resources.monday_short
import com.byagowi.persiancalendar.shared.generated.resources.month_variants
import com.byagowi.persiancalendar.shared.generated.resources.mordad
import com.byagowi.persiancalendar.shared.generated.resources.muharram
import com.byagowi.persiancalendar.shared.generated.resources.november
import com.byagowi.persiancalendar.shared.generated.resources.october
import com.byagowi.persiancalendar.shared.generated.resources.ordibehesht
import com.byagowi.persiancalendar.shared.generated.resources.rabi_alawwal
import com.byagowi.persiancalendar.shared.generated.resources.rabi_althani
import com.byagowi.persiancalendar.shared.generated.resources.rajab
import com.byagowi.persiancalendar.shared.generated.resources.ramadan
import com.byagowi.persiancalendar.shared.generated.resources.safar
import com.byagowi.persiancalendar.shared.generated.resources.saturday
import com.byagowi.persiancalendar.shared.generated.resources.saturday_short
import com.byagowi.persiancalendar.shared.generated.resources.september
import com.byagowi.persiancalendar.shared.generated.resources.shabaan
import com.byagowi.persiancalendar.shared.generated.resources.shahrivar
import com.byagowi.persiancalendar.shared.generated.resources.shawwal
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_off
import com.byagowi.persiancalendar.shared.generated.resources.spaced_comma
import com.byagowi.persiancalendar.shared.generated.resources.sunday
import com.byagowi.persiancalendar.shared.generated.resources.sunday_short
import com.byagowi.persiancalendar.shared.generated.resources.thursday
import com.byagowi.persiancalendar.shared.generated.resources.thursday_short
import com.byagowi.persiancalendar.shared.generated.resources.tir
import com.byagowi.persiancalendar.shared.generated.resources.tuesday
import com.byagowi.persiancalendar.shared.generated.resources.tuesday_short
import com.byagowi.persiancalendar.shared.generated.resources.wednesday
import com.byagowi.persiancalendar.shared.generated.resources.wednesday_short
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.IslamicDate
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

fun today(): Jdn {
    val (y, m, d) = localDate().split("-").map(String::toInt)
    return Jdn(CivilDate(y, m, d))
}

val calendars = listOf(Calendar.SHAMSI, Calendar.GREGORIAN, Calendar.ISLAMIC)
var englishMonths by mutableStateOf(getItem("englishMonths") == "true")

private class DateNames(
    val weekdays: List<String>,
    val shortWeekdays: List<String>,
    val months: Map<Calendar, List<String>>,
    val variants: List<String>?,
    val spacedComma: String,
    val shiftOff: String,
    val holidayTitle: String,
)

private lateinit var names: DateNames
val weekdays get() = names.weekdays
internal val shortWeekdays get() = names.shortWeekdays
internal val spacedComma get() = names.spacedComma
internal val shiftOff get() = names.shiftOff
internal val holidayTitle get() = names.holidayTitle

internal suspend fun loadDateNames(environment: ResourceEnvironment, language: String) {
    val title = getString(environment, Res.string.app_name)
    val weekdays =
        listOf(
            Res.string.saturday, Res.string.sunday, Res.string.monday, Res.string.tuesday,
            Res.string.wednesday, Res.string.thursday, Res.string.friday,
        ).map { getString(environment, it) }
    val shortWeekdays =
        listOf(
            Res.string.saturday_short, Res.string.sunday_short, Res.string.monday_short, Res.string.tuesday_short,
            Res.string.wednesday_short, Res.string.thursday_short, Res.string.friday_short,
        ).map { getString(environment, it) }
    val months =
        mapOf(
            Calendar.SHAMSI to
                listOf(
                    Res.string.farvardin, Res.string.ordibehesht, Res.string.khordad, Res.string.tir,
                    Res.string.mordad, Res.string.shahrivar, Res.string.mehr, Res.string.aban,
                    Res.string.azar, Res.string.dey, Res.string.bahman, Res.string.esfand,
                ),
            Calendar.ISLAMIC to
                listOf(
                    Res.string.muharram, Res.string.safar, Res.string.rabi_alawwal, Res.string.rabi_althani,
                    Res.string.jumada_al_awwal, Res.string.jumada_al_thani, Res.string.rajab, Res.string.shabaan,
                    Res.string.ramadan, Res.string.shawwal, Res.string.dhu_al_qidah, Res.string.dhu_al_hijjah,
                ),
            Calendar.GREGORIAN to
                listOf(
                    Res.string.january, Res.string.february, Res.string.march, Res.string.april,
                    Res.string.may, Res.string.june, Res.string.july, Res.string.august,
                    Res.string.september, Res.string.october, Res.string.november, Res.string.december,
                ),
        ).mapValues { (_, names) -> names.map { getString(environment, it) } }
    val loaded =
        DateNames(
            weekdays, shortWeekdays, months,
            if (language == "fa") getString(environment, Res.string.month_variants).split(" ") else null,
            getString(environment, Res.string.spaced_comma),
            getString(environment, Res.string.shift_work_off),
            getString(environment, Res.string.holiday_title),
        )
    currentCoroutineContext().ensureActive()
    names = loaded
    setTitle(title)
}

var numeral by mutableStateOf(if (getItem("digits") == "false") Numeral.ARABIC else Numeral.PERSIAN)

fun Any.num() = numeral.format(toString())

fun AbstractDate.numeric() = "$year/$month/$dayOfMonth".num()

fun monthNames(calendar: Calendar): List<String> {
    if (calendar == Calendar.GREGORIAN && englishMonths) names.variants?.let { return it }
    return names.months.getValue(calendar)
}

fun AbstractDate.monthName(): String {
    val calendar =
        when (this) {
            is CivilDate -> Calendar.GREGORIAN
            is IslamicDate -> Calendar.ISLAMIC
            else -> Calendar.SHAMSI
        }
    return monthNames(calendar)[month - 1]
}

fun Jdn.label(calendar: Calendar = Calendar.SHAMSI) = (this on calendar).let { "${it.dayOfMonth.num()} ${it.monthName()} ${it.year.num()}" }

enum class EventGroup(val title: StringResource, val key: String) {
    Holidays(Res.string.iran_holidays, EventKeys.IRAN_HOLIDAYS_KEY),
    Other(Res.string.iran_other, EventKeys.IRAN_OTHERS_KEY),
    Ancient(Res.string.ancient, EventKeys.IRAN_ANCIENT_KEY),
    International(Res.string.international, EventKeys.INTERNATIONAL_KEY),
    AfghanHolidays(Res.string.afghan_holidays, EventKeys.AFGHANISTAN_HOLIDAYS_KEY),
    AfghanOther(Res.string.afghan_other, EventKeys.AFGHANISTAN_OTHERS_KEY),
}

val iranEvents = setOf(EventGroup.Holidays, EventGroup.Other)

internal val inIran by lazy { localZone() == "Asia/Tehran" }

internal fun CalendarRecord.forGroups(
    calendar: Calendar, groups: Set<EventGroup>, recurringYear: Int? = null,
): CalendarRecord? {
    val recurring = recurringYear != null
    val always = metadata["alwaysDisplayed"] == true
    val includeWithHolidays = isHoliday || (!recurring && always)
    val enabled =
        when (source) {
            EventSource.Iran -> {
                EventGroup.Other in groups ||
                    (includeWithHolidays && EventGroup.Holidays in groups) ||
                    (!recurring && calendar == Calendar.GREGORIAN && EventGroup.International in groups)
            }
            EventSource.IranFormer -> {
                EventGroup.Other in groups || (isHoliday && EventGroup.Holidays in groups)
            }
            EventSource.Afghanistan -> {
                EventGroup.AfghanOther in groups ||
                    (includeWithHolidays && EventGroup.AfghanHolidays in groups)
            }
            EventSource.AncientIran -> {
                EventGroup.Ancient in groups
            }
            EventSource.International -> {
                EventGroup.International in groups
            }
            EventSource.Nepal -> {
                false
            }
        }
    if (!enabled) return null
    val holiday =
        isHolidayFor(
            iranHolidays = EventGroup.Holidays in groups,
            afghanistanHolidays = EventGroup.AfghanHolidays in groups,
        )
    if (!always && !holiday && calendar == Calendar.ISLAMIC && source == EventSource.Iran && !inIran) return null
    // The title describes the official holiday even when its highlighting is disabled.
    if (!isHoliday && !recurring) return this
    val displayTitle = if (recurringYear != null) "$title (${recurringYear.num()})" else holidayTitle.replace("%1\$s", title)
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
    return buildList<CalendarRecord> {
        forEachRecurringEvent(year) { record, _ ->
            record.forGroups(this@recurringEvents, groups, year)?.let(::add)
        }
    }.indexByDay().also { recurringYears[key] = it }
}

fun Jdn.events(groups: Set<EventGroup>): List<CalendarRecord> {
    if (groups.isEmpty()) return emptyList()
    val year = toPersianDate().year
    return eventsByDay
        .flatMap { (calendar, days) ->
            val date = this on calendar
            val key = date.eventDayKey
            days[key].orEmpty().mapNotNull { it.forGroups(calendar, groups) } +
                calendar.recurringEvents(date.year, groups)[key].orEmpty()
        }.filter { it.source.occursInPersianYear(year, it.metadata) }
        .sortedWith(compareBy({ !it.isHoliday }, { it.source == EventSource.Afghanistan }))
}
