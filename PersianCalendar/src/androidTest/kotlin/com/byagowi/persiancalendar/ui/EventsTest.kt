package com.byagowi.persiancalendar.ui

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_HIJRI_OFFSET
import com.byagowi.persiancalendar.PREF_HIJRI_OFFSET_SET_DATE
import com.byagowi.persiancalendar.PREF_HOLIDAY_TYPES
import com.byagowi.persiancalendar.PREF_LOCAL_NUMERAL
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.calendarApp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.EventCache
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.eventsRepository
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.putJdn
import com.byagowi.persiancalendar.utils.readHijriOffset
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.calendar.PersianDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EventsTest {
    @Test
    fun hijriOffsetExpiresAfterThirtyDays() {
        val context = checkNotNull(ApplicationProvider.getApplicationContext<Context>())
        val preferences = context.getSharedPreferences("hijriOffsetTest", Context.MODE_PRIVATE)
        val start = Jdn(PersianDate(1403, 1, 1))
        preferences.edit {
            putString(PREF_HIJRI_OFFSET, "-2")
            putJdn(PREF_HIJRI_OFFSET_SET_DATE, start)
        }
        assertEquals(-2, preferences.readHijriOffset(start + 30))
        assertEquals(0, preferences.readHijriOffset(start + 31))
        preferences.edit { putString(PREF_HIJRI_OFFSET, "invalid") }
        assertEquals(0, preferences.readHijriOffset(start))
    }

    @Test
    fun searchUsesTheSelectedMonthOnlyForAnnualEvents() {
        val today = Jdn(PersianDate(1402, 12, 20))

        fun event(year: Int) =
            CalendarEvent.PersianCalendarEvent(
                "", false, PersianDate(year, 1, 1), null, emptyMap(),
            )
        assertEquals(Jdn(PersianDate(1403, 1, 1)), event(-1).searchDate(today, 0))
        assertEquals(Jdn(PersianDate(1403, 1, 1)), event(-1).searchDate(today, 1))
        assertEquals(Jdn(PersianDate(1404, 1, 1)), event(-1).searchDate(today, 2))
        assertEquals(Jdn(PersianDate(1400, 1, 1)), event(1400).searchDate(today, 2))
    }

    @Test
    fun islamicObservancesUseTheRepositoryCalendarSelection() {
        val event = CalendarEvent.IslamicCalendarEvent("", false, IslamicDate(1445, 1, 1), null, emptyMap())
        for (enabled in listOf(true, false)) {
            val repository = EventsRepository(language = Language.FA, islamicCalendarEnabled = enabled)
            with(repository) {
                assertEquals(enabled, listOf(event).filterEvents().isNotEmpty())
            }
        }
    }

    @Test
    fun eventCacheTracksCalendarVisibilityAndIgnoresUnrelatedRefreshes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val previous = IslamicDate.useUmmAlQura
        val previousOffset = IslamicDate.islamicOffset
        val result = runCatching {
            val cache = EventCache()
            val calendars = listOf(Calendar.SHAMSI)
            cache.refresh(context, Language.FA, Numeral.PERSIAN, calendars)
            val original = cache.repository
            cache.refresh(context, Language.FA, Numeral.PERSIAN, calendars + Calendar.GREGORIAN)
            assertSame(original, cache.repository)
            cache.refresh(context, Language.FA, Numeral.PERSIAN, calendars + Calendar.ISLAMIC)
            assertNotSame(original, cache.repository)
        }
        IslamicDate.useUmmAlQura = previous
        IslamicDate.islamicOffset = previousOffset
        result.getOrThrow()
    }

    @Test
    fun recurringEventYearsFollowDigitChanges() {
        val context = checkNotNull(ApplicationProvider.getApplicationContext<Context>())
        val preferences = context.preferences
        val language = preferences.getString(PREF_APP_LANGUAGE, null)
        val holidays = preferences.getStringSet(PREF_HOLIDAY_TYPES, null)
        val localNumeral = preferences.all[PREF_LOCAL_NUMERAL] as? Boolean

        fun reload() {
            context.appSettings.reloadPreferences(context)
            context.calendarApp.refreshEvents(context)
        }
        val result =
            runCatching {
                preferences.edit {
                    putString(PREF_APP_LANGUAGE, Language.FA.code)
                    putStringSet(PREF_HOLIDAY_TYPES, EventsRepository.iranDefault)
                }
                for (local in listOf(true, false)) {
                    preferences.edit { putBoolean(PREF_LOCAL_NUMERAL, local) }
                    reload()
                    val events =
                        context.eventsRepository.irregularCalendarEventsStore
                            .getEventsList<CalendarEvent.IslamicCalendarEvent>(1400, Calendar.ISLAMIC)
                    assertTrue(events.any { it.title.endsWith(if (local) "(۱۴۰۰)" else "(1400)") })
                }
            }
        preferences.edit {
            putString(PREF_APP_LANGUAGE, language)
            putStringSet(PREF_HOLIDAY_TYPES, holidays)
            if (localNumeral == null)
                remove(PREF_LOCAL_NUMERAL)
            else
                putBoolean(PREF_LOCAL_NUMERAL, localNumeral)
        }
        reload()
        result.getOrThrow()
    }

    @Test
    fun testIranDefaultEventsRepository() {
        val repository = EventsRepository(EventsRepository.iranDefault, Language.FA)
        assertEquals(false, IslamicDate.useUmmAlQura)

        (1..30)
            .map { IslamicDate(1400, 2, it) }
            .flatMap {
                repository.irregularCalendarEventsStore
                    .getEvents<CalendarEvent.IslamicCalendarEvent>(it)
            }.let {
                assertEquals(1, it.size)
                assertEquals(true, it[0].isHoliday)
            }

        repository.irregularCalendarEventsStore
            .getEventsList<CalendarEvent.PersianCalendarEvent>(
                1400, Calendar.SHAMSI,
            ).let { assertEquals(0, it.size) }
    }

    @Test
    fun irregularObservanceRemainsVisibleWhenIranianHolidaysAreOff() {
        val repository = EventsRepository(setOf(EventsRepository.IRAN_OTHERS_KEY), Language.FA)
        val events =
            repository.irregularCalendarEventsStore
                .getEventsList<CalendarEvent.IslamicCalendarEvent>(1400, Calendar.ISLAMIC)
        val observance = events.single { it.date.month == 2 && "امام رضا" in it.title }
        assertEquals(false, observance.isHoliday)
    }

    @Test
    fun testAncientIranEventsRepository() {
        val repository = EventsRepository(setOf(EventsRepository.IRAN_ANCIENT_KEY), Language.FA)
        assertEquals(false, IslamicDate.useUmmAlQura)

        assertEquals(
            0,
            (1..30)
                .map { IslamicDate(1400, 2, it) }
                .flatMap {
                    repository.irregularCalendarEventsStore
                        .getEvents<CalendarEvent.IslamicCalendarEvent>(it)
                }.size,
        )

        assertEquals(
            1,
            repository.irregularCalendarEventsStore
                .getEventsList<CalendarEvent.PersianCalendarEvent>(
                    1400, Calendar.SHAMSI,
                ).size,
        )

        assertEquals(
            1,
            repository
                .getEvents(
                    Jdn(PersianDate(1400, 12, 24)),
                    DeviceCalendarEventsStore.empty(),
                ).size,
        )
        assertEquals(
            1,
            repository
                .getEvents(
                    Jdn(PersianDate(1400, 12, 14)),
                    DeviceCalendarEventsStore.empty(),
                ).size,
        )
    }

    @Test
    fun testCalculateWorkDays() {
        val repository = EventsRepository(EventsRepository.iranDefault, Language.FA)
        assertEquals(
            35,
            repository.calculateWorkDays(
                Jdn(PersianDate(1402, 6, 10)),
                Jdn(PersianDate(1402, 7, 25)),
                Language.FA.defaultWeekEnds,
            ),
        )
    }

    @Test
    fun testInternationEventsRepository() {
        val repository = EventsRepository(setOf(EventsRepository.INTERNATIONAL_KEY), Language.UR)
        assertEquals(true, IslamicDate.useUmmAlQura)
        repository.irregularCalendarEventsStore
            .getEventsList<CalendarEvent.GregorianCalendarEvent>(2021, Calendar.GREGORIAN)
            .let {
                assertEquals(4, it.size)
                assertEquals(false, it[0].isHoliday)
                assertEquals(false, it[1].isHoliday)
            }
    }

    @Test
    fun testAfghanistanDefaultRepository() {
        val repository = EventsRepository(EventsRepository.afghanistanDefault, Language.FA)
        assertEquals(true, IslamicDate.useUmmAlQura)

        (1..31)
            .map { IslamicDate(1400, 2, it) }
            .flatMap {
                repository.irregularCalendarEventsStore.getEvents<CalendarEvent.IslamicCalendarEvent>(it)
            }.let { assertEquals(0, it.size) }
    }
}
