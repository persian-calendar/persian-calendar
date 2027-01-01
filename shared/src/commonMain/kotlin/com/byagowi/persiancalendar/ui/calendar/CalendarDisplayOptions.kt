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
import com.byagowi.persiancalendar.shared.generated.resources.month_pray_times
import com.byagowi.persiancalendar.shared.generated.resources.none
import com.byagowi.persiancalendar.shared.generated.resources.planetary_hours
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_settings
import com.byagowi.persiancalendar.shared.generated.resources.show_secondary_calendar
import com.byagowi.persiancalendar.shared.generated.resources.week_number
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuCheckableItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuExpandableItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuGroup
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuRadioItem
import com.byagowi.persiancalendar.ui.icons.material.outlined.swipeDownOutlinedIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.swipeUpOutlinedIcon
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

class CalendarSwipe(
    val title: StringResource,
    val preferred: Boolean,
    val onToggle: () -> Unit,
    val onClick: () -> Unit,
)

@Composable
fun CalendarMenuItems(
    close: () -> Unit,
    selectDate: () -> Unit,
    shiftWork: () -> Unit,
    monthPrayers: (() -> Unit)?,
    planetaryHours: (() -> Unit)?,
    swipeUp: List<CalendarSwipe>,
    swipeDown: List<CalendarSwipe>,
    weekNumbers: Boolean,
    calendars: List<Calendar>,
    secondaryCalendar: Calendar?,
    onWeekNumbersChange: (Boolean) -> Unit,
    onSecondaryCalendarChange: (Calendar?) -> Unit,
    showSwipeIcons: Boolean = true,
) {
    fun select(action: () -> Unit) {
        close()
        action()
    }
    AppDropdownMenuGroup(index = 0, count = 3) {
        AppDropdownMenuItem({ Text(stringResource(Res.string.select_date)) }) { select(selectDate) }
        AppDropdownMenuItem({ Text(stringResource(Res.string.shift_work_settings)) }) { select(shiftWork) }
        if (monthPrayers != null)
            AppDropdownMenuItem({ Text(stringResource(Res.string.month_pray_times)) }) {
                select(monthPrayers)
            }
        if (planetaryHours != null)
            AppDropdownMenuItem({ Text(stringResource(Res.string.planetary_hours)) }) {
                select(planetaryHours)
            }
    }
    AppDropdownMenuGroup(index = 1, count = 3) {
        @Composable
        fun actions(items: List<CalendarSwipe>, icon: ImageVector) {
            items.forEach { item ->
                CalendarSwipeMenuItem(item.title, icon.takeIf { showSwipeIcons }, item.preferred, item.onToggle) {
                    select(item.onClick)
                }
            }
        }
        actions(swipeUp, swipeUpOutlinedIcon)
        actions(swipeDown, swipeDownOutlinedIcon)
    }
    AppDropdownMenuGroup(index = 2, count = 3) {
        CalendarDisplayOptions(
            weekNumbers, calendars, secondaryCalendar,
            onWeekNumbersChange = {
                onWeekNumbersChange(it)
                close()
            },
            onSecondaryCalendarChange = {
                onSecondaryCalendarChange(it)
                close()
            },
        )
    }
}

@Composable
private fun CalendarSwipeMenuItem(
    title: StringResource,
    swipeIcon: ImageVector?,
    preferred: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    AppDropdownMenuItem(
        text = { Text(stringResource(title)) },
        trailingIcon = {
            if (swipeIcon != null)
                Box(Modifier.clickable(null, ripple(bounded = false), onClick = onToggle)) {
                    val alpha by animateFloatAsState(if (preferred) 1f else .2f)
                    Icon(swipeIcon, contentDescription = null, tint = LocalContentColor.current.copy(alpha = alpha))
                }
        },
        onClick = onClick,
    )
}

@Composable
private fun CalendarDisplayOptions(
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
