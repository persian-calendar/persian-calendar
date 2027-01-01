package com.byagowi.persiancalendar.ui.common

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign

// Android and iOS leave this unset to retain Material's touch handling.
val LocalTooltipAltPressed = compositionLocalOf<Boolean?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppTooltip(
    title: String,
    modifier: Modifier = Modifier,
    hoverOnly: Boolean = false,
    content: @Composable () -> Unit,
) {
    val altPressed = LocalTooltipAltPressed.current
    val state = rememberTooltipState(isPersistent = altPressed != null)
    // Time arrows own their long press even on native touch platforms.
    val manual = hoverOnly || altPressed != null
    val anchor =
        if (manual) {
            val interactions = remember { MutableInteractionSource() }
            val hovered by interactions.collectIsHoveredAsState()
            val show = hovered && altPressed != false
            LaunchedEffect(show) {
                if (show) state.show() else state.dismiss()
            }
            modifier.hoverable(interactions)
        } else {
            modifier
        }
    TooltipBox(
        modifier = anchor,
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(title, textAlign = TextAlign.Center) } },
        state = state,
        enableUserInput = !manual,
        content = content,
    )
}
