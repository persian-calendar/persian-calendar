package com.byagowi.persiancalendar.ui.common

import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

val LocalDialogSurfaceColor =
    staticCompositionLocalOf<@Composable () -> Color> {
        { AlertDialogDefaults.containerColor }
    }

@Composable
fun DialogSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = AlertDialogDefaults.shape,
        color = LocalDialogSurfaceColor.current(),
        contentColor = contentColorFor(AlertDialogDefaults.containerColor),
        tonalElevation = AlertDialogDefaults.TonalElevation,
        content = content,
        modifier = modifier,
    )
}
