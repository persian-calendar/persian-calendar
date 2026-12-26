package com.byagowi.persiancalendar.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.global.isGradient
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.ui.utils.performHapticFeedbackVirtualKey
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalendarPicker(
    value: Calendar,
    items: List<Calendar>,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    betterToUseShortCalendarName: Boolean = false,
    onValueChange: (Calendar) -> Unit,
) {
    val view = LocalView.current
    if (items.size >= 2) SegmentedButtonItemsPicker(
        value = value,
        items = items.associateWith {
            stringResource(
                if (language.betterToUseShortCalendarName || betterToUseShortCalendarName) {
                    it.shortTitle
                } else it.title,
            )
        },
        backgroundColor = backgroundColor,
        height = calendarPickerHeight(),
        modifier = modifier,
        isGradient = isGradient,
        onValueChange = {
            onValueChange(it)
            view.performHapticFeedbackVirtualKey()
        },
    )
}
