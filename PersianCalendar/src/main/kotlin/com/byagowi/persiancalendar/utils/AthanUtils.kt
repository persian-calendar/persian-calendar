package com.byagowi.persiancalendar.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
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
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.entities.PrayTime.Companion.get
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.service.AlarmWorker
import com.byagowi.persiancalendar.service.BroadcastReceivers
import com.byagowi.persiancalendar.service.startAthanNotification
import java.util.GregorianCalendar
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

// https://stackoverflow.com/a/69505596
@Suppress("StringFormatTrivial")
fun Resources.getRawUri(@RawRes rawRes: Int) = "%s://%s/%s/%s".format(
    ContentResolver.SCHEME_ANDROID_RESOURCE, this.getResourcePackageName(rawRes),
    this.getResourceTypeName(rawRes), this.getResourceEntryName(rawRes),
)

fun getAthanUri(context: Context): Uri =
    (context.preferences.getString(PREF_ATHAN_URI, null)?.takeIf { it.isNotEmpty() }
        ?: context.resources.getRawUri(R.raw.special)).toUri()

fun startAthan(context: Context, prayTime: PrayTime, intendedTime: Long?, prayerDay: Jdn? = null) {
    debugLog("Alarms: startAthan for $prayTime")
    if (intendedTime == null) return startAthanBody(context, prayTime)
    // if alarm is off by 15 minutes, just skip
    if (abs(System.currentTimeMillis() - intendedTime).milliseconds > 15.minutes) {
        debugLog("Alarms: skipped $prayTime for being far")
        return
    }

    // If at the of being is disabled by user, skip
    if (prayTime !in getEnabledAlarms(context)) {
        debugLog("Alarms: skipped $prayTime for being not enabled")
        return
    }

    // skips if already called through either WorkManager or AlarmManager
    val preferences = context.preferences
    val lastPlayedAthanKey = preferences.getString(LAST_PLAYED_ATHAN_KEY, null)
    val lastPlayedAthanJdn = preferences.getJdnOrNull(LAST_PLAYED_ATHAN_JDN)
    val today = prayerDay ?: Jdn.today()
    if (lastPlayedAthanJdn == today && lastPlayedAthanKey == prayTime.name) {
        debugLog("Alarms: skipped $prayTime for played already")
        return
    }
    preferences.edit {
        putString(LAST_PLAYED_ATHAN_KEY, prayTime.name)
        putJdn(LAST_PLAYED_ATHAN_JDN, today)
    }

    startAthanBody(context, prayTime)
}

private fun startAthanBody(context: Context, prayTime: PrayTime) {
    runCatching { startAthanNotification(context, prayTime) }.onFailure(logException)
}

fun getEnabledAlarms(context: Context): Set<PrayTime> {
    if (coordinates == null) return emptySet()
    return (context.preferences.getString(PREF_ATHAN_ALARM, null)?.trim() ?: return emptySet())
        .splitFilterNotEmpty(",").mapNotNull { PrayTime.fromName(it) }.toSet()
}

internal fun Double?.validAthanGap() = this?.takeIf { it in -1440.0..1440.0 }

fun scheduleAlarms(context: Context) {
    val enabledAlarms = getEnabledAlarms(context).takeIf { it.isNotEmpty() } ?: return
    val athanGap = (context.preferences.getString(PREF_ATHAN_GAP, null)?.toDoubleOrNull().validAthanGap()
        ?: .0).minutes.inWholeMilliseconds

    val location = coordinates ?: return
    val now = GregorianCalendar()
    val pending = enabledAlarms.toMutableSet()
    // Offsets can move a prayer across midnight in either direction.
    val date = GregorianCalendar(now.timeZone).apply {
        timeInMillis = now.timeInMillis
        add(GregorianCalendar.DATE, -1)
    }
    repeat(4) {
        val times = location.calculatePrayTimes(date)
        val offset = date.prayTimeOffsetMillis()
        enabledAlarms.forEachIndexed { index, prayer ->
            if (prayer !in pending || !times[prayer].value.isFinite()) return@forEachIndexed
            val trigger = prayTimeInMillis(date, times[prayer], offset) - athanGap
            if (trigger >= now.timeInMillis) {
                scheduleAlarm(context, prayer, trigger, index, Jdn(date.toCivilDate()))
                pending.remove(prayer)
            }
        }
        if (pending.isEmpty()) return
        date.add(GregorianCalendar.DATE, 1)
    }
}

private fun scheduleAlarm(context: Context, prayTime: PrayTime, timeInMillis: Long, i: Int, prayerDay: Jdn) {
    val remainedMillis = timeInMillis - System.currentTimeMillis()
    debugLog("Alarms: $prayTime in ${remainedMillis / 60000} minutes")
    if (remainedMillis < 0) return // Don't set alarm in past

    // Schedule in both alarmmanager and workmanager, startAthan has the logic to skip duplicated calls
    run {
        val workerInputData = workDataOf(
            KEY_EXTRA_PRAYER_TIME to timeInMillis,
            KEY_EXTRA_PRAYER_DAY to prayerDay.value,
            KEY_EXTRA_PRAYER to prayTime.name,
        )
        val alarmWorker = OneTimeWorkRequestBuilder<AlarmWorker>()
            .setInitialDelay(remainedMillis, TimeUnit.MILLISECONDS)
            .setInputData(workerInputData)
            .build()
        WorkManager.getInstance(context)
            .beginUniqueWork(ALARM_TAG + i, ExistingWorkPolicy.REPLACE, alarmWorker)
            .enqueue()
    }

    val am = context.getSystemService<AlarmManager>() ?: return
    val pendingIntent = PendingIntent.getBroadcast(
        context, ALARMS_BASE_ID + i,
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
