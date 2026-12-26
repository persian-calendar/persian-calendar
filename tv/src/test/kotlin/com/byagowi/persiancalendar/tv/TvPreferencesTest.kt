package com.byagowi.persiancalendar.tv

import android.Manifest
import android.content.pm.ProviderInfo
import android.provider.CalendarContract
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 35])
class TvPreferencesTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private fun state() = TvState(localizedContext(app))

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
