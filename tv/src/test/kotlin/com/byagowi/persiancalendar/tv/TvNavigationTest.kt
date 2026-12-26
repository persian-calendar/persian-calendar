package com.byagowi.persiancalendar.tv

import android.Manifest
import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assert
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
import org.robolectric.shadows.ShadowContentResolver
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

    private fun focused(label: Int) {
        rule.onNode(isFocused()).assert(hasText(rule.activity.getString(label), substring = true))
    }

    @Test
    fun resumingTheCalendarReplacesExternalEventsAndRechecksAccess() {
        val app = rule.activity.application
        val provider = object : ContentProvider() {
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
        shadowOf(app.packageManager).addOrUpdateProvider(ProviderInfo().apply {
            name = provider.javaClass.name
            packageName = app.packageName
            authority = CalendarContract.AUTHORITY
            exported = true
        })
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
            rule.onAllNodes(hasText("Farvardin", substring = true) and hasText("نوروز", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        dialog(Key.DirectionDown)
        dialog(Key.DirectionCenter)
        rule.onNode(isDialog()).assertDoesNotExist()
        rule.waitUntil(5_000) {
            rule.onAllNodes(hasText("نوروز", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
