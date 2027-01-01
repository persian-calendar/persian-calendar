package com.byagowi.persiancalendar.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.ui.LocalAppearance
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.utils.performHapticFeedbackVirtualKey

@Composable
fun CalendarPicker(
    value: Calendar,
    items: List<Calendar>,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    betterToUseShortCalendarName: Boolean = false,
    onValueChange: (Calendar) -> Unit,
) {
    val language = LocalCalendarText.current.language
    val isGradient = LocalAppearance.current.isGradient
    val view = LocalView.current
    CalendarPickerContent(
        value = value,
        items = items,
        backgroundColor = backgroundColor,
        isGradient = isGradient,
        modifier = modifier,
        betterToUseShortCalendarName = language.betterToUseShortCalendarName || betterToUseShortCalendarName,
    ) {
        onValueChange(it)
        view.performHapticFeedbackVirtualKey()
    }
}
