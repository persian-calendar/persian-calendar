package com.byagowi.persiancalendar.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.byagowi.persiancalendar.entities.Calendar
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalendarPickerContent(
    value: Calendar,
    items: List<Calendar>,
    backgroundColor: Color,
    isGradient: Boolean,
    modifier: Modifier = Modifier,
    betterToUseShortCalendarName: Boolean = false,
    onValueChange: (Calendar) -> Unit,
) {
    if (items.size >= 2)
        SegmentedButtonItemsPicker(
            value = value,
            items =
                items.associateWith {
                    stringResource(if (betterToUseShortCalendarName) it.shortTitle else it.title)
                },
            backgroundColor = backgroundColor,
            height = calendarPickerHeight(),
            modifier = modifier,
            isGradient = isGradient,
            onValueChange = onValueChange,
        )
}
