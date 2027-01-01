package com.byagowi.persiancalendar.tv

import android.Manifest
import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.database.MatrixCursor
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.lifecycle.Lifecycle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.SensorBuilder
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowContentResolver
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import com.byagowi.persiancalendar.shared.R as SharedR

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w960dp-h540dp-land-television-xhdpi")
class TvNavigationTest {
    @get:Rule val rule = createAndroidComposeRule<TvActivity>()

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun dialog(key: Key) {
        rule.onNode(isDialog()).performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun back() {
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun focused(label: Int) {
        rule.onNode(isFocused()).assert(hasText(rule.activity.getString(label), substring = true))
    }

    @Test
    fun remoteInEnglish() = visitScreens(Key.DirectionRight)

    @Test
    @Config(qualifiers = "fa-rIR-w960dp-h540dp-land-television-xhdpi")
    fun remoteInPersian() = visitScreens(Key.DirectionLeft)

    private fun visitScreens(forward: Key) {
        focused(SharedR.string.month)
        press(forward)
        focused(SharedR.string.week)
        press(Key.DirectionCenter)
        back()
        focused(SharedR.string.calendar)
        press(Key.DirectionCenter)
        focused(SharedR.string.week)
        back()
        focused(SharedR.string.calendar)
        val sections = Destination.entries.filter { it != Destination.Compass }
        for (screen in sections.drop(1)) {
            press(Key.DirectionDown)
            focused(screen.title)
            press(Key.DirectionCenter)
            rule.onNode(isFocused()).assertHasClickAction()
            if (screen == Destination.Converter) {
                repeat(4) {
                    press(forward)
                    press(Key.DirectionCenter)
                }
                val qrCode = hasContentDescription(rule.activity.getString(SharedR.string.qr_code))
                rule.waitUntil(5_000) { rule.onAllNodes(qrCode).fetchSemanticsNodes().isNotEmpty() }
                rule.onNode(qrCode).assertIsDisplayed()
            }
            if (screen == Destination.Map) {
                focused(R.string.sky_move)
                press(Key.DirectionCenter)
                press(Key.DirectionRight)
                back()
                focused(R.string.sky_move)
            }
            back()
            focused(screen.title)
        }
        repeat(sections.size - 1) { press(Key.DirectionUp) }
        press(Key.DirectionCenter)
        focused(SharedR.string.week)
    }

    @Test
    fun prayerShortcutReturnsToCalendarDetails() {
        repeat(4) { press(Key.DirectionRight) }
        focused(SharedR.string.today)
        press(Key.DirectionDown)
        focused(R.string.tv_prayers)
        press(Key.DirectionCenter)
        focused(SharedR.string.set_location)
        back()
        focused(R.string.tv_prayers)
        press(Key.DirectionLeft)
        focused(SharedR.string.events)
    }

    @Test
    fun locationShortcutSurvivesRecreationAndReturnsToPrayers() {
        back()
        repeat(5) { press(Key.DirectionDown) }
        press(Key.DirectionCenter)
        focused(SharedR.string.language)
        back()
        repeat(4) { press(Key.DirectionUp) }
        press(Key.DirectionCenter)
        focused(SharedR.string.set_location)
        press(Key.DirectionCenter)
        focused(R.string.tv_city)
        rule.activityRule.scenario.recreate()
        focused(R.string.tv_city)
        back()
        focused(SharedR.string.set_location)
    }

    @Test
    fun selectACityWithoutLocationPermission() {
        back()
        press(Key.DirectionDown)
        repeat(3) { press(Key.DirectionCenter) }
        dialog(Key.DirectionCenter)
        rule.onNode(hasSetTextAction()).performTextInput("Tehran")
        rule.onNode(hasSetTextAction()).performImeAction()
        dialog(Key.DirectionDown)
        dialog(Key.DirectionCenter)
        back()
        val state = TvState(rule.activity)
        assertNotNull(state.coordinates)
        assertEquals("Tehran", state.city)
        rule.onNodeWithText(state.city, substring = true).assertExists()
        rule.onNodeWithText(rule.activity.getString(SharedR.string.fajr)).assertExists()
    }

    @Test
    fun switchingLanguageChangesAndroidAndSharedResources() {
        back()
        repeat(5) { press(Key.DirectionDown) }
        press(Key.DirectionCenter)
        focused(SharedR.string.language)
        press(Key.DirectionCenter)
        dialog(Key.DirectionDown)
        dialog(Key.DirectionCenter)
        val activity = rule.activity
        assertEquals("fa",
            activity.resources.configuration.locales[0]
                .language
        )
        focused(SharedR.string.language)
        rule.onNodeWithText(activity.getString(SharedR.string.persian_calendar), substring = true).assertExists()
    }

    @Test
    fun sensorToolsRequireHardwareAndShareOneRailEntry() {
        val label = rule.activity.getString(SharedR.string.compass)
        rule.onNodeWithText(label).assertDoesNotExist()
        val manager = shadowOf(rule.activity.getSystemService(SensorManager::class.java))
        val sensor = SensorBuilder.newBuilder().setType(Sensor.TYPE_ROTATION_VECTOR).build()
        manager.addSensor(sensor)

        fun sendReading() {
            val sample = SensorEventBuilder.newBuilder(sensor, floatArrayOf(0f, 0f, 0f, 1f)).build()
            rule.runOnUiThread { manager.sendSensorEventToListeners(sample) }
            rule.waitForIdle()
        }
        rule.activityRule.scenario.recreate()
        back()
        repeat(5) { press(Key.DirectionDown) }
        focused(SharedR.string.compass)
        press(Key.DirectionCenter)
        focused(SharedR.string.map)
        sendReading()
        rule.onNodeWithText(rule.activity.getString(R.string.sky_magnetic_north), substring = true).assertExists()
        press(Key.DirectionRight)
        focused(SharedR.string.level)
        press(Key.DirectionCenter)
        focused(SharedR.string.compass)
        sendReading()
        rule.onNodeWithText(rule.activity.getString(R.string.sky_tilt, "0.0", "0.0")).assertExists()
        back()
        focused(SharedR.string.compass)
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        assertTrue(manager.listeners.isEmpty())
    }

    @Test
    fun remembersTheFocusedSettingAcrossDestinations() {
        back()
        repeat(5) { press(Key.DirectionDown) }
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        focused(SharedR.string.switch_to_light_theme)
        press(Key.DirectionCenter)
        focused(SharedR.string.switch_to_dark_theme)
        back()
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        focused(R.string.sky_move)
        back()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        focused(SharedR.string.switch_to_dark_theme)
    }

    @Test
    fun changingLocationWhileAwayFromTheMapUpdatesTheQiblaOrigin() {
        back()
        repeat(4) { press(Key.DirectionDown) }
        press(Key.DirectionCenter)
        focused(R.string.sky_move)
        back()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        press(Key.DirectionLeft)
        focused(SharedR.string.calendar)
        press(Key.DirectionDown)
        focused(SharedR.string.location)
        press(Key.DirectionCenter)
        focused(R.string.tv_city)
        press(Key.DirectionCenter)
        dialog(Key.DirectionDown)
        dialog(Key.DirectionCenter)
        val point = assertNotNull(TvState(rule.activity).coordinates)
        back()
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        rule.onNodeWithText(point.latitude.toString(), substring = true).assertExists()
    }

    @Test
    @Config(qualifiers = "en-rUS-w800dp-h300dp-land-television-xhdpi")
    fun aboutDetailsScrollWithTheRemoteWhenSpaceIsLimited() {
        back()
        repeat(6) { press(Key.DirectionDown) }
        press(Key.DirectionCenter)
        press(Key.DirectionLeft)
        val info = rule.onNodeWithText(rule.activity.getString(SharedR.string.device_information))
        val before = info.getUnclippedBoundsInRoot().top
        press(Key.DirectionDown)
        assertTrue(info.getUnclippedBoundsInRoot().top < before)
        press(Key.DirectionRight)
        rule.onNode(isFocused()).assertHasClickAction()
    }

    @Test
    fun returningToAScrolledListKeepsFocusVisible() {
        back()
        repeat(6) { press(Key.DirectionDown) }
        press(Key.DirectionCenter)
        repeat(9) { press(Key.DirectionDown) }
        rule.onNode(isFocused()).assertIsDisplayed()
        val bounds = rule.onNode(isFocused()).getUnclippedBoundsInRoot()
        back()
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        back()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        rule.onNode(isFocused()).assertIsDisplayed()
        assertEquals(bounds, rule.onNode(isFocused()).getUnclippedBoundsInRoot())
    }

    @Test
    fun resumingTheCalendarReplacesExternalEventsAndRechecksAccess() {
        val app = rule.activity.application
        val provider =
            object : ContentProvider() {
                @Volatile var title = "Original appointment"

                override fun onCreate() = true

                override fun getType(uri: Uri): String? = null

                override fun insert(uri: Uri, values: ContentValues?): Uri? = null

                override fun update(uri: Uri, values: ContentValues?, where: String?, args: Array<out String>?) = 0

                override fun delete(uri: Uri, where: String?, args: Array<out String>?) = 0

                override fun query(
                    uri: Uri, columns: Array<out String>?, where: String?, args: Array<out String>?, sort: String?,
                ) = MatrixCursor(requireNotNull(columns)).apply {
                    val now = System.currentTimeMillis()
                    addRow(arrayOf<Any>(title, now, now + 60_000L, 0))
                }
            }
        shadowOf(app.packageManager).addOrUpdateProvider(
            ProviderInfo().apply {
                name = provider.javaClass.name
                packageName = app.packageName
                authority = CalendarContract.AUTHORITY
                exported = true
            }
        )
        ShadowContentResolver.registerProviderInternal(CalendarContract.AUTHORITY, provider)
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)
        TvState(app).enableDeviceEvents(true)
        val scenario = rule.activityRule.scenario

        fun hasEvent(title: String) = rule.onAllNodes(hasText(title, substring = true)).fetchSemanticsNodes().isNotEmpty()
        scenario.recreate()
        rule.waitUntil(5_000) { hasEvent("Original appointment") }
        scenario.moveToState(Lifecycle.State.CREATED)
        provider.title = "Updated appointment"
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitUntil(5_000) { hasEvent("Updated appointment") && !hasEvent("Original appointment") }
        scenario.moveToState(Lifecycle.State.CREATED)
        shadowOf(app).denyPermissions(Manifest.permission.READ_CALENDAR)
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitUntil(5_000) { !hasEvent("Updated appointment") }
    }

    private fun focusSearch() {
        val search = rule.activity.getString(SharedR.string.search_in_events)
        val shifts = rule.activity.getString(SharedR.string.shift_work_settings)
        val bottom = isFocused() and (hasText(search) or hasText(shifts))
        for (i in 1..9) {
            if (rule.onAllNodes(bottom).fetchSemanticsNodes().isNotEmpty()) break
            press(Key.DirectionDown)
        }
        if (rule.onAllNodes(isFocused() and hasText(shifts)).fetchSemanticsNodes().isNotEmpty()) {
            press(Key.DirectionLeft)
        }
        focused(SharedR.string.search_in_events)
    }

    @Test
    fun shiftEditorKeepsEditsAcrossRecreation() {
        focusSearch()
        press(Key.DirectionRight)
        focused(SharedR.string.shift_work_settings)
        press(Key.DirectionCenter)
        dialog(Key.DirectionDown)
        dialog(Key.DirectionLeft)
        rule.onNodeWithText(rule.activity.getString(R.string.cal_preset)).assert(isFocused())
        dialog(Key.DirectionCenter)
        val evening = rule.activity.getString(SharedR.string.shift_work_evening)
        rule.onNodeWithText(evening).assertExists()
        rule.activityRule.scenario.recreate()
        rule.onNodeWithText(evening).assertExists()
    }

    @Test
    fun eventSearchCanBeReachedAndUsedWithTheRemote() {
        focusSearch()
        press(Key.DirectionCenter)
        dialog(Key.DirectionCenter)
        rule.onNode(hasSetTextAction()).performTextInput("نوروز")
        rule.onNode(hasSetTextAction()).performImeAction()
        rule.waitUntil(5_000) {
            rule
                .onAllNodes(hasText("Farvardin", substring = true) and hasText("نوروز", substring = true))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        dialog(Key.DirectionDown)
        dialog(Key.DirectionCenter)
        rule.onNode(isDialog()).assertDoesNotExist()
        rule.waitUntil(5_000) {
            rule.onAllNodes(hasText("نوروز", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
