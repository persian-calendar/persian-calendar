package com.byagowi.persiancalendar.tv

import android.Manifest
import android.content.pm.ProviderInfo
import android.provider.CalendarContract
import androidx.core.content.edit
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.generated.citiesStore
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
            assertEquals("۱۲۳", format(123))
        }
    }

    @Test
    fun deviceEventsRequireProviderPermissionAndOptIn() {
        val state = state()
        assertFalse(state.hasProvider)
        shadowOf(app.packageManager).addOrUpdateProvider(ProviderInfo().apply {
            name = "TestCalendar"
            packageName = app.packageName
            authority = CalendarContract.AUTHORITY
            exported = true
        })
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
}
