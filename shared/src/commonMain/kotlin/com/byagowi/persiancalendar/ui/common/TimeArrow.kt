package com.byagowi.persiancalendar.ui.common

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.SHARED_CONTENT_NEXT_ARROW
import com.byagowi.persiancalendar.SHARED_CONTENT_PREVIOUS_ARROW
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.shared.generated.resources.days
import com.byagowi.persiancalendar.shared.generated.resources.hours
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowLeftIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowRightIcon
import com.byagowi.persiancalendar.ui.utils.performLongPress
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun AstronomyTimeArrow(previous: Boolean, modifier: Modifier = Modifier, shiftDays: (Int) -> Unit) {
    TimeArrow(previous, stringResource(Res.string.day), stringResource(Res.string.year), modifier) { step, long ->
        shiftDays(if (long) step * 365 else step)
    }
}

@Composable
fun MapTimeArrow(
    previous: Boolean,
    crescent: Boolean,
    numeral: Numeral,
    modifier: Modifier = Modifier,
    shiftDays: (Int) -> Unit,
    shiftHours: (Int) -> Unit,
) {
    val unit = if (crescent) Res.plurals.days else Res.plurals.hours
    TimeArrow(
        previous, pluralStringResource(unit, 1, numeral.format(1)),
        pluralStringResource(Res.plurals.days, 10, numeral.format(10)), modifier,
    ) { step, long ->
        when {
            long -> shiftDays(step * 10)
            crescent -> shiftDays(step)
            else -> shiftHours(step)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeArrow(
    previous: Boolean,
    unit: String,
    longUnit: String,
    modifier: Modifier,
    shift: (Int, Boolean) -> Unit,
) {
    val direction = if (previous) Res.string.previous_x else Res.string.next_x
    val title = stringResource(direction, unit)
    val step = if (previous) -1 else 1
    val haptic = LocalHapticFeedback.current
    val interactions = remember { MutableInteractionSource() }
    val tooltip = rememberTooltipState()
    // Let the button own long presses, including on touchscreens.
    val hovered by interactions.collectIsHoveredAsState()
    LaunchedEffect(hovered) {
        if (hovered) tooltip.show() else tooltip.dismiss()
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(title) } },
        state = tooltip,
        enableUserInput = false,
    ) {
        Icon(
            if (previous) keyboardArrowLeftIcon else keyboardArrowRightIcon,
            contentDescription = title,
            modifier = modifier.screenElement(
                if (previous) SHARED_CONTENT_PREVIOUS_ARROW else SHARED_CONTENT_NEXT_ARROW,
            ).combinedClickable(
                interactionSource = interactions,
                indication = ripple(bounded = false, radius = 20.dp),
                role = Role.Button,
                onClick = {
                    haptic.performLongPress()
                    shift(step, false)
                },
                onClickLabel = title,
                onLongClick = {
                    haptic.performLongPress()
                    shift(step, true)
                },
                onLongClickLabel = stringResource(direction, longUnit),
            ).padding(horizontal = 12.dp, vertical = 11.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
