package com.byagowi.persiancalendar.service

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import com.byagowi.persiancalendar.ADD_EVENT
import com.byagowi.persiancalendar.BROADCAST_ALARM
import com.byagowi.persiancalendar.BROADCAST_RESTART_APP
import com.byagowi.persiancalendar.BROADCAST_UPDATE_APP
import com.byagowi.persiancalendar.KEY_EXTRA_PRAYER
import com.byagowi.persiancalendar.KEY_EXTRA_PRAYER_DAY
import com.byagowi.persiancalendar.KEY_EXTRA_PRAYER_TIME
import com.byagowi.persiancalendar.MONTH_NEXT_COMMAND
import com.byagowi.persiancalendar.MONTH_PREV_COMMAND
import com.byagowi.persiancalendar.MONTH_RESET_COMMAND
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.utils.AddEventData
import com.byagowi.persiancalendar.utils.debugLog
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.rescheduleAlarmsWithExactAccess
import com.byagowi.persiancalendar.utils.showUnsupportedActionToast
import com.byagowi.persiancalendar.utils.startAthan
import com.byagowi.persiancalendar.utils.startWorker
import com.byagowi.persiancalendar.utils.update
import com.byagowi.persiancalendar.utils.updateMonthWidget
import kotlinx.coroutines.Job

class BroadcastReceivers : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        context ?: return
        when (val action = intent?.action ?: return) {
            Intent.ACTION_BOOT_COMPLETED,
            TelephonyManager.ACTION_PHONE_STATE_CHANGED,
            BROADCAST_RESTART_APP,
            -> {
                startWorker(context)
            }

            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_SCREEN_ON,
            BROADCAST_UPDATE_APP,
            -> {
                finishAfter(update(context, true, clockChanged = action == Intent.ACTION_TIME_CHANGED))
            }

            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                finishAfter(rescheduleAlarmsWithExactAccess(context))
            }

            ADD_EVENT -> {
                runCatching {
                    val addEventIntent = AddEventData.upcoming().asIntent()
                    context.startActivity(addEventIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure(logException).onFailure { showUnsupportedActionToast(context) }
            }

            BROADCAST_ALARM -> {
                val key = PrayTime.fromName(intent.getStringExtra(KEY_EXTRA_PRAYER)) ?: return
                val intendedTime = intent.getLongExtra(KEY_EXTRA_PRAYER_TIME, 0).takeIf { it != 0L }
                debugLog("Alarms: AlarmManager for $key")
                val prayerDay =
                    intent.getLongExtra(KEY_EXTRA_PRAYER_DAY, 0L).takeIf { it != 0L }?.let(::Jdn)
                startAthan(context, key, intendedTime, prayerDay)
            }

            else -> {
                if (action.startsWith(MONTH_PREV_COMMAND)) {
                    action.replace(MONTH_PREV_COMMAND, "").toIntOrNull()?.let { id ->
                        finishAfter(updateMonthWidget(context, id, -1))
                    }
                } else if (action.startsWith(MONTH_NEXT_COMMAND)) {
                    action.replace(MONTH_NEXT_COMMAND, "").toIntOrNull()?.let { id ->
                        finishAfter(updateMonthWidget(context, id, 1))
                    }
                } else if (action.startsWith(MONTH_RESET_COMMAND)) {
                    action.replace(MONTH_RESET_COMMAND, "").toIntOrNull()?.let { id ->
                        finishAfter(updateMonthWidget(context, id, 0))
                    }
                }
            }
        }
    }

    private fun finishAfter(job: Job) {
        val result = goAsync()
        job.invokeOnCompletion { result?.finish() }
    }
}
