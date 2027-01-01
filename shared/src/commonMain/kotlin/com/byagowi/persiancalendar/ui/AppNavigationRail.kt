package com.byagowi.persiancalendar.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalWideNavigationRail
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about
import com.byagowi.persiancalendar.shared.generated.resources.astronomy
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.compass
import com.byagowi.persiancalendar.shared.generated.resources.date_converter
import com.byagowi.persiancalendar.shared.generated.resources.exit
import com.byagowi.persiancalendar.shared.generated.resources.open_navigation_rail
import com.byagowi.persiancalendar.shared.generated.resources.settings
import com.byagowi.persiancalendar.ui.common.DrawerArrowDrawable
import com.byagowi.persiancalendar.ui.icons.astrologyIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.cancelIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.dateRangeIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.exploreIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.infoIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.settingsIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.swapVerticalCircleIcon
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.utils.usePersistentRail
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class RailDestination(val icon: ImageVector, val title: StringResource) {
    Calendar(dateRangeIcon, Res.string.calendar),
    Converter(swapVerticalCircleIcon, Res.string.date_converter),
    Compass(exploreIcon, Res.string.compass),
    Astronomy(astrologyIcon, Res.string.astronomy),
    Settings(settingsIcon, Res.string.settings),
    About(infoIcon, Res.string.about),
    Exit(cancelIcon, Res.string.exit),
}

/** [androidx.compose.material3.tokens.NavigationRailExpandedTokens.ContainerWidthMinimum] **/
private val railWidth = 220.dp

@Composable
fun AppScaffold(
    selected: (RailDestination) -> Boolean,
    onSelect: (RailDestination) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    destinations: List<RailDestination> = RailDestination.entries,
    railModifier: @Composable (Boolean, Int?) -> Modifier = { _, _ -> Modifier },
    shadow: @Composable BoxScope.(ScrollState) -> Unit = {},
    content: @Composable RowScope.(WideNavigationRailState) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val startPadding =
        WindowInsets.safeDrawing
            .asPaddingValues()
            .calculateStartPadding(layoutDirection = LocalLayoutDirection.current)
    val persistent = LocalWindowInfo.current.containerDpSize.usePersistentRail
    val railState = rememberWideNavigationRailState()
    val expanded = !persistent || railState.targetValue == WideNavigationRailValue.Expanded
    // Keep the animation running as Material moves the header into the modal window.
    val arrowFraction by animateFloatAsState(if (expanded) 1f else 0f)
    Row(modifier) {
        ModalWideNavigationRail(
            hideOnCollapse = !persistent,
            colors =
                run {
                    val colors = WideNavigationRailDefaults.colors()
                    colors.copy(
                        containerColor = animateColor(colors.containerColor).value,
                        contentColor = animateColor(colors.contentColor).value,
                        modalContainerColor = animateColor(colors.modalContainerColor).value,
                        modalScrimColor = animateColor(colors.modalScrimColor).value,
                        modalContentColor = animateColor(colors.modalContentColor).value,
                    )
                },
            state = railState,
            modifier = if (persistent) Modifier else Modifier.width(railWidth + startPadding),
            contentPadding =
                if (persistent)
                    PaddingValues(top = 8.dp)
                else
                    WideNavigationRailDefaults.ContentPadding,
            windowInsets =
                if (persistent)
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)
                else
                    WindowInsets(),
        ) {
            val gradientHeight = if (persistent) WindowInsets.safeDrawing.getTop(LocalDensity.current) else null
            Column(railModifier(expanded, gradientHeight)) {
                if (persistent) {
                    val title =
                        stringResource(
                            if (expanded) Res.string.close else Res.string.open_navigation_rail,
                        )
                    IconButton(
                        onClick = { coroutineScope.launch { railState.toggle() } },
                        modifier =
                            Modifier
                                .padding(start = startPadding + 24.dp, bottom = 8.dp)
                                .semantics { contentDescription = title },
                    ) {
                        DrawerArrowDrawable(fraction = arrowFraction.coerceIn(0f, 1f))
                    }
                }
                BoxWithConstraints {
                    // Material reserves 20 dp at the start, 32 dp inside the indicator and 32 dp for the icon and gap.
                    val labelModifier =
                        if (expanded) {
                            Modifier.width((maxWidth - startPadding - 84.dp).coerceAtLeast(0.dp))
                        } else {
                            Modifier
                        }
                    val scrollState = rememberScrollState()
                    Column(
                        Modifier
                            .padding(start = startPadding)
                            .verticalScroll(scrollState),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (expanded) {
                            header()
                        }
                        val defaultColors = WideNavigationRailItemDefaults.colors()
                        val colors =
                            defaultColors.copy(
                                selectedIconColor = animateColor(defaultColors.selectedIconColor).value,
                                selectedTextColorTopIconPosition = animateColor(defaultColors.selectedTextColorTopIconPosition).value,
                                selectedTextColorStartIconPosition = animateColor(defaultColors.selectedTextColorStartIconPosition).value,
                                selectedIndicatorColor = animateColor(defaultColors.selectedIndicatorColor).value,
                                unselectedIconColor = animateColor(defaultColors.unselectedIconColor).value,
                                unselectedTextColor = animateColor(defaultColors.unselectedTextColor).value,
                                disabledIconColor = animateColor(defaultColors.disabledIconColor).value,
                                disabledTextColor = animateColor(defaultColors.disabledTextColor).value,
                            )
                        destinations.forEach { screen ->
                            WideNavigationRailItem(
                                icon = { Icon(imageVector = screen.icon, contentDescription = null) },
                                colors = colors,
                                railExpanded = expanded,
                                label = {
                                    Text(
                                        text = stringResource(screen.title),
                                        modifier = labelModifier,
                                        maxLines = 1,
                                        fontSize = LocalTextStyle.current.fontSize,
                                        autoSize =
                                            TextAutoSize.StepBased(
                                                minFontSize = 6.sp,
                                                maxFontSize = LocalTextStyle.current.fontSize,
                                            ),
                                    )
                                },
                                selected = selected(screen),
                                onClick = {
                                    if (screen == RailDestination.Exit)
                                        onSelect(screen)
                                    else
                                        coroutineScope.launch {
                                            railState.collapse()
                                            onSelect(screen)
                                        }
                                },
                            )
                        }
                    }
                    shadow(scrollState)
                }
            }
        }
        content(railState)
    }
}
