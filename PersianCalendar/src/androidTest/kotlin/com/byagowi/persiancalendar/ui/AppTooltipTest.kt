package com.byagowi.persiancalendar.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import com.byagowi.persiancalendar.ui.calendar.MoreButton
import com.byagowi.persiancalendar.ui.common.LocalTooltipAltPressed
import org.junit.Rule
import org.junit.Test

class AppTooltipTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun webAndDesktopHintsRequireAltAndHover() {
        val alt = mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalTooltipAltPressed provides alt.value) {
                MoreButton("More") {}
            }
        }
        val button = compose.onNodeWithContentDescription("More")
        val hint = compose.onNodeWithText("More")
        button.performTouchInput { longClick() }
        hint.assertDoesNotExist()
        button.performMouseInput { enter(center) }
        hint.assertDoesNotExist()
        compose.runOnIdle { alt.value = true }
        hint.assertIsDisplayed()
        compose.runOnIdle { alt.value = false }
        hint.assertDoesNotExist()
        button.performMouseInput { exit() }
    }
}
