package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.byagowi.persiancalendar.ui.LocalAppearance
import com.byagowi.persiancalendar.ui.theme.needsScreenSurfaceDragHandle
import com.byagowi.persiancalendar.ui.utils.materialCornerExtraLargeTop

@Composable
fun SharedTransitionScope.ScreenSurface(
    modifier: Modifier = Modifier,
    shape: CornerBasedShape = materialCornerExtraLargeTop(),
    // Remove when https://issuetracker.google.com/issues/376709945 is resolved
    // Actually this can be simplified into a simple Box inside a Surface when that resolved
    workaroundClipBug: Boolean = false,
    disableSharedContent: Boolean = false,
    mayNeedDragHandleToDivide: Boolean = false,
    drawBehindSurface: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    AnimatedScreenSurface(
        shape = shape,
        modifier = modifier,
        workaroundClipBug = workaroundClipBug,
        disableSharedContent = disableSharedContent,
        showHandle = mayNeedDragHandleToDivide && needsScreenSurfaceDragHandle(),
        translucent = LocalAppearance.current.customImageName != null,
        drawBehindSurface = drawBehindSurface,
        content = content,
    )
}
