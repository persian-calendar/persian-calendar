package com.byagowi.persiancalendar.tv

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import androidx.core.content.getSystemService
import kotlin.time.Duration.Companion.minutes
import com.byagowi.persiancalendar.shared.R as SharedR

internal const val PRAYER_ALERTS = "prayers.enabled"
private const val CHANNEL = "prayers.alerts"
private const val TRIGGER = "prayers.trigger"
private const val ALARM = "com.byagowi.persiancalendar.tv.PRAYER"

class PrayerAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ALARM, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> schedulePrayerAlerts(context)
        }
    }
}

internal fun Context.canShowPrayerAlerts(): Boolean {
    val manager = getSystemService<NotificationManager>() ?: return false
    return manager.areNotificationsEnabled() && (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
        manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE)
}

internal fun schedulePrayerAlerts(context: Context, now: Long = System.currentTimeMillis()): Boolean =
    runCatching {
        val alarms = context.getSystemService<AlarmManager>() ?: return false
        val intent = Intent(context, PrayerAlertReceiver::class.java).setAction(ALARM)
        val prefs = context.tvPrefs
        val enabled = prefs.getStringSet(PRAYER_ALERTS, null).orEmpty()
        val trigger = prefs.getLong(TRIGGER, 0L)
        val location = if (enabled.isEmpty()) null else prefs.location()
        if (location == null || !context.canShowPrayerAlerts()) {
            PendingIntent
                .getBroadcast(
                    context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE,
                )?.let(alarms::cancel)
            if (trigger != 0L) prefs.edit { remove(TRIGGER) }
            return enabled.isEmpty()
        }

        val localized = localizedContext(context)
        val settings = PrayerSettings(prefs)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(
                    CHANNEL, localized.getString(R.string.tools_alerts), NotificationManager.IMPORTANCE_DEFAULT,
                )
            context.getSystemService<NotificationManager>()?.createNotificationChannel(channel)
        }
        val next = settings.nextPrayer(location, now, enabled)
        // Keep checking daily when a selected prayer has no time at high latitudes.
        val pending =
            PendingIntent.getBroadcast(
                context, 0, intent, PendingIntent.FLAG_IMMUTABLE,
            )
        alarms.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, next?.millis ?: settings.millis(dayInZone(now, settings.zone) + 1), pending,
        )

        // Resuming can replace a delayed alarm before the receiver runs. Consume its time only once.
        prefs.edit { putLong(TRIGGER, next?.millis ?: 0L) }
        if (trigger != 0L && now - trigger in 0L..15.minutes.inWholeMilliseconds) {
            val due = settings.nextPrayer(location, trigger - 1, enabled)
            if (due?.millis == trigger) localized.showPrayerAlert(settings, due)
        }
        true
    }.onFailure { Log.w("PrayerAlertReceiver", "Unable to update prayer alerts", it) }
        .getOrDefault(false)

private fun Context.showPrayerAlert(settings: PrayerSettings, due: PrayerMoment) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    )
        return
    val builder =
        NotificationCompat
            .Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(getString(SharedR.string.prayer_athan, due.names(this)))
            .setContentText(settings.time(due.millis, tvNumeral))
            .setWhen(due.millis)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
    packageManager.getLeanbackLaunchIntentForPackage(packageName)?.let {
        builder.setContentIntent(PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE))
    }
    getSystemService<NotificationManager>()?.notify(1, builder.build())
}
