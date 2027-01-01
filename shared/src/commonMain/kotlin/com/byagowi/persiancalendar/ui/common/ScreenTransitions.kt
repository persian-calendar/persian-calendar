package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.byagowi.persiancalendar.ui.utils.appBoundsTransform

// Standalone previews and dialogs may be outside a navigation transition.
val LocalScreenTransitions = staticCompositionLocalOf<SharedTransitionScope?> { null }

@Composable
fun Modifier.screenBounds(key: String): Modifier {
    val scope = LocalScreenTransitions.current ?: return this
    return with(scope) {
        sharedBounds(
            rememberSharedContentState(key),
            LocalNavAnimatedContentScope.current,
            boundsTransform = appBoundsTransform,
        )
    }
}

@Composable
fun Modifier.screenElement(key: String): Modifier {
    val scope = LocalScreenTransitions.current ?: return this
    return with(scope) {
        sharedElement(
            rememberSharedContentState(key),
            LocalNavAnimatedContentScope.current,
            boundsTransform = appBoundsTransform,
        )
    }
}
