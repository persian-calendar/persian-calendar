package com.byagowi.persiancalendar.ui.common

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun AppIconButton(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    shortcut: String? = null,
    onClick: () -> Unit,
) {
    AppTooltip(if (shortcut == null) title else "$title  ·  $shortcut") {
        IconButton(onClick = onClick) { Icon(icon, contentDescription = title, modifier) }
    }
}
