package com.byagowi.persiancalendar.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.byagowi.persiancalendar.KEY_EXTRA_PRAYER
import com.byagowi.persiancalendar.KEY_EXTRA_PRAYER_DAY
import com.byagowi.persiancalendar.KEY_EXTRA_PRAYER_TIME
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.utils.debugLog
import com.byagowi.persiancalendar.utils.startAthan
import kotlinx.coroutines.coroutineScope

class AlarmWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        coroutineScope {
            val key = inputData.getString(KEY_EXTRA_PRAYER)
            val intendedTime = inputData.getLong(KEY_EXTRA_PRAYER_TIME, 0).takeIf { it != 0L }
            debugLog("Alarms: WorkManager for $key")
            val prayerDay = inputData.getLong(KEY_EXTRA_PRAYER_DAY, 0L).takeIf { it != 0L }?.let(::Jdn)
            startAthan(
                applicationContext,
                PrayTime.fromName(key) ?: PrayTime.FAJR,
                intendedTime,
                prayerDay,
            )
            Result.success()
        }
}
