package com.byagowi.persiancalendar

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Binder
import android.os.Build
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.byagowi.persiancalendar.entities.EventCache
import com.byagowi.persiancalendar.service.BroadcastReceivers
import com.byagowi.persiancalendar.utils.applyAppLanguage
import com.byagowi.persiancalendar.utils.update
import java.util.TimeZone

internal val Context.calendarApp get() = checkNotNull(applicationContext as? MainApplication)

internal val Context.calendarTimeZone: TimeZone
    get() = if (appSettings.forceIranTime) TimeZone.getTimeZone(IRAN_TIMEZONE_ID) else TimeZone.getDefault()

class MainApplication : Application() {
    internal val settings = AppSettings()
    internal val eventCache = EventCache()

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.TIRAMISU) {
            registerActivityLifecycleCallbacks(DreamActivityGuard)
        }
        com.byagowi.persiancalendar.utils.isDebugBuild = BuildConfig.DEVELOPMENT
        initializeCalendar(this)
        // The initial background update also schedules alarms for this process.
        update(this, true)

        val intentFilter =
            IntentFilter().apply {
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_SCREEN_ON)
                // addAction(Intent.ACTION_TIME_TICK)
            }
        registerReceiver(receiver, intentFilter)
    }

    internal fun initializeCalendar(context: Context) {
        settings.reloadPreferences(context)
        applyAppLanguage(context)
        refreshEvents(context)
        settings.refreshLanguageResources(context)
        settings.normalizeShiftWork(context)
    }

    internal fun refreshEvents(context: Context) {
        eventCache.refresh(context, settings.localizedText.language, settings.localizedText.numeral, settings.calendars.enabledCalendars)
    }

    private val receiver = BroadcastReceivers()
}

private object DreamActivityGuard : Application.ActivityLifecycleCallbacks {
    override fun onActivityPreCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (activity.javaClass.name != "android.service.dreams.DreamActivity") return
        if (activity.intent.clearRemoteDreamCallback()) activity.finishAndRemoveTask()
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}

// Android 13's DreamActivity.onCreate still runs after finish and casts this extra
// to a local Binder. Keep the extras bundle present and let it read a null callback.
internal fun Intent.clearRemoteDreamCallback(): Boolean {
    val extras = extras ?: return false
    val callback = extras.getBinder("binder") ?: return false
    if (callback is Binder) return false
    extras.putBinder("binder", null)
    replaceExtras(extras)
    return true
}
