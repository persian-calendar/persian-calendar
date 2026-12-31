package com.byagowi.persiancalendar.web

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.month_pray_times
import com.byagowi.persiancalendar.shared.generated.resources.planetary_hours
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_settings
import com.byagowi.persiancalendar.shared.generated.resources.year_view
import com.byagowi.persiancalendar.ui.astronomy.SkyAction
import com.byagowi.persiancalendar.ui.calendar.CalendarDisplayOptions
import com.byagowi.persiancalendar.ui.calendar.CalendarSwipeMenuItem
import com.byagowi.persiancalendar.ui.calendar.SwipeDownAction
import com.byagowi.persiancalendar.ui.calendar.SwipeUpAction
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuGroup
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.OverflowMenu
import com.byagowi.persiancalendar.ui.icons.material.outlined.swipeDownOutlinedIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.swipeUpOutlinedIcon
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

enum class CalendarView(val title: StringResource, val page: String? = null) {
    Shifts(Res.string.shift_work_settings),
    Prayers(Res.string.month_pray_times),
    PlanetaryHours(Res.string.planetary_hours),
    Schedule(SwipeUpAction.Schedule.titleRes, "schedule"),
    WeekView(SwipeUpAction.WeekView.titleRes, "week"),
    MonthView(SwipeDownAction.MonthView.titleRes, "month"),
    YearView(SwipeDownAction.YearView.titleRes, "year"),
}

private val upViews = listOf(CalendarView.Schedule, CalendarView.WeekView)
private val downViews = listOf(CalendarView.MonthView, CalendarView.YearView)

class CalendarOptions {
    var dialog by mutableStateOf<CalendarView?>(null)
    var secondary by mutableStateOf(getItem("secondary") == "true")
    internal var shifts by mutableStateOf(readShifts())
    private var up by mutableStateOf(getItem("swipeUp") ?: SwipeUpAction.entries.first().name)
    private var down by mutableStateOf(getItem("swipeDown") ?: SwipeDownAction.entries.first().name)

    fun preferred(item: CalendarView) = item.name == if (item in upViews) up else down

    fun toggleSwipe(item: CalendarView) {
        val name = if (preferred(item)) "None" else item.name
        if (item in upViews) {
            up = name
            setItem("swipeUp", name)
        } else {
            down = name
            setItem("swipeDown", name)
        }
    }

    fun swipe(state: CalendarState, upwards: Boolean) {
        val items = if (upwards) upViews else downViews
        val view = items.firstOrNull(::preferred)
        if (view != null) state.openCalendarView(view) else state.selected += if (upwards) -7 else 7
    }
}

@Composable
internal fun CalendarTitle(state: CalendarState) {
    val date = state.selected on state.mainCalendar
    val secondary = state.calendarOrder[1].takeIf { state.calendarOptions.secondary }
    Column(
        Modifier.clickable(onClickLabel = stringResource(Res.string.year_view)) {
            state.openCalendarView(CalendarView.YearView)
        }.widthIn(max = 160.dp).padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(if (secondary == null) date.monthName() else "${date.monthName()} ${date.year.num()}",
            style = MaterialTheme.typography.titleLarge, maxLines = 1)
        Text(if (secondary == null) date.year.num() else state.secondaryTitle(secondary),
            style = MaterialTheme.typography.titleMedium, maxLines = 1)
    }
}

private fun CalendarState.secondaryTitle(secondary: Calendar): String {
    val start = Jdn(mainCalendar.getMonthStartFromMonthsDistance(selected, 0))
    val end = Jdn(mainCalendar.getMonthStartFromMonthsDistance(selected, 1)) - 1
    val from = (if (selected == current) start else selected) on secondary
    val to = (if (selected == current) end else selected) on secondary
    val distance = (to.year - from.year) * 12 + to.month - from.month
    val names = monthNames(secondary)
    return (0..distance).joinToString("–") { offset ->
        val month = (from.month - 1 + offset) % 12
        val year = if (month == 11 || offset == distance) " " + (from.year + (from.month - 1 + offset) / 12).num() else ""
        names[month] + year
    }
}

@Composable
internal fun CalendarMenu(state: CalendarState) {
    val options = state.calendarOptions
    OverflowMenu(grouped = true) { close ->
        @Composable
        fun item(view: CalendarView, swipe: Boolean = false) {
            val select = {
                close()
                state.openCalendarView(view)
            }
            if (swipe) CalendarSwipeMenuItem(
                view.title, if (view in upViews) swipeUpOutlinedIcon else swipeDownOutlinedIcon,
                preferred = options.preferred(view),
                onToggle = { options.toggleSwipe(view) },
                onClick = select,
            ) else AppDropdownMenuItem({ Text(stringResource(view.title)) }, onClick = select)
        }
        AppDropdownMenuGroup(index = 0, count = 3) {
            AppDropdownMenuItem({ Text(stringResource(Res.string.select_date)) }) {
                close()
                state.picking = true
            }
            item(CalendarView.Shifts)
            if (state.savedLocation != null) {
                item(CalendarView.Prayers)
                if (state.zodiac) item(CalendarView.PlanetaryHours)
            }
        }
        AppDropdownMenuGroup(index = 1, count = 3) {
            upViews.forEach { item(it, swipe = true) }
            downViews.forEach { item(it, swipe = true) }
        }
        AppDropdownMenuGroup(index = 2, count = 3) {
            CalendarDisplayOptions(
                weekNumbers = state.weekNumbers,
                calendars = state.calendarOrder,
                secondaryCalendar = state.calendarOrder[1].takeIf { options.secondary },
                onWeekNumbersChange = {
                    state.weekNumbers = it
                    setItem("weeks", it.toString())
                    close()
                },
            ) { calendar ->
                options.secondary = calendar != null
                setItem("secondary", options.secondary.toString())
                if (calendar != null) {
                    state.calendarOrder = listOf(state.mainCalendar, calendar) + (state.calendarOrder.drop(1) - calendar)
                    setItem("calendarOrder", state.calendarOrder.joinToString(",") { it.name })
                }
                close()
            }
        }
    }
    val close = { options.dialog = null }
    when (options.dialog) {
        CalendarView.Shifts -> ShiftDialog(state, close)
        CalendarView.PlanetaryHours -> {
            val offset = (state.location[2] * 3600000).toLong()
            val now = remember { Clock.System.now().toEpochMilliseconds() }
            val millis = now + (state.selected - (now + offset).date()) * dayMillis
            SkyDialog(SkyAction.PlanetaryHours, state, millis, offset, close)
        }
        CalendarView.Prayers -> PrayerDialog(state, close)
        else -> Unit
    }
}
