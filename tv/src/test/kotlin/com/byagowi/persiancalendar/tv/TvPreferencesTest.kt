package com.byagowi.persiancalendar.tv

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.pm.ProviderInfo
import android.provider.CalendarContract
import androidx.core.content.edit
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.generated.citiesStore
import io.github.persiancalendar.praytimes.CalculationMethod
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 35])
class TvPreferencesTest {
    private val app get() = RuntimeEnvironment.getApplication()

    private fun state() = TvState(localizedContext(app))

    @Test
    fun nestedNavigationSurvivesRecreationAndRailSelectionClearsHistory() {
        val state = state()
        state.select(Destination.Compass)
        state.goTo(Destination.Map)
        state.goTo(Destination.Settings)
        val restored = TvState(app, state.path.map { it.name }.toTypedArray())
        assertTrue(restored.returnToSource())
        assertEquals(Destination.Map, restored.destination)
        assertTrue(restored.returnToSource())
        assertEquals(Destination.Compass, restored.destination)
        assertFalse(restored.returnToSource())
        state.select(Destination.Calendar)
        assertFalse(state.returnToSource())
    }

    @Test
    fun manualLocationInvalidatesPendingFixAndPreservesDeviceZone() {
        val state = state()
        state.locating = true
        state.setLocation(validCoordinates(31.3, 48.7), null)
        assertFalse(state.locating)
        assertFalse(state.prefs.contains("zone"))
        state.setLocation(state.coordinates, null, TimeZone.getTimeZone("Asia/Kabul"))
        state.setLocation(validCoordinates(34.5, 69.2), null)
        assertEquals("Asia/Kabul", state().zone.id)
    }

    @Test
    fun manualSettingsAndCitySurviveANewState() {
        val city = citiesStore.getValue("TEHRAN")
        state().apply {
            prefs.edit { putString("language", "fa") }
            setAppearance(false)
            setCalendars(Calendar.GREGORIAN, WeekDay.MONDAY, holidays = false)
            setLocation(city.coordinates, city.key, TimeZone.getTimeZone("Asia/Tehran"))
            setPrayers(CalculationMethod.MWL, schoolHanafi = true)
        }
        state().apply {
            assertTrue(persian)
            assertFalse(dark)
            assertFalse(showHolidays)
            assertEquals(Calendar.GREGORIAN, calendar)
            assertEquals(WeekDay.MONDAY, weekStart)
            assertEquals(city.fa, this.city)
            assertEquals(city.coordinates, coordinates)
            assertEquals("Asia/Tehran", zone.id)
            assertEquals(CalculationMethod.MWL, prayers.method)
            assertTrue(prayers.hanafi)
            assertEquals("۱۲۳", format(123))
        }
    }

    @Test
    fun deviceEventsRequireProviderPermissionAndOptIn() {
        val state = state()
        assertFalse(state.hasProvider)
        shadowOf(app.packageManager).addOrUpdateProvider(
            ProviderInfo().apply {
                name = "TestCalendar"
                packageName = app.packageName
                authority = CalendarContract.AUTHORITY
                exported = true
            }
        )
        assertTrue(state.hasProvider)
        shadowOf(app).denyPermissions(Manifest.permission.READ_CALENDAR)
        state.enableDeviceEvents(true)
        assertFalse(state.deviceEvents)
        state.enableDeviceEvents(false)
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)
        state.refresh()
        assertFalse(state.deviceEvents)
        state.enableDeviceEvents(true)
        assertTrue(state.deviceEvents)
        shadowOf(app).denyPermissions(Manifest.permission.READ_CALENDAR)
        state.refresh()
        assertFalse(state.deviceEvents)
    }

    @Test
    fun disabledAlertsSkipLocationAndPrayerSettings() {
        app.tvPrefs.edit {
            putInt("city", 1)
            putInt("method", 1)
        }
        assertTrue(schedulePrayerAlerts(app))
    }

    @Test
    fun resumingDuringAnInexactAlarmDelayDeliversOnlyOnce() {
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        val manager = app.getSystemService(NotificationManager::class.java)!!
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(manager).setNotificationsEnabled(true)
        val state = state()
        state.prefs.edit { putStringSet(PRAYER_ALERTS, setOf(Prayer.Fajr.name)) }
        val city = citiesStore.getValue("TEHRAN")
        state.setLocation(city.coordinates, city.key, TimeZone.getTimeZone("Asia/Tehran"))
        val due = alarms.scheduledAlarms.single().triggerAtMs
        assertTrue(schedulePrayerAlerts(app, due + 2 * 60_000))
        assertEquals(due, shadowOf(manager).allNotifications.single().`when`)
        manager.cancelAll()
        assertTrue(schedulePrayerAlerts(app, due + 3 * 60_000))
        assertTrue(shadowOf(manager).allNotifications.isEmpty())
        val later = alarms.scheduledAlarms.single().triggerAtMs
        assertTrue(later > due)
        assertTrue(schedulePrayerAlerts(app, later + 16 * 60_000))
        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }

    @Test
    fun disablingAlertsCancelsTheAlarmAndDenialLeavesNoneScheduled() {
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
        val state = state()
        val city = citiesStore.getValue("TEHRAN")
        state.setLocation(city.coordinates, city.key, TimeZone.getTimeZone("Asia/Tehran"))
        assertTrue(alarms.scheduledAlarms.isEmpty())
        state.prefs.edit { putStringSet(PRAYER_ALERTS, setOf(Prayer.Fajr.name)) }
        notifications.setNotificationsEnabled(false)
        assertFalse(schedulePrayerAlerts(app))
        assertTrue(alarms.scheduledAlarms.isEmpty())
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        notifications.setNotificationsEnabled(true)
        assertTrue(schedulePrayerAlerts(app))
        assertEquals(1, alarms.scheduledAlarms.size)
        state.prefs.edit { remove(PRAYER_ALERTS) }
        assertTrue(schedulePrayerAlerts(app))
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }
}
