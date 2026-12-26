package com.byagowi.persiancalendar.tv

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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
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
