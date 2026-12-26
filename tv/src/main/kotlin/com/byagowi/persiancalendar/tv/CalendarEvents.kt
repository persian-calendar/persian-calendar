package com.byagowi.persiancalendar.tv

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.CancellationSignal
import android.provider.CalendarContract
import android.provider.CalendarContract.Instances
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import com.byagowi.persiancalendar.shared.R as SharedR
import java.util.TimeZone

private const val dayMillis = 86_400_000L
private val epoch = Jdn(Calendar.GREGORIAN, 1970, 1, 1)
private val utc = TimeZone.getTimeZone("UTC")
private val eventOrder = compareBy<CalendarEntry>({ it.day.value }, { !it.holiday })
private fun Jdn.utcStart() = (this - epoch) * dayMillis

// All-day timestamps describe UTC dates even when the device is west of Greenwich.
internal fun eventDay(time: Long, allDay: Boolean, zone: TimeZone) =
    dayInZone(time, if (allDay) utc else zone)

private suspend fun Context.deviceEntries(
    first: Jdn,
    last: Jdn,
    zone: TimeZone,
    signal: CancellationSignal,
): List<CalendarEntry> {
    val permission = checkSelfPermission(Manifest.permission.READ_CALENDAR)
    if (permission != PackageManager.PERMISSION_GRANTED) return emptyList()
    if (packageManager.resolveContentProvider(CalendarContract.AUTHORITY, 0) == null) return emptyList()
    val uri = Instances.CONTENT_URI.buildUpon().apply {
        ContentUris.appendId(this, (first - 1).utcStart())
        ContentUris.appendId(this, (last + 2).utcStart())
    }.build()
    val columns = arrayOf(Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY)
    val context = currentCoroutineContext()
    val cursor = contentResolver.query(
        uri, columns, "${Instances.VISIBLE} = 1", null, Instances.BEGIN, signal,
    ) ?: return emptyList()
    return cursor.use {
        buildList {
            while (cursor.moveToNext()) {
                context.ensureActive()
                val title = cursor.getString(0)?.takeIf(String::isNotBlank)
                    ?: getString(R.string.cal_untitled)
                val begin = cursor.getLong(1)
                val end = cursor.getLong(2)
                val allDay = cursor.getInt(3) != 0
                val start = eventDay(begin, allDay, zone)
                val finish = eventDay(maxOf(begin, end - 1), allDay, zone)
                val days = maxOf(start.value, first.value)..minOf(finish.value, last.value)
                for (number in days) {
                    val day = Jdn(number)
                    val time = begin.takeIf { day == start && !allDay }
                    add(CalendarEntry(day, title, time = time))
                }
            }
        }
    }
}

@Composable
internal fun calendarEntries(
    state: TvState,
    first: Jdn,
    last: Jdn,
): List<CalendarEntry> {
    val context = LocalContext.current
    val zone = state.zone
    val holidays = state.showHolidays
    val other = state.showEvents
    val device = state.deviceEvents
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return key(first, last, holidays, other, device, zone, lifecycle) {
        val signal = remember { if (device) CancellationSignal() else null }
        DisposableEffect(Unit) { onDispose { signal?.cancel() } }
        val entries by produceState(emptyList<CalendarEntry>()) {
            val builtIn = withContext(Dispatchers.Default) {
                iranEvents(first, last, holidays, other, zone.id == "Asia/Tehran")
                    .sortedWith(eventOrder)
            }
            value = builtIn
            if (signal == null) return@produceState
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                value = withContext(Dispatchers.IO) {
                    val personal = runCatching {
                        context.deviceEntries(first, last, zone, signal)
                    }.getOrElse {
                        currentCoroutineContext().ensureActive()
                        if (!signal.isCanceled) Log.w("Calendar", "Could not read device events", it)
                        emptyList()
                    }
                    if (personal.isEmpty()) builtIn else (builtIn + personal).sortedWith(eventOrder)
                }
            }
        }
        entries
    }
}

@Composable
internal fun AddEventAction(day: Jdn, modifier: Modifier) {
    val context = LocalContext.current
    val intent by produceState<Intent?>(null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).takeIf {
                    it.resolveActivity(context.packageManager) != null
                }
            }.getOrNull()
        }
    }
    val insert = intent ?: return
    TvAction(stringResource(SharedR.string.add_event), modifier) {
        runCatching {
            context.startActivity(
                Intent(insert)
                    .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, day.utcStart())
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, (day + 1).utcStart()),
            )
        }.onFailure {
            Toast.makeText(context, SharedR.string.not_supported_action, Toast.LENGTH_SHORT).show()
        }
    }
}
