package com.byagowi.persiancalendar.utils

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.DeviceEventInterval
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.google_calendar_required
import com.byagowi.persiancalendar.shared.generated.resources.install
import com.byagowi.persiancalendar.ui.common.AskForCalendarPermissionDialog
import com.byagowi.persiancalendar.ui.utils.bringMarketPage
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.util.Date
import java.util.GregorianCalendar
import java.util.SimpleTimeZone
import kotlin.time.Duration.Companion.hours

data class AddEventData(
    val beginTime: Date,
    val endTime: Date,
    val allDay: Boolean,
    val description: String?,
) {
    fun asIntent(): Intent =
        Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .withEventTimes(beginTime.time, endTime.time, allDay)
            .also { if (description != null) it.putExtra(CalendarContract.Events.DESCRIPTION, description) }

    companion object {
        fun fromJdn(jdn: Jdn, mainCalendar: Calendar, calendarText: CalendarText): AddEventData {
            val utc = SimpleTimeZone(0, "UTC")
            return AddEventData(
                beginTime = DeviceEventInterval.startOfDay(jdn.toCivilDate(), utc).time,
                endTime = DeviceEventInterval.startOfDay((jdn + 1).toCivilDate(), utc).time,
                allDay = true,
                description = calendarText.dayTitleSummary(jdn, jdn on mainCalendar),
            )
        }

        // Used in widget, turns 5:45 to 6:00-7:00 and 6:05 to 6:30-7:30
        fun upcoming(): AddEventData {
            val begin = GregorianCalendar()
            val wasAtFirstHalf = begin[GregorianCalendar.MINUTE] < 30
            begin[GregorianCalendar.MINUTE] = 0
            begin[GregorianCalendar.SECOND] = 0
            begin[GregorianCalendar.MILLISECOND] = 0
            begin.timeInMillis += (if (wasAtFirstHalf) .5 else 1.0).hours.inWholeMilliseconds
            val end = Date(begin.time.time)
            end.time += 1.hours.inWholeMilliseconds
            return AddEventData(
                beginTime = begin.time,
                endTime = end,
                allDay = false,
                description = null,
            )
        }
    }
}

private class AddEventContract : ActivityResultContract<AddEventData, Void?>() {
    override fun parseResult(resultCode: Int, intent: Intent?): Void? = null

    override fun createIntent(context: Context, input: AddEventData) = input.asIntent()
}

@Composable
fun addEvent(
    refreshCalendar: () -> Unit,
    snackbarHostState: SnackbarHostState,
): (AddEventData) -> Unit {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val addEvent =
        rememberLauncherForActivityResult(AddEventContract()) {
            refreshCalendarAfterActivityResult(lifecycle, refreshCalendar)
        }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var addEventData by remember { mutableStateOf<AddEventData?>(null) }

    addEventData?.let { data ->
        val googleCalendarRequiredString = stringResource(Res.string.google_calendar_required)
        val installButtonString = stringResource(Res.string.install)
        AskForCalendarPermissionDialog { isGranted ->
            refreshCalendarAfterActivityResult(lifecycle, refreshCalendar)
            if (isGranted)
                runCatching { addEvent.launch(data) }.onFailure(logException).onFailure {
                    coroutineScope.launch {
                        if (snackbarHostState.showSnackbar(
                                message = googleCalendarRequiredString,
                                duration = SnackbarDuration.Long,
                                actionLabel = installButtonString,
                                withDismissAction = true,
                            ) == SnackbarResult.ActionPerformed
                        )
                            context.bringMarketPage("com.google.android.calendar")
                    }
                }
            addEventData = null
        }
    }

    return { addEventData = it }
}

internal fun Intent.withOccurrence(event: CalendarEvent.DeviceCalendarEvent): Intent =
    putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.interval.beginMillis)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.interval.endMillis)

private class ViewEventContract :
    ActivityResultContract<CalendarEvent.DeviceCalendarEvent, Void?>() {
    override fun parseResult(resultCode: Int, intent: Intent?): Void? = null

    override fun createIntent(context: Context, input: CalendarEvent.DeviceCalendarEvent): Intent {
        return Intent(Intent.ACTION_VIEW)
            .setData(
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, input.id),
            ).withOccurrence(input)
    }
}

@Composable
fun viewEvent(refreshCalendar: () -> Unit): (CalendarEvent.DeviceCalendarEvent) -> Unit {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val launcher =
        rememberLauncherForActivityResult(ViewEventContract()) {
            refreshCalendarAfterActivityResult(lifecycle, refreshCalendar)
        }
    val context = LocalContext.current
    return { event ->
        launcher
            .runCatching { launcher.launch(event) }
            .onFailure {
                showUnsupportedActionToast(context)
            }.onFailure(logException)
    }
}

// Normal activity results arrive before RESUMED. The provider's resume load already covers those;
// only a result delivered without leaving the resumed screen needs a separate invalidation.
internal fun refreshCalendarAfterActivityResult(lifecycle: Lifecycle, refreshCalendar: () -> Unit) {
    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) refreshCalendar()
}
