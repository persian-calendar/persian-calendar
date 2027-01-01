package com.byagowi.persiancalendar.ui

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.byagowi.persiancalendar.PREF_CALENDARS_IDS_AS_HOLIDAY
import com.byagowi.persiancalendar.PREF_CALENDARS_IDS_TO_EXCLUDE
import com.byagowi.persiancalendar.PREF_SHOW_DEVICE_CALENDAR_EVENTS
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.DeviceEventInterval
import com.byagowi.persiancalendar.entities.EventsRepository
import com.byagowi.persiancalendar.entities.GregorianCalendarEventsStore
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.utils.AddEventData
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.calendarInstancesUri
import com.byagowi.persiancalendar.utils.parseCalendarIds
import com.byagowi.persiancalendar.utils.readDeviceCalendarSettings
import com.byagowi.persiancalendar.utils.withOccurrence
import io.github.persiancalendar.calendar.CivilDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.TimeZone

@RunWith(AndroidJUnit4::class)
class DeviceEventsTest {
    @Test
    fun disablingDeviceEventsHidesFiltersWithoutErasingThem() {
        val context = checkNotNull(ApplicationProvider.getApplicationContext<Context>())
        val preferences = context.getSharedPreferences("deviceCalendarTest", Context.MODE_PRIVATE)
        preferences.edit {
            putBoolean(PREF_SHOW_DEVICE_CALENDAR_EVENTS, false)
            putString(PREF_CALENDARS_IDS_TO_EXCLUDE, "1,2")
            putString(PREF_CALENDARS_IDS_AS_HOLIDAY, "3")
        }
        val disabled = preferences.readDeviceCalendarSettings()
        assertTrue(!disabled.enabled && disabled.excludedIds.isEmpty() && disabled.holidayIds.isEmpty())

        preferences.edit { putBoolean(PREF_SHOW_DEVICE_CALENDAR_EVENTS, true) }
        val enabled = preferences.readDeviceCalendarSettings()
        assertTrue(enabled.enabled)
        assertEquals(setOf(1L, 2L), enabled.excludedIds)
        assertEquals(setOf(3L), enabled.holidayIds)
    }

    @Test
    fun calendarIdsIgnoreDuplicatesAndInvalidEntries() {
        assertEquals(emptySet<Long>(), null.parseCalendarIds())
        assertEquals(setOf(4L, 5000000000L), "4,,bad,4,5000000000,".parseCalendarIds())
    }

    @Test
    fun instanceQueryIncludesOneDayOnEachSide() {
        val uri = calendarInstancesUri(0L, 86_400_000L)
        assertEquals("${CalendarContract.Instances.CONTENT_URI}/-86400000/172800000", uri.toString())
    }

    @Test
    fun allDayInsertSpansOneUtcDate() {
        val intent = AddEventData.fromJdn(Jdn(CivilDate(2024, 2, 29)), Calendar.SHAMSI, CalendarText()).asIntent()
        assertTrue(intent.getBooleanExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, false))
        assertEquals(1709164800000L, intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, 0))
        assertEquals(1709251200000L, intent.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, 0))
    }

    @Test
    fun deviceOccurrencesAndAnnualEventsRemainSeparate() {
        val repository = EventsRepository(emptySet(), Language.FA)
        val utc = TimeZone.getTimeZone("UTC")
        val occurrence =
            CalendarEvent.DeviceCalendarEvent(
                title = "Occurrence", isHoliday = false, source = null, id = 42, description = "",
                interval =
                    DeviceEventInterval(
                        DeviceEventInterval.startOfDay(CivilDate(2026, 10, 12), utc).timeInMillis,
                        DeviceEventInterval.startOfDay(CivilDate(2026, 10, 15), utc).timeInMillis,
                        true, TimeZone.getTimeZone("America/Los_Angeles"),
                    ),
                color = "", time = null,
            )
        val intent = Intent().withOccurrence(occurrence)
        assertEquals(
            occurrence.interval.beginMillis,
            intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, -1),
        )
        assertEquals(
            occurrence.interval.endMillis,
            intent.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, -1),
        )

        val deviceEvents = DeviceCalendarEventsStore(listOf(occurrence))
        (12..14).forEach { day ->
            assertSame(
                occurrence,
                repository.getEvents(Jdn(CivilDate(2026, 10, day)), deviceEvents).single(),
            )
        }
        assertTrue(repository.getEvents(Jdn(CivilDate(2026, 10, 15)), deviceEvents).isEmpty())
        val annual =
            CalendarEvent.GregorianCalendarEvent(
                "Annual", false, CivilDate(-1, 10, 12), null, emptyMap(),
            )
        val builtIns = GregorianCalendarEventsStore(listOf(annual))
        listOf(2026, 2027).forEach { year ->
            val events =
                builtIns.getEvents(
                    CivilDate(year, 10, 12), repository.irregularCalendarEventsStore, deviceEvents,
                )
            assertTrue(events.any { it === annual })
            assertEquals(
                if (year == 2026) 1 else 0,
                events.count { it is CalendarEvent.DeviceCalendarEvent },
            )
        }
    }
}
