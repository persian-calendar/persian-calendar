package com.byagowi.persiancalendar.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.switch_to_dark_theme
import com.byagowi.persiancalendar.shared.generated.resources.switch_to_light_theme
import org.jetbrains.compose.resources.stringResource
import org.junit.Rule
import org.junit.Test

class NavigationRailHeaderTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun themeButtonAnnouncesTheDestinationAndCanBeActivated() {
        val dark = mutableStateOf<Boolean?>(false)
        lateinit var toDark: String
        lateinit var toLight: String
        rule.setContent {
            toDark = stringResource(Res.string.switch_to_dark_theme)
            toLight = stringResource(Res.string.switch_to_light_theme)
            NavigationRailHeader(0L, dark.value) { dark.value = !it }
        }
        rule.waitForIdle()
        rule
            .onNodeWithContentDescription(toDark)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.HideFromAccessibility))
            .performClick()
        rule.onNodeWithContentDescription(toLight).assertHasClickAction()
        rule.runOnIdle { dark.value = null }
        rule.onNodeWithContentDescription(toLight).assertDoesNotExist()
    }
}
