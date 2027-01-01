package com.byagowi.persiancalendar.ui

import android.content.Context
import android.icu.util.ChineseCalendar
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.return_to_today
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac
import com.byagowi.persiancalendar.ui.converter.ConverterScreen
import com.byagowi.persiancalendar.ui.converter.ConverterScreenMode
import com.byagowi.persiancalendar.utils.calendarText
import io.github.persiancalendar.calendar.CivilDate
import junit.framework.TestCase.assertEquals
import org.jetbrains.compose.resources.stringResource
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.GregorianCalendar

@RunWith(AndroidJUnit4::class)
class ConverterScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()
    private val numeral get() = ApplicationProvider.getApplicationContext<Context>().calendarText.numeral
    private val today = Jdn.today()

    @Test
    fun converterScreenSmokeTest() {
        composeTestRule.setContent {
            NavigationMock {
                ConverterScreen(false, {}, {}, {}, null, today)
            }
        }
    }

    @Test
    fun converterScreenConverterSmokeTest() {
        composeTestRule.setContent {
            val screenMode = ConverterScreenMode.CONVERTER
            NavigationMock {
                ConverterScreen(false, {}, {}, {}, null, today, initialScreenMode = screenMode)
            }
        }
    }

    @Test
    fun converterScreenDistanceSmokeTest() {
        composeTestRule.setContent {
            val screenMode = ConverterScreenMode.DISTANCE
            NavigationMock {
                ConverterScreen(false, {}, {}, {}, null, today, initialScreenMode = screenMode)
            }
        }
    }

    @Test
    fun converterResetUsesCurrentDay() = checkResetAfterMidnight(ConverterScreenMode.CONVERTER)

    @Test
    fun distanceResetUsesCurrentDayForBothDates() = checkResetAfterMidnight(ConverterScreenMode.DISTANCE)

    private fun checkResetAfterMidnight(mode: ConverterScreenMode) {
        val currentDay = mutableStateOf(today)
        lateinit var reset: String
        composeTestRule.setContent {
            reset = stringResource(Res.string.return_to_today)
            NavigationMock {
                ConverterScreen(false, {}, {}, {}, null, currentDay.value, initialScreenMode = mode)
            }
        }
        composeTestRule.runOnIdle { currentDay.value = today + 1 }
        composeTestRule.onNodeWithContentDescription(reset).performClick()
        // The action disappears only when all active dates equal today.
        composeTestRule.onNodeWithContentDescription(reset).assertDoesNotExist()
    }

    @Test
    fun converterScreenCalculatorSmokeTest() {
        composeTestRule.setContent {
            val screenMode = ConverterScreenMode.CALCULATOR
            NavigationMock {
                ConverterScreen(false, {}, {}, {}, null, today, initialScreenMode = screenMode)
            }
        }
    }

    @Test
    fun converterScreenQrCodeSmokeTest() {
        composeTestRule.setContent {
            val screenMode = ConverterScreenMode.QR_CODE
            NavigationMock {
                ConverterScreen(false, {}, {}, {}, null, today, initialScreenMode = screenMode)
            }
        }
    }

    @Test
    fun converterScreenTimeZonesSmokeTest() {
        composeTestRule.setContent {
            val screenMode = ConverterScreenMode.TIME_ZONES
            NavigationMock {
                ConverterScreen(false, {}, {}, {}, null, today, initialScreenMode = screenMode)
            }
        }
    }

    @Test
    fun toolbarCommitsTypedHourBeforeResettingTimeZones() {
        var accept = ""
        var reset = ""
        composeTestRule.setContent {
            accept = stringResource(Res.string.accept)
            reset = stringResource(Res.string.return_to_today)
            NavigationMock {
                ConverterScreen(false, {}, {}, {}, null, today, initialScreenMode = ConverterScreenMode.TIME_ZONES)
            }
        }
        val picker = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.ValuePicker)
        val hour = (GregorianCalendar()[GregorianCalendar.HOUR_OF_DAY] + 6) % 24
        composeTestRule.onAllNodes(picker)[1].performClick()
        composeTestRule.onNode(hasSetTextAction()).performTextReplacement(hour.toString())
        composeTestRule.onNodeWithContentDescription(accept).performClick()
        composeTestRule.onAllNodes(picker)[1].assertTextEquals(numeral.format(hour))
        composeTestRule.onNodeWithContentDescription(reset).performClick()
        composeTestRule.onNodeWithContentDescription(reset).assertDoesNotExist()
    }

    @Test
    fun converterScreenTimeZonesStateRestoreTest() {
        val restorationTester = StateRestorationTester(composeTestRule)

        restorationTester.setContent {
            NavigationMock {
                val screenMode = ConverterScreenMode.TIME_ZONES
                ConverterScreen(false, {}, {}, {}, null, today, initialScreenMode = screenMode)
            }
        }

        val picker = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.ValuePicker)
        val editedHour = (GregorianCalendar()[GregorianCalendar.HOUR_OF_DAY] + 6) % 24
        // The first row contains the zone, hour and minute, in that order.
        composeTestRule.onAllNodes(picker)[1].performClick()
        val editor = composeTestRule.onNode(hasSetTextAction())
        editor.performTextReplacement(editedHour.toString())
        editor.performImeAction()
        composeTestRule.onAllNodes(picker)[1].assertTextEquals(numeral.format(editedHour))
        restorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.onAllNodes(picker)[1].assertTextEquals(numeral.format(editedHour))
    }

    @Test
    fun testChineseAnimalYearName() {
        // https://en.wikipedia.org/wiki/Chinese_zodiac#Chinese_calendar
        (1..5)
            .flatMap {
                listOf(
                    ChineseZodiac.RAT, ChineseZodiac.OX, ChineseZodiac.TIGER,
                    ChineseZodiac.RABBIT, ChineseZodiac.DRAGON, ChineseZodiac.SNAKE,
                    ChineseZodiac.HORSE, ChineseZodiac.GOAT, ChineseZodiac.MONKEY,
                    ChineseZodiac.ROOSTER, ChineseZodiac.DOG, ChineseZodiac.PIG,
                )
            }.zip(0..<60) { expected, year ->
                run {
                    val time = Jdn(CivilDate(year + 1924, 6, 1)).toGregorianCalendar().time
                    assertEquals(
                        expected,
                        ChineseZodiac.fromChineseCalendar(
                            ChineseCalendar(time)[ChineseCalendar.YEAR],
                        ),
                    )
                }
                run {
                    val date = ChineseCalendar(year + 1, 0, 0, 1)
                    assertEquals(
                        expected,
                        ChineseZodiac.fromChineseCalendar(date[ChineseCalendar.YEAR]),
                    )
                }
            }.let {}
    }
}
