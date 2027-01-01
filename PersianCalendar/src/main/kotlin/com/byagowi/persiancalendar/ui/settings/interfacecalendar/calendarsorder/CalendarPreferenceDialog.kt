package com.byagowi.persiancalendar.ui.settings.interfacecalendar.calendarsorder

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.edit
import com.byagowi.persiancalendar.PREF_CALENDARS_PRIORITY_OPENED_ONCE
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.PREF_OTHER_CALENDARS_KEY
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.utils.performHapticFeedbackVirtualKey
import com.byagowi.persiancalendar.ui.utils.safePerformHapticFeedback
import com.byagowi.persiancalendar.utils.preferences

@Composable
fun CalendarPreferenceDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val language = LocalCalendarText.current.language
    val enabledCalendars = LocalCalendars.current.enabledCalendars
    val view = LocalView.current
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        context.preferences.edit { putBoolean(PREF_CALENDARS_PRIORITY_OPENED_ONCE, true) }
    }
    CalendarOrderDialog(
        initial = enabledCalendars,
        available = Calendar.entries.filter { it != Calendar.NEPALI || language.showNepaliCalendar },
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        rotate = { view.rotation = it },
        onTick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                view.safePerformHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK)
            }
        },
        onStart = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                view.safePerformHapticFeedback(HapticFeedbackConstants.DRAG_START)
            } else {
                view.performHapticFeedbackVirtualKey()
            }
        },
        onStop = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.safePerformHapticFeedback(HapticFeedbackConstants.GESTURE_END)
            }
        },
    ) { result ->
        context.preferences.edit {
            putString(PREF_MAIN_CALENDAR_KEY, result.first().name)
            putString(PREF_OTHER_CALENDARS_KEY, result.drop(1).joinToString(",") { it.name })
        }
    }
}
