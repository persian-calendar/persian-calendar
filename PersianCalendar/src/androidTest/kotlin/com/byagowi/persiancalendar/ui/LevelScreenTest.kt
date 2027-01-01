package com.byagowi.persiancalendar.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.compass
import com.byagowi.persiancalendar.shared.generated.resources.navigate_up
import com.byagowi.persiancalendar.ui.level.LevelScreen
import com.byagowi.persiancalendar.ui.level.LevelSensorEffect
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LevelScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun stoppedLevelStaysStoppedAfterResume() {
        val owner =
            object : LifecycleOwner {
                override val lifecycle = LifecycleRegistry(this)
            }
        val stopped = mutableStateOf(false)
        val calls = mutableListOf<String>()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                LevelSensorEffect(stopped.value, { calls.add("start") }, { calls.add("stop") })
            }
        }
        composeTestRule.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        composeTestRule.runOnIdle { stopped.value = true }
        composeTestRule.runOnIdle {
            owner.lifecycle.currentState = Lifecycle.State.STARTED
            owner.lifecycle.currentState = Lifecycle.State.RESUMED
            assertEquals(listOf("start", "stop"), calls)
            stopped.value = false
        }
        composeTestRule.runOnIdle {
            owner.lifecycle.currentState = Lifecycle.State.STARTED
            assertEquals(listOf("start", "stop", "start", "stop"), calls)
        }
    }

    @Test
    fun basicSmokeTest() {
        composeTestRule.setContent { NavigationMock { LevelScreen({}, {}) } }
    }

    @Test
    fun navigateUpIsCalled() {
        var navigateUpString = ""
        var navigateUpIsCalled = false
        composeTestRule.setContent {
            navigateUpString = stringResource(Res.string.navigate_up)
            NavigationMock {
                LevelScreen(
                    navigateUp = { navigateUpIsCalled = true },
                    navigateToCompass = { assert(false) },
                )
            }
        }
        assert(!navigateUpIsCalled)
        composeTestRule
            .onNodeWithContentDescription(navigateUpString)
            .assertHasClickAction()
            .performClick()
        assert(navigateUpIsCalled)
    }

    @Test
    fun navigateToCompassIsCalled() {
        var compassString = ""
        var navigateToCompassIsCalled = false
        composeTestRule.setContent {
            compassString = stringResource(Res.string.compass)
            NavigationMock {
                LevelScreen(
                    navigateUp = { assert(false) },
                    navigateToCompass = { navigateToCompassIsCalled = true },
                )
            }
        }
        assert(!navigateToCompassIsCalled)
        composeTestRule
            .onNodeWithContentDescription(compassString)
            .assertHasClickAction()
            .performClick()
        assert(navigateToCompassIsCalled)
    }
}
