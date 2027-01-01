@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.byagowi.persiancalendar.app

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.uikit.LocalUIViewController
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.phone_calendar_required
import com.byagowi.persiancalendar.ui.common.AppDialog
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import platform.EventKit.EKAuthorizationStatusFullAccess
import platform.EventKit.EKEntityType.EKEntityTypeEvent
import platform.EventKit.EKEvent
import platform.EventKit.EKEventStore
import platform.EventKit.EKEventStoreChangedNotification
import platform.EventKitUI.EKEventEditViewAction
import platform.EventKitUI.EKEventEditViewController
import platform.EventKitUI.EKEventEditViewDelegateProtocol
import platform.EventKitUI.EKEventViewController
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSError
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UINavigationController
import platform.darwin.NSObject

private const val eventsKey = "deviceEvents"

private fun hasAccess() = EKEventStore.authorizationStatusForEntityType(EKEntityTypeEvent) == EKAuthorizationStatusFullAccess

@Suppress("DEPRECATION")
private fun EKEventStore.requestAccess(result: (Boolean) -> Unit) {
    val callback: (Boolean, NSError?) -> Unit = { granted, _ ->
        NSOperationQueue.mainQueue.addOperationWithBlock { result(granted) }
    }
    if (NSProcessInfo.processInfo.operatingSystemVersion.useContents { majorVersion >= 17 }) {
        requestFullAccessToEventsWithCompletion(callback)
    } else {
        requestAccessToEntityType(EKEntityTypeEvent, completion = callback)
    }
}

private class EventEditorDelegate(val refresh: () -> Unit) : NSObject(), EKEventEditViewDelegateProtocol {
    override fun eventEditViewController(
        controller: EKEventEditViewController,
        didCompleteWithAction: EKEventEditViewAction,
    ) {
        controller.dismissViewControllerAnimated(true, completion = null)
        refresh()
    }
}

private fun Jdn.localDate(hour: Int): NSDate? {
    val date = toCivilDate()
    val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
    calendar.timeZone = NSTimeZone.localTimeZone
    return calendar.dateFromComponents(
        NSDateComponents().apply {
            year = date.year.toLong()
            month = date.month.toLong()
            day = date.dayOfMonth.toLong()
            this.hour = hour.toLong()
        }
    )
}

@Composable
internal fun DeviceCalendar(state: CalendarState) {
    val presenter = LocalUIViewController.current
    val store = remember { EKEventStore() }
    var refresh by remember { mutableIntStateOf(0) }
    var denied by remember { mutableStateOf(false) }

    fun enable(enabled: Boolean) {
        state.showDeviceEvents = enabled
        setItem(eventsKey, enabled.toString())
        if (!enabled) state.deviceEvents = emptyMap()
    }
    // EventKit holds its edit delegate weakly.
    val editorDelegate = remember { EventEditorDelegate { refresh++ } }
    DisposableEffect(state, presenter) {
        state.createDeviceEvent = create@{ day, hour ->
            if (!hasAccess()) {
                enable(false)
                denied = true
                return@create
            }
            val start = day.localDate(hour ?: 0) ?: return@create
            val end =
                if (hour == null)
                    (day + 1).localDate(0) ?: return@create
                else
                    NSDate.dateWithTimeIntervalSince1970(start.timeIntervalSince1970 + 3600)
            val draft = EKEvent.eventWithEventStore(store)
            draft.startDate = start
            draft.endDate = end
            draft.allDay = hour == null
            val editor = EKEventEditViewController()
            editor.eventStore = store
            editor.event = draft
            editor.editViewDelegate = editorDelegate
            presenter.presentViewController(editor, animated = true, completion = null)
        }
        state.showDeviceEvents = getItem(eventsKey) == "true" && hasAccess()
        state.calendarAccess = { enabled ->
            if (!enabled || hasAccess())
                enable(enabled)
            else
                store.requestAccess { granted ->
                    denied = !granted
                    enable(granted)
                }
        }
        val center = NSNotificationCenter.defaultCenter
        val observers =
            listOf(EKEventStoreChangedNotification, UIApplicationDidBecomeActiveNotification).map {
                center.addObserverForName(it, null, NSOperationQueue.mainQueue) {
                    if (state.showDeviceEvents && !hasAccess()) enable(false)
                    refresh++
                }
            }
        onDispose {
            state.deviceEvents = emptyMap()
            state.calendarAccess = null
            state.createDeviceEvent = null
            observers.forEach { center.removeObserver(it) }
        }
    }
    if (denied)
        AppDialog(
            onDismissRequest = { denied = false },
            confirmButton = { TextButton({ denied = false }) { Text(stringResource(Res.string.accept)) } },
        ) { Text(stringResource(Res.string.phone_calendar_required)) }
    if (!state.showDeviceEvents) return
    val month = (state.visibleEventsDay ?: state.selected).value.floorDiv(30L)
    DisposableEffect(month, refresh) {
        state.eventsLoading = true
        onDispose { state.eventsLoading = false }
    }
    LaunchedEffect(month, refresh) {
        val anchor = Jdn(month * 30)
        val events =
            withContext(Dispatchers.Default) {
                store.eventsAround(anchor) { event ->
                    if (hasAccess()) {
                        val details = EKEventViewController()
                        details.event = event
                        details.allowsEditing = false
                        details.allowsCalendarPreview = false
                        presenter.presentViewController(UINavigationController(details), animated = true, completion = null)
                    }
                }
            }
        if (state.showDeviceEvents && hasAccess()) state.deviceEvents = events
        state.eventsLoading = false
    }
}

private fun EKEventStore.eventsAround(anchor: Jdn, open: (EKEvent) -> Unit): Map<Jdn, List<DeviceEvent>> {
    val first = anchor - 366
    val last = anchor + 396

    fun date(day: Jdn) = NSDate.dateWithTimeIntervalSince1970(day.utcStart() / 1000.0)
    val predicate = predicateForEventsWithStartDate(date(first - 1), date(last + 2), calendars = null)
    val zone = NSTimeZone.localTimeZone

    fun localMillis(millis: Long): Long {
        val offset = zone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(millis / 1000.0))
        return millis + offset * 1000
    }
    val result = mutableMapOf<Jdn, MutableList<DeviceEvent>>()
    val events = eventsMatchingPredicate(predicate).filterIsInstance<EKEvent>().sortedBy { it.startDate?.timeIntervalSince1970 }
    for (event in events) {
        val start =
            event.startDate
                ?.timeIntervalSince1970
                ?.times(1000)
                ?.toLong() ?: continue
        val end =
            event.endDate
                ?.timeIntervalSince1970
                ?.times(1000)
                ?.toLong() ?: start
        val title = event.title?.takeIf { it.isNotBlank() } ?: event.calendar?.title.orEmpty()
        result.addOccurrence(first, last, start, end, event.allDay, title, ::localMillis) { open(event) }
    }
    return result
}
