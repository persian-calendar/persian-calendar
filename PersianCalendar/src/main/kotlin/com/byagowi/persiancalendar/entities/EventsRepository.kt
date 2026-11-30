package com.byagowi.persiancalendar.entities

import android.content.SharedPreferences
import android.content.res.Resources
import androidx.annotation.VisibleForTesting
import com.byagowi.persiancalendar.AFGHANISTAN_TIMEZONE_ID
import com.byagowi.persiancalendar.IRAN_TIMEZONE_ID
import com.byagowi.persiancalendar.PREF_HOLIDAY_TYPES
import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.generated.gregorianEvents
import com.byagowi.persiancalendar.generated.islamicEvents
import com.byagowi.persiancalendar.generated.nepaliEvents
import com.byagowi.persiancalendar.generated.persianEvents
import com.byagowi.persiancalendar.global.enabledCalendars
import com.byagowi.persiancalendar.global.weekEnds
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.utils.calendar
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.calendar.NepaliDate
import io.github.persiancalendar.calendar.PersianDate
import java.util.TimeZone

class EventsRepository(
    enabledTypes: Set<String> = emptySet(),
    private val language: Language,
    // TODO: Make this not null and pass resources everywhere to the constructor
    resources: Resources? = null,
) {
    constructor(
        preferences: SharedPreferences, language: Language,
        enabledTypes: Set<String> = getEnabledTypes(preferences, language),
        resources: Resources? = null,
    ) : this(enabledTypes, language, resources)

    val afghanistanHolidays = AFGHANISTAN_HOLIDAYS_KEY in enabledTypes
    val afghanistanOthers = AFGHANISTAN_OTHERS_KEY in enabledTypes
    val iranHolidays = IRAN_HOLIDAYS_KEY in enabledTypes
    val iranAncient = IRAN_ANCIENT_KEY in enabledTypes
    val iranOthers = IRAN_OTHERS_KEY in enabledTypes || /*legacy*/ "iran_islamic" in enabledTypes
    val nepalHolidays = NEPAL_HOLIDAYS_KEY in enabledTypes
    val nepalOthers = NEPAL_OTHERS_KEY in enabledTypes
    val international = INTERNATIONAL_KEY in enabledTypes
    val isEmpty = enabledTypes.isEmpty()
    val onlyIranHolidaysIsEnabled = enabledTypes.size == 1 && iranHolidays
    val onlyAfghanistanHolidaysIsEnabled = enabledTypes.size == 1 && afghanistanHolidays

    private fun skipEvent(record: CalendarRecord, calendar: Calendar): Boolean {
        return when (record.source) {
            EventSource.Iran if iranHolidays && record.metadata[ALWAYS_DISPLAYED] == true -> false
            EventSource.Iran if record.isHoliday && iranHolidays -> false
            EventSource.Iran if iranOthers -> false
            EventSource.IranFormer if record.isHoliday && iranHolidays -> false
            EventSource.IranFormer if iranOthers -> false
            EventSource.Afghanistan if afghanistanHolidays && record.metadata[ALWAYS_DISPLAYED] == true -> false
            EventSource.Afghanistan if record.isHoliday && afghanistanHolidays -> false
            EventSource.Afghanistan if afghanistanOthers -> false
            EventSource.Nepal if record.isHoliday && nepalHolidays -> false
            EventSource.Nepal if nepalOthers -> false
            EventSource.AncientIran if iranAncient -> false
            EventSource.International if international -> false
            // Enable Iranian events of Gregorian calendar even if itself isn't enabled
            EventSource.Iran if international && calendar == Calendar.GREGORIAN -> false
            else -> true
        }
    }

    // Don't mark holidays as holiday if holiday isn't enabled explicitly
    internal fun determineIsHoliday(source: EventSource?, holiday: Boolean) = when (source) {
        EventSource.Iran if !iranHolidays -> false
        EventSource.Afghanistan if !afghanistanHolidays -> false
        else -> holiday
    }

    init {
        // It is vital to configure calendar before loading of the events
        IslamicDate.useUmmAlQura =
            !(iranHolidays || iranOthers) && (afghanistanHolidays || language.mightPreferUmmAlquraIslamicCalendar)
    }

    @VisibleForTesting
    val irregularCalendarEventsStore = IrregularCalendarEventsStore(this)
    private val persianCalendarEvents = PersianCalendarEventsStore(
        createEventsList(persianEvents, Calendar.SHAMSI, resources),
    )
    private val islamicCalendarEvents = IslamicCalendarEventsStore(
        createEventsList(islamicEvents, Calendar.ISLAMIC, resources),
    )
    private val gregorianCalendarEvents = GregorianCalendarEventsStore(
        createEventsList(gregorianEvents, Calendar.GREGORIAN, resources),
    )
    private val nepaliCalendarEvents = NepaliCalendarEventsStore(
        createEventsList(nepaliEvents, Calendar.NEPALI, resources),
    )

    fun getEvents(jdn: Jdn, deviceEvents: DeviceCalendarEventsStore): List<CalendarEvent<*>> {
        val persianDate = jdn.toPersianDate()
        return listOf(
            persianCalendarEvents.getEvents(persianDate, irregularCalendarEventsStore),
            islamicCalendarEvents.getEvents(jdn.toIslamicDate(), irregularCalendarEventsStore),
            nepaliCalendarEvents.getEvents(jdn.toNepaliDate(), irregularCalendarEventsStore),
            gregorianCalendarEvents.getEvents(
                jdn.toCivilDate(),
                irregularCalendarEventsStore,
                deviceEvents,
            ),
        ).flatten().filterEvents().filter {
            val begin = (it.metadata[BEGINNING_PERSIAN_YEAR] as? Int).let { begin ->
                if (begin == null && it.source == EventSource.Iran) 1358 else begin
            }
            val end = it.metadata[ENDING_PERSIAN_YEAR] as? Int
            when {
                begin != null && end != null -> persianDate.year in begin..end
                begin != null -> persianDate.year >= begin
                end != null -> persianDate.year <= end
                else -> true
            }
        }.let {
            val isAfghanistan = language.isAfghanistanExclusive
            val noPriority = !isAfghanistan && !language.isIranExclusive
            it.sortedBy {
                val priority =
                    (isAfghanistan xor (it.source != EventSource.Afghanistan)) || noPriority
                when {
                    it.isHoliday -> if (priority) 0L else 1L
                    it !is CalendarEvent.DeviceCalendarEvent -> if (priority) 2L else 3L
                    else -> it.start.timeInMillis
                }
            }
        }
    }

    fun List<CalendarEvent<*>>.filterEvents(): List<CalendarEvent<*>> {
        val timeZone = TimeZone.getDefault()?.id
        return this.filter {
            when {
                it.metadata[ALWAYS_DISPLAYED] == true -> true
                !it.isHoliday && timeZone != IRAN_TIMEZONE_ID && it.source == EventSource.Iran && it.date.calendar == Calendar.ISLAMIC -> false
                it.isHoliday || it.date.calendar in enabledCalendars || it.date.calendar != Calendar.ISLAMIC -> true
                else -> false
            }
        }
    }

    fun getEnabledEvents(jdn: Jdn): List<CalendarEvent<*>> {
        return (listOf(
            persianCalendarEvents,
            islamicCalendarEvents,
            nepaliCalendarEvents,
            gregorianCalendarEvents,
        ).flatMap { it.getAllEvents() } + listOf(
            jdn.toPersianDate(),
            jdn.toCivilDate(),
            jdn.toIslamicDate(),
            jdn.toNepaliDate(),
        ).flatMap {
            val store = irregularCalendarEventsStore
            val thisYear = store.getEventsList<CalendarEvent<*>>(it.year, it.calendar)
                .filter { event -> event.date.month >= it.month }
            val nextYear = store.getEventsList<CalendarEvent<*>>(it.year + 1, it.calendar)
                .filter { event -> event.date.month < it.month }
            thisYear + nextYear
        }).filterEvents()
    }

    private inline fun <reified T : CalendarEvent<out AbstractDate>> createEventsList(
        events: List<CalendarRecord>, calendar: Calendar, resources: Resources?,
    ): List<T> = events.mapNotNull { record ->
        if (skipEvent(record, calendar)) return@mapNotNull null
        val isHoliday = determineIsHoliday(record.source, record.isHoliday)
        val originalTitle = record.title
        val title = when {
            !record.isHoliday -> originalTitle
            record.source == EventSource.Iran && language.isPersian -> "تعطیلی رسمی به مناسبت $originalTitle"
            record.source == EventSource.Afghanistan && language.isDari -> "رخصتی به مناسبت $originalTitle"
            else -> resources?.getString(R.string.holiday_title, originalTitle) ?: originalTitle
        }
        val metadata = record.metadata + (ORIGINAL_TITLE to originalTitle)
        val source = record.source
        (when (calendar) {
            Calendar.SHAMSI -> {
                val date = PersianDate(EVERY_YEAR, record.month, record.day)
                CalendarEvent.PersianCalendarEvent(title, isHoliday, date, source, metadata)
            }

            Calendar.GREGORIAN -> {
                val date = CivilDate(EVERY_YEAR, record.month, record.day)
                CalendarEvent.GregorianCalendarEvent(title, isHoliday, date, source, metadata)
            }

            Calendar.ISLAMIC -> {
                val date = IslamicDate(EVERY_YEAR, record.month, record.day)
                CalendarEvent.IslamicCalendarEvent(title, isHoliday, date, source, metadata)
            }

            Calendar.NEPALI -> {
                val date = NepaliDate(EVERY_YEAR, record.month, record.day)
                CalendarEvent.NepaliCalendarEvent(title, isHoliday, date, source, metadata)
            }
        } as? T).debugAssertNotNull
    }

    fun calculateWorkDays(fromJdn: Jdn, toJdn: Jdn): Int {
        val emptyDeviceCalendar = DeviceCalendarEventsStore.empty()
        return (fromJdn + 1..toJdn).count {
            it.weekDay !in weekEnds && getEvents(
                it,
                emptyDeviceCalendar,
            ).none(CalendarEvent<*>::isHoliday)
        }
    }

    companion object {
        const val IRAN_HOLIDAYS_KEY = "iran_holidays"
        const val IRAN_OTHERS_KEY = "iran_others"
        const val AFGHANISTAN_HOLIDAYS_KEY = "afghanistan_holidays"
        const val AFGHANISTAN_OTHERS_KEY = "afghanistan_others"
        const val NEPAL_HOLIDAYS_KEY = "nepal_holidays"
        const val NEPAL_OTHERS_KEY = "nepal_others"
        const val IRAN_ANCIENT_KEY = "iran_ancient"
        const val INTERNATIONAL_KEY = "international"
        val iranDefault = setOf(IRAN_HOLIDAYS_KEY)
        val afghanistanDefault = setOf(AFGHANISTAN_HOLIDAYS_KEY)
        val nepalDefault = setOf(NEPAL_HOLIDAYS_KEY)

        // This isn't that good approach maybe but is what we used on the project
        const val EVERY_YEAR = -1

        const val ORIGINAL_TITLE = "originalTitle"
        const val ALWAYS_DISPLAYED = "alwaysDisplayed"
        const val EVENT_ALIAS = "alias"
        const val BEGINNING_PERSIAN_YEAR = "beginningPersianYear"
        const val ENDING_PERSIAN_YEAR = "endingPersianYear"

        fun getEnabledTypes(preferences: SharedPreferences, language: Language): Set<String> {
            return preferences.getStringSet(PREF_HOLIDAY_TYPES, null) ?: when {
                language.isIranExclusive && TimeZone.getDefault()?.id == IRAN_TIMEZONE_ID -> iranDefault
                language.isAfghanistanExclusive && TimeZone.getDefault()?.id == AFGHANISTAN_TIMEZONE_ID -> afghanistanDefault
                else -> emptySet()
            }
        }

        fun keyFromDetails(source: EventSource?, isHoliday: Boolean): String? {
            return when (source) {
                null -> null
                EventSource.AncientIran -> IRAN_ANCIENT_KEY
                EventSource.International -> INTERNATIONAL_KEY
                EventSource.Iran, EventSource.IranFormer -> if (isHoliday) IRAN_HOLIDAYS_KEY else IRAN_OTHERS_KEY
                EventSource.Nepal -> if (isHoliday) NEPAL_HOLIDAYS_KEY else NEPAL_OTHERS_KEY
                EventSource.Afghanistan -> if (isHoliday) AFGHANISTAN_HOLIDAYS_KEY else AFGHANISTAN_OTHERS_KEY
            }
        }

        fun empty() = EventsRepository(emptySet(), Language.entries[0])
    }
}
