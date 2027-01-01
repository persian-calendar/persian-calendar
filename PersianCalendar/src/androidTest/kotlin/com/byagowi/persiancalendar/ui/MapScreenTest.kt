package com.byagowi.persiancalendar.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.navigate_up
import com.byagowi.persiancalendar.ui.common.AstronomyTimeArrow
import com.byagowi.persiancalendar.ui.common.MapTimeArrow
import com.byagowi.persiancalendar.ui.map.MapScreen
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MapScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()
    private val today = Jdn.today()

    @Test
    fun timeArrowsUseTheCorrectUnitsForClicksAndLongPresses() {
        val days = mutableListOf<Int>()
        val hours = mutableListOf<Int>()
        composeTestRule.setContent {
            Row {
                AstronomyTimeArrow(previous = true) { days.add(it) }
                MapTimeArrow(false, false, Numeral.ARABIC, shiftDays = { days.add(it) }, shiftHours = { hours.add(it) })
                MapTimeArrow(true, true, Numeral.ARABIC, shiftDays = { days.add(it) }, shiftHours = { hours.add(it) })
            }
        }
        val arrows = composeTestRule.onAllNodes(hasClickAction())
        repeat(3) { arrows[it].performClick().performSemanticsAction(SemanticsActions.OnLongClick) }
        assertEquals(listOf(-1, -365, 10, -1, -10), days)
        assertEquals(listOf(1), hours)
    }

    @Test
    fun mapScreenNavigateUp() {
        var navigateUpIsCalled = false
        var navigateUpString = ""
        val time = System.currentTimeMillis()
        composeTestRule.setContent {
            navigateUpString = stringResource(Res.string.navigate_up)
            NavigationMock {
                MapScreen({ navigateUpIsCalled = true }, false, time, today)
            }
        }
        composeTestRule
            .onNodeWithContentDescription(navigateUpString)
            .assertHasClickAction()
            .performClick()
        assert(navigateUpIsCalled)
    }
}
