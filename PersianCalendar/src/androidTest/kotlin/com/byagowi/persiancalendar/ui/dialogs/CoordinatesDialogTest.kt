package com.byagowi.persiancalendar.ui.dialogs

import android.location.Address
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.ui.settings.locationathan.location.CoordinatesDialog
import com.byagowi.persiancalendar.ui.settings.locationathan.location.rememberCoordinateAddress
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class CoordinatesDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun editingCoordinatesClearsOldAddressBeforeLookupFinishes() {
        val latitude = mutableStateOf<Double?>(35.0)
        var address: Address? = null
        val lookups = mutableListOf<Double>()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            address =
                rememberCoordinateAddress(latitude.value, 51.0) { lat, _ ->
                    lookups.add(lat)
                    Address(Locale.ROOT).apply { countryCode = "IR" }
                }
        }
        composeTestRule.mainClock.advanceTimeBy(500)
        assertEquals("IR", address?.countryCode)
        latitude.value = 36.0
        composeTestRule.mainClock.advanceTimeBy(100)
        assertNull(address)
        latitude.value = null
        composeTestRule.mainClock.advanceTimeBy(500)
        assertNull(address)
        assertEquals(listOf(35.0), lookups)
    }

    @Test
    fun cancelButtonTest() {
        var showDialog = true
        var cancelString = ""
        composeTestRule.setContent {
            cancelString = stringResource(Res.string.cancel)
            if (showDialog) CoordinatesDialog { showDialog = false }
        }
        assert(showDialog)
        composeTestRule
            .onNodeWithText(cancelString)
            .assertHasClickAction()
            .performClick()
        assert(!showDialog)
    }

    @Test
    fun invalidMapCoordinateKeepsDialogOpen() {
        var accept = ""
        composeTestRule.setContent {
            accept = stringResource(Res.string.accept)
            CoordinatesDialog(isFromMap = true, saveCoordinates = false) {
                org.junit.Assert.fail("Invalid coordinates dismissed the dialog")
            }
        }
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextReplacement("91")
        composeTestRule.onNodeWithText(accept).assertIsNotEnabled()
    }
}
