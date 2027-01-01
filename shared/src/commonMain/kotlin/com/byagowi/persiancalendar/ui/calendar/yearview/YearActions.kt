package com.byagowi.persiancalendar.ui.calendar.yearview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.rememberCoroutineScope
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowDownIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.keyboardArrowUpIcon
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun RowScope.YearActions(
    visible: Boolean,
    list: LazyListState?,
    scale: MutableFloatState?,
    resetCalendar: () -> Unit,
) {
    val scope = rememberCoroutineScope()

    fun jump(command: YearViewCommand) {
        scope.launch { command.execute(list, scale) }
    }
    val selecting = yearViewIsInYearSelection(scale)
    AnimatedVisibility(visible) {
        TodayActionButton(yearViewOffset(list) != 0 && !selecting) {
            resetCalendar()
            jump(YearViewCommand.TodayMonth)
        }
    }
    val year = stringResource(Res.string.year)
    AnimatedVisibility(visible && !selecting) {
        AppIconButton(keyboardArrowDownIcon, stringResource(Res.string.next_x, year)) {
            jump(YearViewCommand.NextMonth)
        }
    }
    AnimatedVisibility(visible && !selecting) {
        AppIconButton(keyboardArrowUpIcon, stringResource(Res.string.previous_x, year)) {
            jump(YearViewCommand.PreviousMonth)
        }
    }
}

fun yearSubtitle(
    today: Jdn,
    calendar: Calendar,
    other: Calendar?,
    numeral: Numeral,
    offset: Int,
    selecting: Boolean,
    alwaysShow: Boolean = false,
    format: (String, String) -> String = { year, range -> "$year ($range)" },
): String {
    if (!alwaysShow && (offset == 0 || selecting)) return ""
    val year = (today on calendar).year + offset
    val title = numeral.format(year)
    return if (other == null) title else format(title, otherCalendarFormat(year, calendar, other, numeral))
}
