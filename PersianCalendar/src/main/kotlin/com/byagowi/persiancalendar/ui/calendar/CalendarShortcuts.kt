package com.byagowi.persiancalendar.ui.calendar

import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.nativeKeyCode
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.add_event
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.shared.generated.resources.month
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.return_to_today
import com.byagowi.persiancalendar.shared.generated.resources.schedule
import com.byagowi.persiancalendar.shared.generated.resources.search_in_events
import com.byagowi.persiancalendar.shared.generated.resources.week
import com.byagowi.persiancalendar.shared.generated.resources.week_view
import com.byagowi.persiancalendar.shared.generated.resources.year_view
import com.byagowi.persiancalendar.ui.MainActivity
import org.jetbrains.compose.resources.stringResource

internal fun keyboardDay(key: Key, rtl: Boolean, day: Jdn, calendar: Calendar): Jdn? =
    when (key) {
        Key.DirectionLeft -> day + if (rtl) 1 else -1
        Key.DirectionRight -> day + if (rtl) -1 else 1
        Key.DirectionUp -> day - 7
        Key.DirectionDown -> day + 7
        Key.PageUp -> calendar.shiftMonth(day, -1)
        Key.PageDown -> calendar.shiftMonth(day, 1)
        else -> null
    }

@Composable
internal fun CalendarShortcuts(rtl: Boolean) {
    val activity = LocalActivity.current as? MainActivity ?: return
    val day = stringResource(Res.string.day)
    val week = stringResource(Res.string.week)
    val month = stringResource(Res.string.month)
    val title = stringResource(Res.string.calendar)
    val labels =
        mapOf(
            Key.F to stringResource(Res.string.search_in_events),
            Key.T to stringResource(Res.string.return_to_today),
            Key.N to stringResource(Res.string.add_event),
            Key.W to stringResource(Res.string.week_view),
            Key.M to month,
            Key.Y to stringResource(Res.string.year_view),
            Key.A to stringResource(Res.string.schedule),
            Key.DirectionLeft to
                stringResource(
                    if (rtl) Res.string.next_x else Res.string.previous_x,
                    day,
                ),
            Key.DirectionRight to
                stringResource(
                    if (rtl) Res.string.previous_x else Res.string.next_x,
                    day,
                ),
            Key.DirectionUp to stringResource(Res.string.previous_x, week),
            Key.DirectionDown to stringResource(Res.string.next_x, week),
            Key.PageUp to stringResource(Res.string.previous_x, month),
            Key.PageDown to stringResource(Res.string.next_x, month),
        )
    DisposableEffect(activity, title, labels) {
        val group =
            KeyboardShortcutGroup(
                title,
                labels.map { (key, label) ->
                    val ctrl = key == Key.F || key == Key.T || key == Key.N
                    KeyboardShortcutInfo(
                        label,
                        key.nativeKeyCode,
                        if (ctrl) KeyEvent.META_CTRL_ON else 0,
                    )
                },
            )
        activity.calendarShortcuts = group
        onDispose { if (activity.calendarShortcuts === group) activity.calendarShortcuts = null }
    }
}
