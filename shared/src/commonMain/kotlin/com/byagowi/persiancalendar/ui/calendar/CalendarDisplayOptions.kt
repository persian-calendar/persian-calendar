package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.none
import com.byagowi.persiancalendar.shared.generated.resources.show_secondary_calendar
import com.byagowi.persiancalendar.shared.generated.resources.week_number
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuCheckableItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuExpandableItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuRadioItem
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalendarSwipeMenuItem(
    title: StringResource,
    swipeIcon: ImageVector?,
    preferred: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    AppDropdownMenuItem(
        text = { Text(stringResource(title)) },
        trailingIcon = {
            if (swipeIcon != null) Box(Modifier.clickable(null, ripple(bounded = false), onClick = onToggle)) {
                val alpha by animateFloatAsState(if (preferred) 1f else .2f)
                Icon(swipeIcon, contentDescription = null, tint = LocalContentColor.current.copy(alpha = alpha))
            }
        },
        onClick = onClick,
    )
}

@Composable
fun CalendarDisplayOptions(
    weekNumbers: Boolean,
    calendars: List<Calendar>,
    secondaryCalendar: Calendar?,
    onWeekNumbersChange: (Boolean) -> Unit,
    onSecondaryCalendarChange: (Calendar?) -> Unit,
) {
    AppDropdownMenuCheckableItem(
        text = { Text(stringResource(Res.string.week_number)) },
        isChecked = weekNumbers,
        onValueChange = onWeekNumbersChange,
    )
    if (calendars.size < 2) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    AppDropdownMenuExpandableItem(
        text = { Text(stringResource(Res.string.show_secondary_calendar)) },
        isExpanded = expanded,
        onClick = { expanded = !expanded },
    )
    (listOf(null) + calendars.drop(1)).forEach { calendar ->
        AnimatedVisibility(expanded) {
            AppDropdownMenuRadioItem(
                text = { Text(stringResource(calendar?.title ?: Res.string.none)) },
                isSelected = calendar == secondaryCalendar,
            ) { onSecondaryCalendarChange(calendar) }
        }
    }
}
