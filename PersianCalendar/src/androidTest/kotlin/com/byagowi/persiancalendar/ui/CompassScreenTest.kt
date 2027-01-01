package com.byagowi.persiancalendar.ui

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.level
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.show_sun_and_moon_path_in_24_hours
import com.byagowi.persiancalendar.ui.compass.CompassPath
import com.byagowi.persiancalendar.ui.compass.CompassPathButton
import com.byagowi.persiancalendar.ui.compass.CompassScreen
import org.jetbrains.compose.resources.stringResource
import org.junit.Rule
import org.junit.Test

class CompassScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()
    private val today = Jdn.today()

    @Test
    fun draggingStopsThePathAnimation() {
        val path = CompassPath()
        var description = ""
        composeTestRule.setContent {
            description = stringResource(Res.string.show_sun_and_moon_path_in_24_hours)
            CompassPathButton(path)
        }
        composeTestRule.mainClock.autoAdvance = false
        val button = composeTestRule.onNodeWithContentDescription(description)
        button.performClick()
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.runOnUiThread {
            check(path.slider.value > 0f)
            path.seek(12f)
        }
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.runOnUiThread { check(path.slider.value == 12f) }
        button.performClick()
        composeTestRule.runOnUiThread { check(path.slider.value == 0f) }
    }

    @Test
    fun basicSmokeTest() {
        composeTestRule.setContent {
            NavigationMock {
                val now = System.currentTimeMillis()
                CompassScreen({}, {}, {}, null, today, now)
            }
        }
    }

    @Test
    fun navigateToLevelIsCalled() {
        var levelString = ""
        var navigateToLevelIsCalled = false
        composeTestRule.setContent {
            levelString = stringResource(Res.string.level)
            NavigationMock {
                CompassScreen(
                    openNavigationRail = {},
                    navigateToLevel = { navigateToLevelIsCalled = true },
                    navigateToMap = { assert(false) },
                    noBackStackAction = null,
                    today = today,
                    now = System.currentTimeMillis(),
                )
            }
        }
        assert(!navigateToLevelIsCalled)
        composeTestRule
            .onNodeWithContentDescription(levelString)
            .assertHasClickAction()
            .performClick()
        assert(navigateToLevelIsCalled)
    }

    @Test
    fun navigateToMapIsCalled() {
        var mapString = ""
        var navigateToMapIsCalled = false
        composeTestRule.setContent {
            mapString = stringResource(Res.string.map)
            NavigationMock {
                CompassScreen(
                    openNavigationRail = {},
                    navigateToLevel = { assert(false) },
                    navigateToMap = { navigateToMapIsCalled = true },
                    noBackStackAction = null,
                    today = today,
                    now = System.currentTimeMillis(),
                )
            }
        }
        assert(!navigateToMapIsCalled)
        composeTestRule
            .onNodeWithContentDescription(mapString)
            .assertHasClickAction()
            .performClick()
        assert(navigateToMapIsCalled)
    }
}
