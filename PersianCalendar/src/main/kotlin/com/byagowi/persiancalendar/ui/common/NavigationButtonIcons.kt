package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.dropUnlessStarted
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MENU_ARROW_ICON
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.navigate_up
import com.byagowi.persiancalendar.shared.generated.resources.open_navigation_rail
import com.byagowi.persiancalendar.ui.icons.material.filled.arrowBackIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.menuIcon
import com.byagowi.persiancalendar.ui.utils.appBoundsTransform
import com.byagowi.persiancalendar.ui.utils.usePersistentRail
import org.jetbrains.compose.resources.stringResource

// The fraction the icon settled on in the previously shown page. It seeds the morph of the next
// page so a page transition starts from the previous arrow instead of an unrelated icon.
// It isn't passed as argument elsewhere so the use thus suppression is ok.
@Suppress("ComposeCompositionLocalUsage")
private val LocalNavigationMenuArrowFraction = staticCompositionLocalOf { mutableFloatStateOf(0f) }

@Composable
@NonRestartableComposable
fun SharedTransitionScope.NavigationOpenNavigationRailIcon(openNavigationRail: () -> Unit) =
    NavigationMenuArrow(fraction = 0f, action = openNavigationRail)

@Composable
@NonRestartableComposable
fun SharedTransitionScope.NavigationNavigateUpIcon(navigateUp: () -> Unit) =
    NavigationMenuArrow(fraction = 1f, action = navigateUp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedTransitionScope.NavigationMenuArrow(
    fraction: Float,
    modifier: Modifier = Modifier,
    action: () -> Unit,
) {
    if (fraction == 0f && LocalWindowInfo.current.containerDpSize.usePersistentRail) return
    val title = stringResource(
        if (fraction == 0f) Res.string.open_navigation_rail else Res.string.navigate_up,
    )
    TooltipBox(
        modifier = modifier,
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(title) } },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick = dropUnlessStarted(block = action),
            modifier = Modifier.semantics { this.contentDescription = title },
        ) {
            val navTransition = LocalNavAnimatedContentScope.current.transition
            var lastFraction by LocalNavigationMenuArrowFraction.current
            // Different enter/exit states for the whole page transition, including a predictive
            // back gesture that seeks it.
            val isPageTransition = navTransition.currentState != navTransition.targetState
            // Keep the target stable outside a transition, otherwise a fraction driven by
            // CalendarScreen's own predictive back gesture would retarget this animation on
            // every frame.
            val targetFraction = remember(isPageTransition) { fraction }
            // Riding on the content's enter/exit transition keeps the morph in sync with the page
            // transition. Matching its duration makes a predictive back seek map one to one here.
            val animatedFraction by navTransition.animateFloat(
                transitionSpec = { MaterialTheme.motionScheme.slowEffectsSpec() },
            ) { state -> if (state == EnterExitState.PreEnter) lastFraction else targetFraction }
            SideEffect {
                if (!isPageTransition && navTransition.currentState == EnterExitState.Visible) {
                    lastFraction = fraction
                }
            }
            val iconModifier = Modifier
                .sharedElement(
                    sharedContentState = rememberSharedContentState(
                        key = SHARED_CONTENT_KEY_MENU_ARROW_ICON,
                    ),
                    animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                    boundsTransform = appBoundsTransform,
                )
            val endpointIcon = when (fraction) {
                0f -> menuIcon
                1f -> arrowBackIcon
                else -> null
            }
            if (endpointIcon == null || isPageTransition) DrawerArrowDrawable(
                fraction = if (isPageTransition) animatedFraction.coerceIn(0f..1f) else fraction,
                modifier = iconModifier,
            ) else Icon(
                imageVector = endpointIcon,
                contentDescription = null,
                modifier = iconModifier,
            )
        }
    }
}
