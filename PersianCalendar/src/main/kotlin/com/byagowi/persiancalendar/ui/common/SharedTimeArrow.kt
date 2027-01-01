package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.byagowi.persiancalendar.SHARED_CONTENT_NEXT_ARROW
import com.byagowi.persiancalendar.SHARED_CONTENT_PREVIOUS_ARROW
import com.byagowi.persiancalendar.ui.utils.appBoundsTransform

@Composable
fun Modifier.sharedTimeArrow(scope: SharedTransitionScope, previous: Boolean) = with(scope) {
    sharedElement(
        sharedContentState = rememberSharedContentState(
            key = if (previous) SHARED_CONTENT_PREVIOUS_ARROW else SHARED_CONTENT_NEXT_ARROW,
        ),
        animatedVisibilityScope = LocalNavAnimatedContentScope.current,
        boundsTransform = appBoundsTransform,
    )
}
