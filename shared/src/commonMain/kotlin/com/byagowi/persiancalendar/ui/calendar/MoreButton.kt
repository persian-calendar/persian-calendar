package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.ui.common.AppTooltip
import com.byagowi.persiancalendar.ui.icons.material.filled.moreHorizIcon

@Composable
fun MoreButton(
    title: String,
    modifier: Modifier = Modifier,
    action: () -> Unit,
) {
    Box(modifier) {
        AppTooltip(title) {
            Box(
                Modifier
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { action() }
                    .padding(horizontal = 12.dp, vertical = 1.dp),
            ) {
                Icon(
                    moreHorizIcon,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                    contentDescription = title,
                )
            }
        }
    }
}
