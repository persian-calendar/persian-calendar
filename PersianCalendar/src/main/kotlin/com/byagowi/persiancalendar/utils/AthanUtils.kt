package com.byagowi.persiancalendar.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Resources
import android.net.Uri
import androidx.annotation.RawRes
import androidx.core.app.AlarmManagerCompat
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.byagowi.persiancalendar.ALARMS_BASE_ID
import com.byagowi.persiancalendar.ALARM_TAG
import com.byagowi.persiancalendar.BROADCAST_ALARM
import com.byagowi.persiancalendar.KEY_EXTRA_PRAYER
import com.byagowi.persiancalendar.KEY_EXTRA_PRAYER_DAY
import com.byagowi.persiancalendar.KEY_EXTRA_PRAYER_TIME
import com.byagowi.persiancalendar.LAST_PLAYED_ATHAN_JDN
import com.byagowi.persiancalendar.LAST_PLAYED_ATHAN_KEY
import com.byagowi.persiancalendar.PREF_ATHAN_ALARM
import com.byagowi.persiancalendar.PREF_ATHAN_GAP
import com.byagowi.persiancalendar.PREF_ATHAN_URI
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.entities.get
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.global.asrMethod
import com.byagowi.persiancalendar.global.calculationMethod
import com.byagowi.persiancalendar.global.highLatitudesMethod
import com.byagowi.persiancalendar.global.midnightMethod
import com.byagowi.persiancalendar.service.AlarmWorker
import com.byagowi.persiancalendar.service.BroadcastReceivers
import com.byagowi.persiancalendar.service.startAthanNotification
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.MidnightMethod
import java.util.GregorianCalendar
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

// https://stackoverflow.com/a/69505596
@Suppress("StringFormatTrivial")
fun Resources.getRawUri(@RawRes rawRes: Int) =
    "%s://%s/%s/%s".format(
        ContentResolver.SCHEME_ANDROID_RESOURCE, this.getResourcePackageName(rawRes),
        this.getResourceTypeName(rawRes), this.getResourceEntryName(rawRes),
    )

fun getAthanUri(context: Context): Uri =
    (context.preferences.getString(PREF_ATHAN_URI, null)?.takeIf { it.isNotEmpty() }
        ?: context.resources.getRawUri(R.raw.special)).toUri()

private val deliveryGrace = 15.minutes

internal fun shouldRecoverPrayer(trigger: Long, scheduled: Long?, now: Long): Boolean =
    trigger == scheduled && now - trigger in 0L..deliveryGrace.inWholeMilliseconds

fun startAthan(context: Context, prayTime: PrayTime, intendedTime: Long?, prayerDay: Jdn? = null) {
    debugLog("Alarms: startAthan for $prayTime")
    if (intendedTime == null) return startAthanBody(context, prayTime)
    // if alarm is off by 15 minutes, just skip
    if (abs(System.currentTimeMillis() - intendedTime).milliseconds > deliveryGrace) {
        debugLog("Alarms: skipped $prayTime for being far")
        return
    }

    // If at the of being is disabled by user, skip
    if (prayTime !in getEnabledAlarms(context)) {
        debugLog("Alarms: skipped $prayTime for being not enabled")
        return
    }

    // Cancellation can race with an alarm or worker already dispatched at the old location.
    if (prayerDay != null) {
        val times = context.appSettings.location.coordinates?.calculatePrayTimes(prayerDay.toGregorianCalendar()) ?: return
        if (!times[prayTime].value.isFinite()) return
    }

    // skips if already called through either WorkManager or AlarmManager
    val day = prayerDay ?: Jdn.today()
    val delivered = context.getSharedPreferences("delivered-prayers", Context.MODE_PRIVATE)
    if (claimPrayer(delivered, context.preferences, prayTime, day))
        startAthanBody(
            context,
            prayTime,
        )
}

@Synchronized
internal fun claimPrayer(
    delivered: SharedPreferences, previous: SharedPreferences, prayer: PrayTime, day: Jdn,
): Boolean {
    if (delivered.getJdnOrNull(prayer.name) == day) return false
    if (prayer.name !in delivered && previous.getString(
            LAST_PLAYED_ATHAN_KEY,
            null,
        ) == prayer.name &&
        previous.getJdnOrNull(LAST_PLAYED_ATHAN_JDN) == day
    )
        return false
    delivered.edit { putJdn(prayer.name, day) }
    return true
}

private fun startAthanBody(context: Context, prayTime: PrayTime) {
    runCatching { startAthanNotification(context, prayTime) }.onFailure(logException)
}

fun getEnabledAlarms(context: Context): Set<PrayTime> {
    if (context.appSettings.location.coordinates == null) return emptySet()
    return (context.preferences.getString(PREF_ATHAN_ALARM, null)?.trim() ?: return emptySet())
        .splitFilterNotEmpty(",")
        .mapNotNull { PrayTime.fromName(it) }
        .toSet()
}

internal fun Double?.validAthanGap() = this?.takeIf { it in -1440.0..1440.0 }

internal data class PrayerSchedule(
    val day: Jdn,
    val zone: String,
    val offset: Int,
    val location: Coordinates?,
    val prayers: Set<PrayTime>,
    val gapMillis: Long,
    val method: CalculationMethod,
    val asr: AsrMethod,
    val highLatitudes: HighLatitudesMethod,
    val midnight: MidnightMethod,
    val exactAccess: Boolean,
) {
    // The deadline belongs to the installed alarms, not the inputs used for equality.
    var nextTriggerMillis = Long.MAX_VALUE

    fun needsRefresh(previous: PrayerSchedule?, nowMillis: Long, force: Boolean = false) =
        force || previous == null || this != previous || nowMillis >= previous.nextTriggerMillis
}

// Keep this process-local so a cold start always restores the platform alarms.
private var lastSchedule: PrayerSchedule? = null

@Synchronized
fun scheduleAlarms(context: Context, force: Boolean = false) {
    val enabledAlarms = getEnabledAlarms(context)
    val athanGap =
        (context.preferences
            .getString(PREF_ATHAN_GAP, null)
            ?.toDoubleOrNull()
            .validAthanGap()
            ?: .0).minutes.inWholeMilliseconds
    val location = context.appSettings.location.coordinates
    val now = GregorianCalendar()
    val schedule =
        PrayerSchedule(
            Jdn(now.toCivilDate()), now.timeZone.id, now.prayTimeOffsetMillis(),
            location, enabledAlarms, athanGap, calculationMethod, asrMethod,
            highLatitudesMethod, midnightMethod, enabledAlarms.isNotEmpty() && canScheduleExactAlarms(context),
        )
    val nowMillis = now.timeInMillis
    if (!schedule.needsRefresh(lastSchedule, nowMillis, force)) return
    lastSchedule = null
    val scheduleState = context.getSharedPreferences("scheduled-prayers", Context.MODE_PRIVATE)
    // Older versions assigned these same numeric slots by selection order.
    val previousSlots =
        scheduleState.getStringSet("slots", null)
            ?: PrayTime.entries.indices
                .map(Int::toString)
                .toSet()
    val nextTriggers = mutableMapOf<String, Long>()
    // Offsets can move a prayer across midnight in either direction.
    val date =
        GregorianCalendar(now.timeZone).apply {
            timeInMillis = nowMillis
            add(GregorianCalendar.DATE, -1)
        }
    for (dayOffset in 0..<4) {
        if (nextTriggers.size == enabledAlarms.size || location == null) break
        val times =
            location.calculatePrayTimes(
                date, schedule.method, schedule.asr, schedule.highLatitudes, schedule.midnight,
            )
        val offset = date.prayTimeOffsetMillis()
        val day = Jdn(date.toCivilDate())
        for (prayer in enabledAlarms) {
            val slot = prayer.ordinal.toString()
            if (slot in nextTriggers || !times[prayer].value.isFinite()) continue
            val trigger = prayTimeInMillis(date, times[prayer], offset) - athanGap
            if (trigger > nowMillis) {
                scheduleAlarm(context, prayer, trigger, day)
                nextTriggers[slot] = trigger
            } else {
                // Both delivery paths can race recovery, so use the same atomic claim.
                val scheduled = scheduleState.getLong(slot, 0L).takeIf { it != 0L }
                if (shouldRecoverPrayer(trigger, scheduled, nowMillis)) startAthan(context, prayer, trigger, day)
            }
        }
        date.add(GregorianCalendar.DATE, 1)
    }
    val manager = context.getSystemService<AlarmManager>()
    val removedSlots = previousSlots - nextTriggers.keys
    for (slot in removedSlots) {
        WorkManager.getInstance(context).cancelUniqueWork(ALARM_TAG + slot)
        val intent = Intent(context, BroadcastReceivers::class.java).setAction(BROADCAST_ALARM)
        PendingIntent
            .getBroadcast(
                context, ALARMS_BASE_ID + slot.toInt(), intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )?.let { manager?.cancel(it) }
    }
    scheduleState.edit {
        putStringSet("slots", nextTriggers.keys)
        removedSlots.forEach { remove(it) }
        nextTriggers.forEach { [slot, trigger] -> putLong(slot, trigger) }
    }
    schedule.nextTriggerMillis = nextTriggers.values.minOrNull() ?: Long.MAX_VALUE
    lastSchedule = schedule
}

private fun scheduleAlarm(
    context: Context,
    prayTime: PrayTime,
    timeInMillis: Long,
    prayerDay: Jdn,
) {
    // The trigger can pass between selecting the occurrence and enqueueing it.
    val remainedMillis = (timeInMillis - System.currentTimeMillis()).coerceAtLeast(0L)
    debugLog("Alarms: $prayTime in ${remainedMillis / 60000} minutes")

    // Schedule in both alarmmanager and workmanager, startAthan has the logic to skip duplicated calls
    run {
        val workerInputData =
            workDataOf(
                KEY_EXTRA_PRAYER_TIME to timeInMillis,
                KEY_EXTRA_PRAYER_DAY to prayerDay.value,
                KEY_EXTRA_PRAYER to prayTime.name,
            )
        val alarmWorker =
            OneTimeWorkRequestBuilder<AlarmWorker>()
                .setInitialDelay(remainedMillis, TimeUnit.MILLISECONDS)
                .setInputData(workerInputData)
                .build()
        WorkManager
            .getInstance(context)
            .beginUniqueWork(ALARM_TAG + prayTime.ordinal, ExistingWorkPolicy.REPLACE, alarmWorker)
            .enqueue()
    }

    val am = context.getSystemService<AlarmManager>() ?: return
    val pendingIntent =
        PendingIntent.getBroadcast(
            context, ALARMS_BASE_ID + prayTime.ordinal,
            Intent(context, BroadcastReceivers::class.java)
                .putExtra(KEY_EXTRA_PRAYER, prayTime.name)
                .putExtra(KEY_EXTRA_PRAYER_TIME, timeInMillis)
                .putExtra(KEY_EXTRA_PRAYER_DAY, prayerDay.value)
                .setAction(BROADCAST_ALARM),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    scheduleWithExactAlarmFallback(
        canScheduleExact = { AlarmManagerCompat.canScheduleExactAlarms(am) },
        scheduleExact = {
            AlarmManagerCompat.setExactAndAllowWhileIdle(
                am, AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent,
            )
        },
        scheduleInexact = {
            AlarmManagerCompat.setAndAllowWhileIdle(
                am, AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent,
            )
        },
        onPermissionFailure = logException,
    )
}
