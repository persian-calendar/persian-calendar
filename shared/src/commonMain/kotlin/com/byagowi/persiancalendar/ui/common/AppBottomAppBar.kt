package com.byagowi.persiancalendar.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.ui.theme.animateColor

@Composable
fun AppBottomAppBar(
    overlay: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    hideContainer: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = FloatingToolbarDefaults.standardFloatingToolbarColors()
    val containerColor by animateColor(if (hideContainer) Color.Transparent else colors.toolbarContainerColor)
    HorizontalFloatingToolbar(
        expanded = true,
        modifier =
            modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .height(72.dp),
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(toolbarContainerColor = containerColor),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) { content() }
            overlay()
        }
    }
}
