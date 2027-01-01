package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessStarted

@Composable
@NonRestartableComposable
fun SharedTransitionScope.NavigationOpenNavigationRailIcon(openNavigationRail: () -> Unit) =
    NavigationMenuArrow(fraction = 0f, action = openNavigationRail)

@Composable
@NonRestartableComposable
fun SharedTransitionScope.NavigationNavigateUpIcon(navigateUp: () -> Unit) =
    NavigationMenuArrow(fraction = 1f, action = navigateUp)

@Composable
fun SharedTransitionScope.NavigationMenuArrow(
    fraction: Float,
    modifier: Modifier = Modifier,
    action: () -> Unit,
) = NavigationArrow(fraction, modifier, dropUnlessStarted(block = action))
