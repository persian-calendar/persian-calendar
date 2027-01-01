package com.byagowi.persiancalendar.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import androidx.annotation.CheckResult
import androidx.annotation.ColorInt
import androidx.annotation.IdRes
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withScale
import androidx.core.net.toUri
import androidx.core.text.layoutDirection
import androidx.core.util.SizeFCompat
import androidx.core.widget.RemoteViewsCompat.setImageViewColorFilter
import androidx.core.widget.RemoteViewsCompat.setImageViewColorFilterResource
import androidx.core.widget.RemoteViewsCompat.setTextClockFormat12Hour
import androidx.core.widget.RemoteViewsCompat.setTextClockFormat24Hour
import androidx.core.widget.RemoteViewsCompat.setTextClockTimeZone
import androidx.core.widget.RemoteViewsCompat.setViewAlpha
import androidx.core.widget.RemoteViewsCompat.setViewLayoutDirection
import androidx.core.widget.updateAppWidget
import com.byagowi.persiancalendar.ADD_EVENT
import com.byagowi.persiancalendar.AgeWidget
import com.byagowi.persiancalendar.BuildConfig
import com.byagowi.persiancalendar.DEFAULT_LARGE_ICON_ON_NOTIFICATION
import com.byagowi.persiancalendar.DEFAULT_NOTIFY_DATE
import com.byagowi.persiancalendar.DEFAULT_NOTIFY_DATE_LOCK_SCREEN
import com.byagowi.persiancalendar.DEFAULT_SELECTED_WIDGET_BACKGROUND_COLOR
import com.byagowi.persiancalendar.DEFAULT_WIDGET_TEXT_SCALE
import com.byagowi.persiancalendar.IRAN_TIMEZONE_ID
import com.byagowi.persiancalendar.MONTH_NEXT_COMMAND
import com.byagowi.persiancalendar.MONTH_PREV_COMMAND
import com.byagowi.persiancalendar.MONTH_RESET_COMMAND
import com.byagowi.persiancalendar.NON_HOLIDAYS_EVENTS_KEY
import com.byagowi.persiancalendar.OTHER_CALENDARS_KEY
import com.byagowi.persiancalendar.OWGHAT_KEY
import com.byagowi.persiancalendar.OWGHAT_LOCATION_KEY
import com.byagowi.persiancalendar.PREF_DYNAMIC_ICON_ENABLED
import com.byagowi.persiancalendar.PREF_LARGE_DAY_NUMBER_ON_NOTIFICATION
import com.byagowi.persiancalendar.PREF_NOTIFY_DATE
import com.byagowi.persiancalendar.PREF_NOTIFY_DATE_LOCK_SCREEN
import com.byagowi.persiancalendar.PREF_SELECTED_DATE_AGE_WIDGET
import com.byagowi.persiancalendar.PREF_SELECTED_DATE_AGE_WIDGET_START
import com.byagowi.persiancalendar.PREF_TITLE_AGE_WIDGET
import com.byagowi.persiancalendar.PREF_WIDGET_TEXT_SCALE
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.Widget1x1
import com.byagowi.persiancalendar.Widget2x2
import com.byagowi.persiancalendar.Widget4x1
import com.byagowi.persiancalendar.Widget4x2
import com.byagowi.persiancalendar.WidgetMap
import com.byagowi.persiancalendar.WidgetMonth
import com.byagowi.persiancalendar.WidgetMonthView
import com.byagowi.persiancalendar.WidgetMoon
import com.byagowi.persiancalendar.WidgetSchedule
import com.byagowi.persiancalendar.WidgetSunView
import com.byagowi.persiancalendar.WidgetWeekView
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.entities.eventsRepository
import com.byagowi.persiancalendar.entities.get
import com.byagowi.persiancalendar.entities.shortTitle
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.service.BroadcastReceivers
import com.byagowi.persiancalendar.service.ScheduleRows
import com.byagowi.persiancalendar.service.ScheduleWidgetService
import com.byagowi.persiancalendar.service.getNextEnabledTime
import com.byagowi.persiancalendar.service.scheduleCalendarRevision
import com.byagowi.persiancalendar.service.widgetWidthCellKey
import com.byagowi.persiancalendar.ui.MainActivity
import com.byagowi.persiancalendar.ui.astronomy.AstronomyState
import com.byagowi.persiancalendar.ui.calendar.calendarpager.DayPainter
import com.byagowi.persiancalendar.ui.calendar.calendarpager.MonthColors
import com.byagowi.persiancalendar.ui.calendar.calendarpager.renderMonthWidget
import com.byagowi.persiancalendar.ui.calendar.eventTextColor
import com.byagowi.persiancalendar.ui.calendar.times.SunViewColors
import com.byagowi.persiancalendar.ui.calendar.times.SunViewDraw
import com.byagowi.persiancalendar.ui.common.SolarDraw
import com.byagowi.persiancalendar.ui.highTextContrastEnabled
import com.byagowi.persiancalendar.ui.map.MapDraw
import com.byagowi.persiancalendar.ui.map.MapType
import com.byagowi.persiancalendar.ui.resumeToken
import com.byagowi.persiancalendar.ui.settings.agewidget.WidgetAgeConfigureActivity
import com.byagowi.persiancalendar.ui.theme.resolveCustomFontPath
import com.byagowi.persiancalendar.ui.touchExplorationEnabled
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.ui.utils.dp
import com.byagowi.persiancalendar.ui.utils.getDrawableOrFallback
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.ui.utils.isRtl
import com.byagowi.persiancalendar.ui.utils.isSystemInDarkTheme
import com.byagowi.persiancalendar.utils.appearance
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.PrayTimes
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.util.Date
import java.util.GregorianCalendar
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val NOTIFICATION_ID_DEFAULT_PRIORITY = 1003
private const val NOTIFICATION_ID_LOW_PRIORITY = 1001
private var pastLanguage: Language? = null

@Volatile
private var deviceCalendarEvents = DeviceCalendarEventsStore.empty()
private var latestJdnUpdate: Jdn? = null

// Serialize widget rendering, including navigation clicks, so older requests cannot publish last.
// Keep previews and widget updates serialized because they share rendering caches.
internal val updateDispatcher = Dispatchers.IO.limitedParallelism(1)
private val updateScope =
    CoroutineScope(
        SupervisorJob() + updateDispatcher + CoroutineExceptionHandler { _, error -> logException(error) },
    )

private var latestFiredUpdate = 0L

@Volatile
private var latestAnyWidgetUpdate = 0L

private fun Dp.toPx(resources: Resources) = this.value * resources.dp

private fun Dp.roundToPx(resources: Resources) = this.toPx(resources).roundToInt()

fun hasAnyWidgetUpdateRecently(): Boolean =
    (System.currentTimeMillis() - latestAnyWidgetUpdate).milliseconds < 15.minutes

// https://developer.android.com/about/versions/12/features/widgets#ensure-compatibility
// Apply a round corner which is the default in Android 12
// 16dp on pre-12, but Android 12 is more, is a bit ugly to have it as a global variable
private var roundPixelSize = 0f

internal fun rescheduleAlarmsWithExactAccess(context: Context): Job {
    val app = context.applicationContext
    return updateScope.launch {
        // A grant can be revoked before this runs. The same-day update cache must not skip it.
        if (canScheduleExactAlarms(app)) scheduleAlarms(app, force = true)
    }
}

private var pendingScaleUpdate: Job? = null

// Preference listeners run on main. Keep the preview live, but coalesce launcher updates.
internal fun updateAfterWidgetScaleChange(context: Context) {
    val app = context.applicationContext
    pendingScaleUpdate?.cancel()
    pendingScaleUpdate =
        updateScope.launch {
            delay(250.milliseconds)
            performUpdate(app, updateDate = false, force = true)
        }
}

fun update(context: Context, updateDate: Boolean, clockChanged: Boolean = false): Job {
    val app = context.applicationContext
    return updateScope.launch { performUpdate(app, updateDate, clockChanged = clockChanged) }
}

suspend fun updateAndWait(context: Context, updateDate: Boolean) =
    withContext(updateDispatcher) { performUpdate(context.applicationContext, updateDate) }

private fun performUpdate(
    context: Context,
    updateDate: Boolean,
    force: Boolean = false,
    clockChanged: Boolean = false,
) {
    val language = context.calendarText.language
    val widgets = context.appSettings.widgets
    val now = System.currentTimeMillis()
    if (!force && !updateDate && (now - latestFiredUpdate).milliseconds < .5.seconds) {
        debugLog("UpdateUtils: skip update")
        return
    }
    latestFiredUpdate = now

    debugLog("UpdateUtils: update")
    applyAppLanguage(context)
    if (pastLanguage != language) {
        context.appSettings.refreshLanguageResources(context)
        pastLanguage = language
    }

    val jdn = Jdn.today(context.calendarTimeZone)
    val date = jdn on context.appSettings.calendars.mainCalendar
    if (jdn != latestJdnUpdate || updateDate) {
        debugLog("UpdateUtils: date has changed")
        // A manual clock change invalidates WorkManager delays even on the same day.
        scheduleAlarms(context, force = clockChanged)
        latestJdnUpdate = jdn
        deviceCalendarEvents = context.readDayDeviceEvents(jdn)

//        // Quick tile
//        val tileComponent = ComponentName(context, PersianCalendarTileService::class.java)
//        TileService.requestListeningState(context, tileComponent)

        updateLauncherIcon(date, context)
    }

    val shiftWorkTitle = context.appSettings.shiftWork.workTitle(jdn)
    val title =
        context.calendarText.dayTitleSummary(jdn, date) + if (shiftWorkTitle == null) "" else " ($shiftWorkTitle)"
    val widgetTitle =
        context.calendarText.dayTitleSummary(
            jdn, date, calendarNameInLinear = OTHER_CALENDARS_KEY in widgets.contents,
        ) + if (shiftWorkTitle == null) "" else " ($shiftWorkTitle)"
    val subtitle = context.dateStringOfOtherCalendars(jdn, context.calendarText.spacedComma)

    val preferences = context.preferences

    // region upcoming pray time text
    val clock = Clock(Date().toGregorianCalendar())
    val prayTimes = context.appSettings.location.coordinates?.calculatePrayTimes(context.appSettings.prayerSettings)
    // endregion

    roundPixelSize =
        context.resources.getDimensionPixelSize(R.dimen.widget_background_radius).toFloat()

    // Widgets
    AppWidgetManager.getInstance(context)?.run {
        updateFromRemoteViews<AgeWidget>(context, now) { size, widgetId ->
            createAgeRemoteViews(context, size, widgetId, jdn, preferences)
        }
        updateFromRemoteViews<Widget1x1>(context, now) { size, widgetId ->
            create1x1RemoteViews(context, size, date, preferences, widgetId)
        }
        updateFromRemoteViews<Widget4x1>(context, now) { size, widgetId ->
            create4x1RemoteViews(
                context, size, jdn, date, widgetTitle, subtitle, clock, preferences, widgetId,
            )
        }
        updateFromRemoteViews<Widget2x2>(context, now) { size, widgetId ->
            create2x2RemoteViews(
                context, size, jdn, date, widgetTitle, subtitle, prayTimes, clock,
                preferences, widgetId,
            )
        }
        updateFromRemoteViews<Widget4x2>(context, now) { size, widgetId ->
            create4x2RemoteViews(
                context, size, jdn, date, clock, prayTimes, preferences, widgetId,
            )
        }
        updateFromRemoteViews<WidgetSunView>(context, now) { size, _ ->
            createSunViewRemoteViews(context, size, now)
        }
        updateFromRemoteViews<WidgetMonthView>(context, now) { size, _ ->
            createMonthViewRemoteViews(context, size, jdn)
        }
        updateFromRemoteViews<WidgetMonth>(context, now) { size, widgetId ->
            createMonthRemoteViews(context, size, widgetId)
        }
        updateFromRemoteViews<WidgetMap>(context, now) { size, _ ->
            createMapRemoteViews(context, size, now)
        }
        updateFromRemoteViews<WidgetMoon>(context, now) { size, _ ->
            createMoonRemoteViews(context, size, now)
        }
        // Keep provider observation and large lists in the service. Both widths travel together.
        val scheduleRows by lazy(LazyThreadSafetyMode.NONE) {
            // Match RemoteViewsCompat.setRemoteAdapter and start at API 32 because API 31
            // serializes RemoteCollectionItems inefficiently when sending them to the launcher.
            // https://github.com/androidx/androidx/blob/androidx-main/core/core-remoteviews/src/main/java/androidx/core/widget/RemoteViewsCompat.kt#L68-L91
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2 && !context.appSettings.deviceCalendars.enabled) {
                ScheduleRows(context, jdn, DeviceCalendarEventsStore.empty()).takeIf { it.canInline }
            } else {
                null
            }
        }
        forEachWidgetId<WidgetSchedule>(context, now) { widgetId ->
            updateAppWidget(widgetId, scheduleSizes) {
                createScheduleRemoteViews(context, it.scheduleWidthCells, widgetId, scheduleRows)
            }
        }
        updateFromRemoteViews<WidgetWeekView>(context, now) { size, widgetId ->
            createWeekViewRemoteViews(context, size, date, jdn, preferences, widgetId)
        }
    }

    updateNotification(context, title, subtitle, jdn, date, prayTimes, clock)
}

fun getOwghat(
    context: Context,
    prayTimes: PrayTimes?,
    clock: Clock,
): String {
    val widgets = context.appSettings.widgets
    val times =
        if (context.appSettings.prayerSettings.method.isJafari)
            PrayTime.jafariImportantTimes
        else
            PrayTime.nonJafariImportantTimes
    return prayTimes
        ?.upcomingPrayer(times, clock, context::tomorrowPrayTimes)
        ?.let {
            buildString {
                append(context.getString(it.prayer.stringResId))
                append(": ")
                append(it.time.toFormattedString(context.calendarText))
                if (OWGHAT_LOCATION_KEY in widgets.contents) {
                    context.appSettings.location.cityName?.also { append(" ($it)") }
                }
            }
        }.orEmpty()
}

// Dynamic icons needs inflation of AndroidManifest.xml which can be scary on older devices,
// let's skip the feature in less used variants of app locale and settings.
fun supportsDynamicIcon(calendar: Calendar, language: Language): Boolean {
    // Doesn't support adaptive icons and needs a redefinition of the icons, skip
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    // Has 32 days on month, skip
    if (calendar == Calendar.NEPALI) return false
    // Right now only supported in locales having ۴۵۶ and not the other variants
    if (language.preferredNumeral == Numeral.PERSIAN) return true
    // For other locales, only if the mainCalendar is Persian
    return calendar == Calendar.SHAMSI
}

// An unset preference leaves launcher aliases untouched. Explicitly disabling restores the main activity.
internal fun SharedPreferences.dynamicIconEnabled(calendar: Calendar, language: Language): Boolean? {
    if (PREF_DYNAMIC_ICON_ENABLED !in this) return null
    return getBoolean(PREF_DYNAMIC_ICON_ENABLED, false) && supportsDynamicIcon(calendar, language)
}

private const val dynamicIconActivityNamePrefix = "com.byagowi.persiancalendar.Day"

private fun updateLauncherIcon(date: AbstractDate, context: Context) {
    val language = context.calendarText.language
    val isDynamicIconEnabled = context.preferences.dynamicIconEnabled(date.calendar, language) ?: return
    val dayOfMonth = date.dayOfMonth
    val actions =
        buildList {
            add(
                ComponentName(
                    context, MainActivity::class.java,
                ) to (if (!isDynamicIconEnabled)
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED),
            )

            (1..31).forEach {
                val flag =
                    if (it == dayOfMonth && isDynamicIconEnabled)
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                add(ComponentName(context, "$dynamicIconActivityNamePrefix$it") to flag)
            }
        }
    val pm = context.packageManager
    val flags = PackageManager.DONT_KILL_APP
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        pm.setComponentEnabledSettings(
            actions.map { [name, newState] ->
                PackageManager.ComponentEnabledSetting(name, newState, flags)
            },
        )
    else
        actions.forEach { [name, newState] ->
            pm.setComponentEnabledSetting(name, newState, flags)
        }
}

private fun Context.tomorrowPrayTimes() =
    appSettings.location.coordinates?.calculatePrayTimes(
        appSettings.prayerSettings,
        GregorianCalendar().apply { add(GregorianCalendar.DAY_OF_MONTH, 1) },
    )

fun AppWidgetManager.getWidgetSize(resources: Resources, widgetId: Int): DpSize? {
    // Render bitmap widgets once. Exact sizing would retain a bitmap per host size.
    val options = getAppWidgetOptions(widgetId) ?: return null
    val isLandscape = resources.isLandscape
    val [width, height] =
        listOf(
            if (isLandscape)
                AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
            else
                AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
            if (isLandscape)
                AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
            else
                AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
        ).map { options.getInt(it) }
    // Crashes terribly if is below zero, let's make sure that won't happen till we understand it better
    return DpSize(width.dp, height.dp).takeIf { width > 10 && height > 10 }
}

private inline fun <reified T> AppWidgetManager.updateFromRemoteViews(
    context: Context,
    now: Long,
    widgetUpdateAction: (size: DpSize?, widgetId: Int) -> RemoteViews,
) {
    forEachWidgetId<T>(context, now) { widgetId ->
        val size = getWidgetSize(context.resources, widgetId)
        updateAppWidget(widgetId, widgetUpdateAction(size, widgetId))
    }
}

private inline fun <reified T> AppWidgetManager.forEachWidgetId(
    context: Context,
    now: Long,
    update: (Int) -> Unit,
) {
    runCatching {
        getAppWidgetIds(ComponentName(context, T::class.java))?.forEach { widgetId ->
            latestAnyWidgetUpdate = now
            update(widgetId)
        }
    }.onFailure(logException).onFailure {
        if (BuildConfig.DEVELOPMENT)
            ContextCompat.getMainExecutor(context).execute {
                Toast
                    .makeText(
                        context,
                        "An error has happened, see the in-app log and post it to me",
                        Toast.LENGTH_LONG,
                    )?.show()
            }
    }
}

private fun createRoundPath(width: Int, height: Int, roundSize: Float): Path {
    val roundPath = Path()
    roundPath.addRoundRect(
        0f, 0f, width.toFloat(), height.toFloat(),
        roundSize, roundSize, Path.Direction.CW,
    )
    return roundPath
}

private fun createRoundedBitmap(
    resources: Resources, size: DpSize?, @ColorInt color: Int, roundSize: Float,
): Bitmap {
    val width = size?.width?.toPx(resources) ?: 250f
    val height = size?.height?.toPx(resources) ?: 250f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).also { it.color = color }
    return createBitmap(width.roundToInt(), height.roundToInt()).applyCanvas {
        drawRoundRect(
            0f, 0f, width, height,
            roundSize, roundSize, paint,
        )
    }
}

fun createAgeRemoteViews(
    context: Context,
    size: DpSize?,
    widgetId: Int,
    today: Jdn,
    preferences: SharedPreferences,
    title: String = preferences.getString(PREF_TITLE_AGE_WIDGET + widgetId, null).orEmpty(),
): RemoteViews {
    val widgets = context.appSettings.widgets
    val scale = preferences.getWidgetTextScale(widgetId)
    val primary = preferences.getJdnOrNull(PREF_SELECTED_DATE_AGE_WIDGET + widgetId) ?: today
    val subtitle = context.calculateDaysDifference(primary, today, isInWidget = true)
    val textColor = preferences.widgetTextColor(widgetId.toString())
    val backgroundColor = preferences.widgetBackgroundColor(widgetId.toString())
    val remoteViews = RemoteViews(context.packageName, R.layout.widget_age)
    remoteViews.setRoundBackground(
        widgets,
        context.resources, R.id.age_widget_background, size, backgroundColor,
    )
    remoteViews.setDirection(R.id.age_widget_root, context)
    remoteViews.setTextViewTextOrHideIfEmpty(R.id.textview_age_widget_title, title)
    remoteViews.setTextViewText(R.id.textview_age_widget, subtitle)
    listOf(R.id.textview_age_widget_title, R.id.textview_age_widget).forEach {
        if (widgets.dynamicColors)
            remoteViews.setColor(
                it,
                "setTextColor",
                R.color.widget_foreground,
            )
        else
            remoteViews.setTextColor(it, textColor)
    }
    val secondary = preferences.getJdnOrNull(PREF_SELECTED_DATE_AGE_WIDGET_START + widgetId)
    if (secondary != null && primary > secondary && primary > today && today >= secondary) {
        remoteViews.setViewVisibility(R.id.progress, View.VISIBLE)
        remoteViews.setProgressBar(R.id.progress, primary - secondary, today - secondary, false)
    } else {
        remoteViews.setViewVisibility(R.id.progress, View.GONE)
    }
    remoteViews.setOnClickPendingIntent(
        R.id.age_widget_root, context.launchAgeWidgetConfigurationAppPendingIntent(widgetId),
    )
    remoteViews.setTextViewTextSizeDp(R.id.textview_age_widget_title, 12 * scale)
    remoteViews.setTextViewTextSizeDp(R.id.textview_age_widget, 18 * scale)
    return remoteViews
}

fun createSunViewRemoteViews(
    context: Context,
    size: DpSize?,
    now: Long,
): RemoteViews {
    val widgets = context.appSettings.widgets
    val prayTimes = context.appSettings.location.coordinates?.calculatePrayTimes(context.appSettings.prayerSettings)
    val remoteViews = RemoteViews(context.packageName, R.layout.widget_sun_view)
    val color =
        androidx.compose.ui.graphics.Color(
            when {
                widgets.dynamicColors ->
                    if (isSystemInDarkTheme(context.resources.configuration)) Color.WHITE else Color.BLACK

                else -> widgets.textColor
            },
        )
    val colors =
        SunViewColors(
            nightColor =
                androidx.compose.ui.graphics.Color(
                    ContextCompat.getColor(
                        context,
                        if (widgets.dynamicColors)
                            R.color.sun_view_dynamic_night_color
                        else
                            R.color.sun_view_night_color,
                    ),
                ),
            dayColor =
                androidx.compose.ui.graphics.Color(
                    ContextCompat.getColor(
                        context,
                        if (widgets.dynamicColors)
                            R.color.sun_view_dynamic_day_color
                        else
                            R.color.sun_view_day_color,
                    ),
                ),
            middayColor =
                androidx.compose.ui.graphics.Color(
                    ContextCompat.getColor(
                        context,
                        if (widgets.dynamicColors)
                            R.color.sun_view_dynamic_midday_color
                        else
                            R.color.sun_view_midday_color,
                    ),
                ),
            sunriseTextColor = color,
            middayTextColor = color,
            sunsetTextColor = color,
            textColorSecondary = color,
            linesColor = color.copy(alpha = .25f),
        )
    val width = size?.width?.roundToPx(context.resources) ?: 250
    val height = size?.height?.roundToPx(context.resources) ?: 250
    val sunView =
        SunViewDraw(
            calendarText = context.calendarText,
            resources = context.resources,
            prayTimes = prayTimes,
            colors = colors,
            width = width,
            height = height - (4 * context.resources.dp).roundToInt(),
            timeInMillis = now,
            typeface = null,
            isRtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL,
        )
    remoteViews.setRoundBackground(widgets, context.resources, R.id.image_background, size)
    val clippingPath =
        if (widgets.dynamicColors || // dynamic colors for widget need this round clipping anyway
            widgets.backgroundColor != DEFAULT_SELECTED_WIDGET_BACKGROUND_COLOR
        )
            createRoundPath(width, height, roundPixelSize)
        else
            null
    remoteViews.setTextColor(R.id.message, color.toArgb())
    val message =
        if (prayTimes == null)
            context.getString(
                com.byagowi.persiancalendar.shared.R.string.ask_user_to_set_location,
            )
        else
            ""
    remoteViews.setTextViewTextOrHideIfEmpty(R.id.message, message)
    remoteViews.setImageViewBitmap(
        R.id.image,
        createBitmap(width, height).applyCanvas {
            if (clippingPath == null)
                sunView.draw(this, 1f)
            else
                withClip(clippingPath) { sunView.draw(this, 1f) }
        },
    )
    remoteViews.setContentDescription(
        R.id.image,
        if (prayTimes == null) message else sunView.contentDescription,
    )
    remoteViews.setOnClickPendingIntent(
        R.id.widget_layout_sun_view, context.launchAppPendingIntent(),
    )
    return remoteViews
}

class StoredMonthOffset(val offset: Int) {
    private val lastInteraction = System.currentTimeMillis()

    // Not expired by time
    val isExpired: Boolean
        get() = (System.currentTimeMillis() - lastInteraction).milliseconds > 15.minutes
}

private val monthWidgetOffsets = mutableMapOf<Int, StoredMonthOffset>()

fun updateMonthWidget(context: Context, widgetId: Int, command: Int): Job =
    updateScope.launch {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return@launch
        val size = appWidgetManager.getWidgetSize(context.resources, widgetId)
        monthWidgetOffsets[widgetId] =
            StoredMonthOffset(
                if (command == 0) 0 else ((monthWidgetOffsets[widgetId]?.offset ?: 0) + command),
            )
        val views = createMonthRemoteViews(context, size, widgetId)
        appWidgetManager.updateAppWidget(widgetId, views)
    }

private fun createMonthRemoteViews(context: Context, size: DpSize?, widgetId: Int): RemoteViews {
    val [language, numeral] = context.calendarText
    val week = context.appSettings.week
    val remoteViews = RemoteViews(context.packageName, R.layout.widget_month)
    remoteViews.setDirection(R.id.widget_month, context)
    val today = Jdn.today(context.calendarTimeZone)
    val offset =
        monthWidgetOffsets[widgetId]?.let {
            if (it.isExpired) {
                monthWidgetOffsets -= widgetId
                0
            } else {
                it.offset
            }
        } ?: 0
    val calendarSettings = context.appSettings.calendars
    val mainCalendar = calendarSettings.mainCalendar
    val secondaryCalendar = calendarSettings.secondaryCalendar
    val monthStartDate = mainCalendar.getMonthStartFromMonthsDistance(today, offset)
    remoteViews.setTextViewText(
        R.id.month_name,
        if (monthStartDate.year == (today on mainCalendar).year)
            monthStartDate.monthName(context.calendarText)
        else
            language.my.format(
                monthStartDate.monthName(context.calendarText), numeral.format(monthStartDate.year),
            ),
    )
    remoteViews.setTextViewTextOrHideIfEmpty(
        R.id.month_name_secondary,
        secondaryCalendar
            ?.let {
                context.calendarText.monthFormatForSecondaryCalendar(monthStartDate, it, true)
            }.orEmpty(),
    )

    // Round the background better
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        remoteViews.setViewOutlinePreferredRadiusDimen(
            R.id.widget_month, android.R.dimen.system_app_widget_background_radius,
        )
        remoteViews.setBoolean(R.id.widget_month, "setClipToOutline", true)
    }

    val monthStartJdn = Jdn(monthStartDate)
    val startingWeekDay = monthStartJdn.weekDay - week.start
    val monthLength = mainCalendar.getMonthLength(monthStartDate.year, monthStartDate.month)
    val daysRowsCount = ceil((monthLength + startingWeekDay) / 7f).toInt()
    remoteViews.setViewVisibility(
        R.id.week6, if (daysRowsCount > 5) View.VISIBLE else View.GONE,
    )
    remoteViews.setInt(
        R.id.week5,
        "setBackgroundResource",
        if (daysRowsCount > 5) R.drawable.widget_month_bottom_border else 0,
    )
    val eventsCountToShow =
        size?.let {
            val bottomSpace = it.height.value - 52 - 20
            ((bottomSpace / daysRowsCount - 14) / 14).toInt()
        } ?: 3

    val deviceEvents =
        context.readDaysDeviceEvents(
            jdn = monthStartJdn - startingWeekDay,
            duration = (daysRowsCount * 7).days,
            limit = 250,
        )

    monthWidgetCells.forEachIndexed { i, id ->
        if (i < 7) {
            val weekDay = week.start + i
            remoteViews.setTextViewText(id, weekDay.shortTitle(context.calendarText))
            val contentDescription =
                context.getString(
                    com.byagowi.persiancalendar.shared.R.string.week_days_name_column,
                    weekDay.title(context.calendarText),
                )
            remoteViews.setContentDescription(id, contentDescription)
            return@forEachIndexed
        }
        if (i >= (daysRowsCount + 1) * 7) return@forEachIndexed
        remoteViews.removeAllViews(id)
        val day = monthStartJdn + i - 7 - startingWeekDay
        val events = context.eventsRepository.getEvents(day, deviceEvents)
        val date = day on mainCalendar
        run {
            val viewId =
                when {
                    date.month != monthStartDate.month -> R.layout.widget_month_other_month_day
                    day == today -> R.layout.widget_month_today
                    else -> R.layout.widget_month_day
                }
            val dayView = RemoteViews(context.packageName, viewId)
            if (day.weekDay in week.weekends || events.any { it.isHoliday })
                dayView.setInt(
                    R.id.day_root,
                    "setBackgroundResource",
                    R.drawable.widget_month_holiday,
                )
            dayView.setTextViewText(R.id.day, numeral.format(date.dayOfMonth))
            secondaryCalendar?.let {
                val text = it.preferredNumeral.format((day on it).dayOfMonth)
                dayView.setTextViewText(R.id.secondary_day, "($text)")
            } ?: run {
                dayView.setViewVisibility(R.id.secondary_day, View.GONE)
            }
            // TODO: Consider use of addStableView
            remoteViews.addView(id, dayView)
        }
        val shiftWork = context.appSettings.shiftWork.workTitle(day)
        shiftWork?.let {
            val shiftWorkView = RemoteViews(context.packageName, R.layout.widget_month_shift_work)
            shiftWorkView.setTextViewText(R.id.title, it)
            remoteViews.addView(id, shiftWorkView)
        }
        val dayEventsCountToShow =
            (eventsCountToShow - if (shiftWork == null) 0 else 1).coerceAtLeast(1)
        val overflows = events.size > dayEventsCountToShow
        events.take(dayEventsCountToShow - if (overflows) 1 else 0).forEach {
            val eventView = RemoteViews(context.packageName, R.layout.widget_month_event)
            eventView.setTextViewText(R.id.title, it.title)
            when {
                it is CalendarEvent.DeviceCalendarEvent -> {
                    val background =
                        if (it.color.isEmpty()) Color.GRAY else it.color.toLong().toInt()
                    eventView.setImageViewColorFilter(R.id.title_background, background)
                    eventView.setInt(R.id.title, "setTextColor", eventTextColor(background))
                }

                it.isHoliday -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        eventView.setImageViewColorFilterResource(
                            R.id.title_background,
                            R.color.widget_accent,
                        )
                        eventView.setColorInt(
                            R.id.title, "setTextColor", Color.WHITE, Color.BLACK,
                        )
                    } else {
                        eventView.setImageViewColorFilter(R.id.title_background, 0xFFFF8A65.toInt())
                        eventView.setInt(R.id.title, "setTextColor", Color.WHITE)
                    }
                }

                else -> {
                    eventView.setImageViewColorFilter(R.id.title_background, 0xFF8D95AD.toInt())
                    eventView.setInt(R.id.title, "setTextColor", Color.WHITE)
                }
            }

            remoteViews.addView(id, eventView)
        }
        if (overflows) {
            val moreIconView = RemoteViews(context.packageName, R.layout.widget_month_more_icon)
            remoteViews.addView(id, moreIconView)
        }
        val action = jdnActionKey + day.value
        remoteViews.setOnClickPendingIntent(id, context.launchAppPendingIntent(action))
    }

    run {
        val startOfYearJdn = Jdn(mainCalendar, monthStartDate.year, 1, 1)
        val weekOfYearStart = monthStartJdn.getWeekOfYear(startOfYearJdn, week.start)
        val isShowWeekOfYearEnabled = week.showWeekNumbers
        if (isShowWeekOfYearEnabled)
            monthWidgetWeeks.drop(1).forEachIndexed { i, id ->
                val weekNumber = numeral.format(weekOfYearStart + i)
                remoteViews.setTextViewText(id, weekNumber)
                val contentDescription =
                    context.getString(
                        com.byagowi.persiancalendar.shared.R.string.nth_week_of_year,
                        weekNumber,
                    )
                remoteViews.setContentDescription(id, contentDescription)
            }
        val visibility = if (isShowWeekOfYearEnabled) View.VISIBLE else View.GONE
        monthWidgetWeeksParents.forEach { remoteViews.setViewVisibility(it, visibility) }
    }

    run {
        val addEventPendingIntent =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(
                    context, BroadcastReceivers::class.java,
                ).setAction(if (offset == 0) ADD_EVENT else (MONTH_RESET_COMMAND + widgetId)),
                PendingIntent.FLAG_IMMUTABLE,
            )
        remoteViews.setOnClickPendingIntent(R.id.add_event, addEventPendingIntent)
        remoteViews.setContentDescription(
            R.id.add_event,
            context.getString(
                if (offset == 0)
                    com.byagowi.persiancalendar.shared.R.string.add_event
                else
                    com.byagowi.persiancalendar.shared.R.string.return_to_today,
            ),
        )
        remoteViews.setImageViewResource(
            R.id.add_event,
            if (offset == 0) R.drawable.widget_add_event_icon else R.drawable.ic_restore,
        )
    }
    run {
        val previousPendingIntent =
            PendingIntent.getBroadcast(
                context, 0,
                Intent(
                    context, BroadcastReceivers::class.java,
                ).setAction(MONTH_PREV_COMMAND + widgetId),
                PendingIntent.FLAG_IMMUTABLE,
            )
        remoteViews.setOnClickPendingIntent(R.id.previous_month, previousPendingIntent)
        remoteViews.setContentDescription(
            R.id.previous_month,
            context.getString(
                com.byagowi.persiancalendar.shared.R.string.previous_x,
                context.getString(com.byagowi.persiancalendar.shared.R.string.month),
            ),
        )
        val nextPendingIntent =
            PendingIntent.getBroadcast(
                context, 0,
                Intent(
                    context, BroadcastReceivers::class.java,
                ).setAction(MONTH_NEXT_COMMAND + widgetId),
                PendingIntent.FLAG_IMMUTABLE,
            )
        remoteViews.setOnClickPendingIntent(R.id.next_month, nextPendingIntent)
        remoteViews.setContentDescription(
            R.id.next_month,
            context.getString(
                com.byagowi.persiancalendar.shared.R.string.next_x,
                context.getString(com.byagowi.persiancalendar.shared.R.string.month),
            ),
        )
        val action = jdnActionKey + monthStartJdn.value
        remoteViews.setOnClickPendingIntent(
            R.id.month_name_wrapper,
            context.launchAppPendingIntent(action),
        )
    }

    return remoteViews
}

internal fun scheduleAdapterIntent(context: Context, widthCells: Int, widgetId: Int) =
    Intent(context, ScheduleWidgetService::class.java).also {
        it.putExtra(widgetWidthCellKey, widthCells)
        // Update conditions
        it.putExtra(
            "updateToken",
            (System.currentTimeMillis().milliseconds / 1.hours).roundToInt(),
        )
        it.putExtra("appOpenCount", resumeToken)
        it.putExtra("day", Jdn.today(context.calendarTimeZone).value)
        it.putExtra("deviceEvents", deviceCalendarEvents.occurrenceKeys().hashCode())
        it.putExtra("calendarRevision", scheduleCalendarRevision)
        it.putExtra("calendarSettings", context.deviceCalendarQuerySettings().hashCode())
        it.putExtra("shiftWork", context.appSettings.shiftWork.hashCode())
        it.putExtra(
            "enabledCalendars",
            context.appSettings.calendars.enabledCalendars.joinToString(",") { calendar -> calendar.name },
        )
        it.putExtra("secondaryCalendar", context.appSettings.calendars.secondaryCalendar?.name)
        val names = context.appSettings.calendarNames
        it.putExtra("englishWeekDays", names.englishWeekDaysInIranEnglish)
        it.putExtra("englishGregorianMonths", names.englishGregorianPersianMonths)
        it.putExtra("easternGregorianMonths", names.easternGregorianArabicMonths)
        it.putExtra("alternativePersianMonths", names.alternativePersianMonthsInAzeri)
        it.putExtra("nextPrayer", context.getNextEnabledTime(getEnabledAlarms(context)).hashCode())
        it.putExtra("events", context.eventsRepository.hashCode())
        it.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        it.data = it.toUri(Intent.URI_INTENT_SCHEME)?.toUri()
    }

// Only the width changes the schedule layout.
internal val scheduleSizes = listOf(SizeFCompat(110f, 1f), SizeFCompat(182f, 1f))
internal val SizeFCompat.scheduleWidthCells get() = if (width < 182f) 2 else 3

private fun createScheduleRemoteViews(
    context: Context, widthCells: Int, widgetId: Int, rows: ScheduleRows?,
): RemoteViews {
    val remoteViews = RemoteViews(context.packageName, R.layout.widget_schedule)
    remoteViews.setDirection(R.id.widget_schedule, context)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2 && rows != null) {
        remoteViews.setRemoteAdapter(R.id.widget_schedule_content, rows.collection(widthCells))
    } else {
        // The service supports older SDKs, observes calendar edits and loads large schedules on demand.
        @Suppress("DEPRECATION")
        remoteViews.setRemoteAdapter(
            R.id.widget_schedule_content,
            scheduleAdapterIntent(context, widthCells, widgetId),
        )
    }
    remoteViews.setPendingIntentTemplate(
        R.id.widget_schedule_content,
        context.launchAppPendingIntent("CALENDAR", true),
    )

    // Add event button
    val addEventPendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, BroadcastReceivers::class.java).setAction(ADD_EVENT),
            PendingIntent.FLAG_IMMUTABLE,
        )
    remoteViews.setOnClickPendingIntent(R.id.add_event, addEventPendingIntent)

    // Round the background better
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        remoteViews.setViewOutlinePreferredRadiusDimen(
            R.id.widget_schedule, android.R.dimen.system_app_widget_background_radius,
        )
        remoteViews.setBoolean(R.id.widget_schedule, "setClipToOutline", true)
    }
    return remoteViews
}

fun createMonthViewRemoteViews(context: Context, size: DpSize?, today: Jdn): RemoteViews {
    val language = context.calendarText.language
    val calendarSettings = context.appSettings.calendars
    val mainCalendar = calendarSettings.mainCalendar
    val secondaryCalendar = calendarSettings.secondaryCalendar
    val mainCalendarNumeral = calendarSettings.mainCalendarNumeral
    val widgets = context.appSettings.widgets
    val isTalkBackEnabled = context.touchExplorationEnabled
    val width = size?.width?.roundToPx(context.resources) ?: 250
    val height = size?.height?.roundToPx(context.resources) ?: 250
    val remoteViews = RemoteViews(context.packageName, R.layout.widget_month_view)
    remoteViews.setRoundBackground(widgets, context.resources, R.id.image_background, size)

    val contentColor =
        androidx.compose.ui.graphics.Color(
            when {
                widgets.dynamicColors ->
                    if (isSystemInDarkTheme(context.resources.configuration)) Color.WHITE else Color.BLACK

                else -> widgets.textColor
            },
        )
    val holidaysColor =
        androidx.compose.ui.graphics.Color(
            if (widgets.dynamicColors)
                context.getColor(android.R.color.system_accent1_300)
            else
                0xFFE51C23.toInt(),
        )
    val colors =
        MonthColors(
            contentColor = contentColor,
            appointments =
                androidx.compose.ui.graphics.Color(
                    if (widgets.dynamicColors)
                        context.getColor(android.R.color.system_accent1_300)
                    else
                        0xFF376E9F.toInt(),
                ),
            holidays = holidaysColor,
            holidaysFill = holidaysColor.copy(alpha = .175f),
            todayOutline = contentColor,
            indicatorFill = androidx.compose.ui.graphics.Color.Transparent,
        )
    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)
    val baseDate = mainCalendar.getMonthStartFromMonthsDistance(today, 0)
    val monthDeviceEvents = context.readMonthDeviceEvents(Jdn(baseDate))
    val isRtl =
        language.isLessKnownRtl || language.asSystemLocale().layoutDirection == View.LAYOUT_DIRECTION_RTL
    val isShowWeekOfYearEnabled = context.appSettings.week.showWeekNumbers
    val cellWidth = width / if (isShowWeekOfYearEnabled) 8f else 7f
    val cellHeight = height.toFloat() / 7f
    val cellRadius = min(cellWidth, cellHeight) / 2
    val cellFontSize =
        cellRadius * (if (isShowWeekOfYearEnabled) 1.2f else 1.1f) *
            when {
                mainCalendarNumeral.isArabicIndicVariants -> 1f
                mainCalendarNumeral.isTamil -> .7f
                else -> .8f
            }
    val contentDescription =
        renderMonthWidget(
            calendarText = context.calendarText,
            shiftWorkSettings = context.appSettings.shiftWork,
            mainCalendarNumeral = mainCalendarNumeral,
            secondaryCalendar = secondaryCalendar.takeIf { OTHER_CALENDARS_KEY in widgets.contents },
            eventsRepository = context.eventsRepository,
            dayPainter =
                DayPainter(
                    context = context,
                    calendarText = context.calendarText,
                    mainCalendarNumeral = mainCalendarNumeral,
                    showMoonInScorpio = context.appSettings.astronomy.showMoonInScorpio,
                    resources = context.resources,
                    secondaryCalendar = secondaryCalendar,
                    width = cellWidth,
                    height = cellHeight,
                    isRtl = isRtl,
                    colors = colors,
                    isWidget = true,
                    holidayCircleColor = colors.holidaysFill.toArgb(),
                ),
            calendar = mainCalendar,
            width = width.toFloat(),
            canvas = canvas,
            baseDate = baseDate,
            today = today,
            deviceEvents = monthDeviceEvents,
            isRtl = isRtl,
            week = context.appSettings.week,
            selectedDay = null,
            setWeekNumberText =
                if (size != null && widgets.dynamicColors)
                    { i, text ->
                        val id = monthWidgetWeeks[i]
                        remoteViews.setTextViewText(id, text)
                        val contentDescription =
                            context.getString(
                                com.byagowi.persiancalendar.shared.R.string.nth_week_of_year,
                                text,
                            )
                        remoteViews.setContentDescription(id, contentDescription)
                        cellRadius
                            .let {
                                it * if (mainCalendarNumeral.isArabicIndicVariants) 1f else .8f
                            }.let { remoteViews.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_PX, it * .8f) }
                        remoteViews.setViewAlpha(id, .5f)
                        remoteViews.setColor(id, "setTextColor", R.color.widget_foreground)
                    }
                else
                    null,
            setText =
                if (size != null && widgets.dynamicColors)
                    { i, text, isHoliday ->
                        val id = monthWidgetCells[i]
                        remoteViews.setTextViewText(id, text)
                        remoteViews.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_PX, cellFontSize)
                        if (isHoliday)
                            remoteViews.setColor(id, "setTextColor", R.color.widget_accent)
                        else
                            remoteViews.setColor(id, "setTextColor", R.color.widget_foreground)
                        when {
                            i < 7 -> .5f
                            else -> 1f
                        }.also { remoteViews.setViewAlpha(id, it) }
                    }
                else
                    null,
        )
    val footerSize = min(width, height) / 7f * 20 / 40 * (if (language.isTamil) .8f else 1f)
    if (size != null && widgets.dynamicColors) {
        remoteViews.setTextViewText(R.id.month_year, contentDescription)
        remoteViews.setTextViewTextSize(R.id.month_year, TypedValue.COMPLEX_UNIT_PX, footerSize)
        remoteViews.setViewAlpha(R.id.month_year, 0.5f)
        remoteViews.setColor(R.id.month_year, "setTextColor", R.color.widget_foreground)
        remoteViews.setViewPadding(R.id.month_year, 0, 0, 0, (height * .02f).roundToInt())
    } else {
        remoteViews.setTextViewText(R.id.month_year, "")
        val footerPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).also { paint ->
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = footerSize
                paint.color = colors.contentColor.toArgb()
                paint.alpha = 90
            }
        canvas.drawText(contentDescription, width / 2f, height * .95f, footerPaint)
    }
    remoteViews.setImageViewBitmap(R.id.image, bitmap)
    remoteViews.setContentDescription(R.id.image, contentDescription)
    remoteViews.setViewVisibility(
        R.id.week_number_column, if (isShowWeekOfYearEnabled) View.VISIBLE else View.GONE,
    )
    remoteViews.setDirection(R.id.month_grid_parent, context)
    val launchAppIntent = context.launchAppPendingIntent()
    remoteViews.setOnClickPendingIntent(R.id.image, launchAppIntent)

    val monthStart = Jdn(baseDate)
    val weekStart = monthStart.weekDay - context.appSettings.week.start
    val monthLength = baseDate.calendar.getMonthLength(baseDate.year, baseDate.month)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !widgets.dynamicColors) {
        monthWidgetCells.forEach { remoteViews.setTextViewText(it, "") }
        monthWidgetWeeks.forEach { remoteViews.setTextViewText(it, "") }
    }
    monthWidgetCells.forEachIndexed { i, id ->
        if (i !in weekStart + 7..<weekStart + 7 + monthLength) {
            if (i >= 7) {
                remoteViews.setTextViewText(id, "")
                remoteViews.setOnClickPendingIntent(id, launchAppIntent)
            }
            return@forEachIndexed
        }
        val jdn = monthStart + i - weekStart - 7
        val action = jdnActionKey + jdn.value
        remoteViews.setOnClickPendingIntent(id, context.launchAppPendingIntent(action))
        remoteViews.setInt(id, "setBackgroundResource", R.drawable.widget_month_day_ripple)
        if (isTalkBackEnabled) {
            val daySummary =
                context.getA11yDaySummary(
                    jdn, jdn == today, monthDeviceEvents,
                    withZodiac = false, withOtherCalendars = false, withTitle = true,
                )
            remoteViews.setContentDescription(id, daySummary)
        }
    }
    return remoteViews
}

const val jdnActionKey = "JDN"
const val eventKey = "EVENT"

private val monthWidgetWeeks =
    listOf(
        R.id.month_grid_week0, R.id.month_grid_week1, R.id.month_grid_week2, R.id.month_grid_week3,
        R.id.month_grid_week4, R.id.month_grid_week5, R.id.month_grid_week6,
    )
private val monthWidgetWeeksParents =
    listOf(
        R.id.month_grid_week0, R.id.month_grid_week1_parent, R.id.month_grid_week2_parent,
        R.id.month_grid_week3_parent, R.id.month_grid_week4_parent, R.id.month_grid_week5_parent,
        R.id.month_grid_week6_parent,
    )

private val monthWidgetCells =
    listOf(
        R.id.month_grid_cell0x1, R.id.month_grid_cell0x2, R.id.month_grid_cell0x3,
        R.id.month_grid_cell0x4, R.id.month_grid_cell0x5, R.id.month_grid_cell0x6,
        R.id.month_grid_cell0x7,
        R.id.month_grid_cell1x1, R.id.month_grid_cell1x2, R.id.month_grid_cell1x3,
        R.id.month_grid_cell1x4, R.id.month_grid_cell1x5, R.id.month_grid_cell1x6,
        R.id.month_grid_cell1x7,
        R.id.month_grid_cell2x1, R.id.month_grid_cell2x2, R.id.month_grid_cell2x3,
        R.id.month_grid_cell2x4, R.id.month_grid_cell2x5, R.id.month_grid_cell2x6,
        R.id.month_grid_cell2x7,
        R.id.month_grid_cell3x1, R.id.month_grid_cell3x2, R.id.month_grid_cell3x3,
        R.id.month_grid_cell3x4, R.id.month_grid_cell3x5, R.id.month_grid_cell3x6,
        R.id.month_grid_cell3x7,
        R.id.month_grid_cell4x1, R.id.month_grid_cell4x2, R.id.month_grid_cell4x3,
        R.id.month_grid_cell4x4, R.id.month_grid_cell4x5, R.id.month_grid_cell4x6,
        R.id.month_grid_cell4x7,
        R.id.month_grid_cell5x1, R.id.month_grid_cell5x2, R.id.month_grid_cell5x3,
        R.id.month_grid_cell5x4, R.id.month_grid_cell5x5, R.id.month_grid_cell5x6,
        R.id.month_grid_cell5x7,
        R.id.month_grid_cell6x1, R.id.month_grid_cell6x2, R.id.month_grid_cell6x3,
        R.id.month_grid_cell6x4, R.id.month_grid_cell6x5, R.id.month_grid_cell6x6,
        R.id.month_grid_cell6x7,
    )

private var mapWidgetCache: WeakReference<Bitmap>? = null
private var mapWidgetCachedSize = 0
private var mapWidgetCachedRadius = 0f
private var mapWidgetCacheTimestamp = 0L
private var mapWidgetCurrentColor: Int? = null
private var mapWidgetCacheCoordinates: Coordinates? = null

fun createMapRemoteViews(context: Context, size: DpSize?, now: Long): RemoteViews {
    val widgets = context.appSettings.widgets
    val coordinates = context.appSettings.location.coordinates
    val remoteViews = RemoteViews(context.packageName, R.layout.widget_map)
    val isNightMode = isSystemInDarkTheme(context.resources.configuration)
    val fixedSize =
        size?.let {
            val shortestSide = min(it.width / 2, it.height)
            DpSize(shortestSide * 2, shortestSide)
        }
    remoteViews.setRoundBackground(
        widgets,
        context.resources,
        R.id.map_background,
        fixedSize,
        color =
            if (widgets.dynamicColors)
                ColorUtils.setAlphaComponent(
                    context.getColor(
                        if (isNightMode)
                            android.R.color.system_accent2_800
                        else
                            android.R.color.system_accent2_50,
                    ),
                    (255 * (1 - widgets.transparency)).roundToInt().coerceIn(0, 255),
                )
            else
                MapDraw.defaultBackground,
    )
    // setViewLayoutWidth needs Android 12
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        fixedSize?.let {
            remoteViews.setViewLayoutWidth(
                R.id.map_background,
                it.width.value,
                TypedValue.COMPLEX_UNIT_DIP,
            )
            remoteViews.setViewLayoutHeight(
                R.id.map_background,
                it.height.value,
                TypedValue.COMPLEX_UNIT_DIP,
            )
        }
    val foregroundColor =
        if (widgets.dynamicColors)
            context.getColor(
                if (isNightMode)
                    android.R.color.system_accent1_50
                else
                    android.R.color.system_accent1_600,
            )
        else
            null
    val mapSize =
        run {
            val width = size?.width?.toPx(context.resources) ?: 250f
            val height = size?.height?.toPx(context.resources) ?: 250f
            min(width / 2, height).roundToInt()
        }
    if (mapWidgetCache != null &&
        when {
            mapWidgetCachedSize != mapSize || mapWidgetCachedRadius != roundPixelSize -> true
            mapWidgetCurrentColor != foregroundColor -> true
            now - mapWidgetCacheTimestamp > 1.minutes.inWholeMilliseconds -> true
            mapWidgetCacheCoordinates != coordinates -> true
            else -> false
        }
    ) {
        mapWidgetCache = null
        debugLog("Map widget cache is removed so a new one can be rendered")
    }
    val bitmap =
        mapWidgetCache?.get() ?: createBitmap(mapSize * 2, mapSize)
            .applyCanvas {
                val mapDraw = MapDraw(
                    context.calendarText, context.appSettings.calendars.mainCalendar,
                    context.resources, 4, Color.TRANSPARENT, foregroundColor,
                )
                mapDraw.updateMap(now, MapType.DAY_NIGHT)
                withClip(createRoundPath(mapSize * 2, mapSize, roundPixelSize)) {
                    mapDraw.markersScale = .75f
                    val scale = mapSize.toFloat() / mapDraw.mapHeight
                    withScale(x = scale, y = scale) {
                        mapDraw.draw(
                            canvas = this,
                            scale = scale,
                            coordinates = coordinates?.toEarthPosition(),
                            displayLocation = true,
                            directPathDestination = null,
                            displayGrid = false,
                        )
                    }
                }
            }.also {
                mapWidgetCache = WeakReference(it)
                mapWidgetCachedSize = mapSize
                mapWidgetCachedRadius = roundPixelSize
                mapWidgetCacheTimestamp = now
                mapWidgetCurrentColor = foregroundColor
                mapWidgetCacheCoordinates = coordinates
                debugLog("A new map is rendered and cached")
            }
    remoteViews.setImageViewBitmap(R.id.image, bitmap)
    remoteViews.setContentDescription(
        R.id.image,
        context.getString(com.byagowi.persiancalendar.shared.R.string.map),
    )
    remoteViews.setOnClickPendingIntent(R.id.image, context.launchAppPendingIntent("MAP"))
    return remoteViews
}

private fun createMoonRemoteViews(context: Context, size: DpSize?, now: Long): RemoteViews {
    val width = size?.width?.roundToPx(context.resources) ?: 250
    val height = size?.height?.roundToPx(context.resources) ?: 250
    val remoteViews = RemoteViews(context.packageName, R.layout.widget_moon)
    val solarDraw = SolarDraw(context.resources)
    val bitmap =
        createBitmap(width, height).applyCanvas {
            val state = AstronomyState(
                timeInMillis = now, observer = context.appSettings.location.coordinates?.toObserver(),
            )
            solarDraw.moon(
                this,
                state.sun,
                state.moon,
                width / 2f,
                height / 2f,
                min(width, height) / 2f,
                state.moonTilt,
                null, // make it always fully visible
            )
        }
    remoteViews.setImageViewBitmap(R.id.image, bitmap)
    remoteViews.setContentDescription(
        R.id.image,
        context.getString(com.byagowi.persiancalendar.shared.R.string.map),
    )
    remoteViews.setOnClickPendingIntent(R.id.image, context.launchAppPendingIntent("ASTRONOMY"))
    return remoteViews
}

private fun RemoteViews.setTextViewTextSizeDp(@IdRes id: Int, size: Float) =
    setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, size)

private fun RemoteViews.setTextViewTextSizeSp(@IdRes id: Int, size: Float) =
    setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, size)

fun create1x1RemoteViews(
    context: Context,
    size: DpSize?,
    date: AbstractDate,
    preferences: SharedPreferences,
    widgetId: Int,
): RemoteViews {
    val numeral = context.calendarText.numeral
    val widgets = context.appSettings.widgets
    val scale = preferences.getWidgetTextScale(widgetId)
    val remoteViews =
        RemoteViews(
            context.packageName,
            if (scale == DEFAULT_WIDGET_TEXT_SCALE)
                R.layout.widget1x1_autosize
            else
                R.layout.widget1x1,
        )
    remoteViews.setRoundBackground(widgets, context.resources, R.id.widget_layout1x1_background, size)
    remoteViews.setDirection(R.id.widget_layout1x1, context)
    remoteViews.setupForegroundTextColors(widgets, R.id.textPlaceholder1_1x1, R.id.textPlaceholder2_1x1)
    if (widgets.dynamicColors)
        remoteViews.setColor(
            R.id.textPlaceholder1_1x1,
            "setTextColor",
            R.color.widget_accent,
        )
    remoteViews.setTextViewText(R.id.textPlaceholder1_1x1, numeral.format(date.dayOfMonth))
    remoteViews.setTextViewText(R.id.textPlaceholder2_1x1, date.monthName(context.calendarText))
    remoteViews.setOnClickPendingIntent(R.id.widget_layout1x1, context.launchAppPendingIntent())
    if (scale != DEFAULT_WIDGET_TEXT_SCALE) {
        remoteViews.setTextViewTextSizeDp(R.id.textPlaceholder1_1x1, 38 * scale)
        remoteViews.setTextViewTextSizeDp(R.id.textPlaceholder2_1x1, 15 * scale)
    }
    return remoteViews
}

fun create4x1RemoteViews(
    context: Context,
    size: DpSize?,
    jdn: Jdn,
    date: AbstractDate,
    widgetTitle: String,
    otherCalendarsDates: String?,
    clock: Clock,
    preferences: SharedPreferences,
    widgetId: Int,
): RemoteViews {
    val widgets = context.appSettings.widgets
    val scale = preferences.getWidgetTextScale(widgetId)
    val weekDayName = jdn.weekDay.title(context.calendarText)
    val showOtherCalendars = OTHER_CALENDARS_KEY in widgets.contents
    val mainDateString = context.calendarText.formatDate(date, calendarNameInLinear = showOtherCalendars)
    val remoteViews =
        RemoteViews(
            context.packageName,
            if (widgets.clock) {
                if (widgets.center) R.layout.widget4x1_clock_center else R.layout.widget4x1_clock
            } else {
                if (widgets.center) R.layout.widget4x1_center else R.layout.widget4x1
            },
        )
    remoteViews.setupTamilTimeSlot(context.calendarText.language, widgets, clock, R.id.time_header_4x1)
    if (widgets.clock) remoteViews.configureClock(context, R.id.textPlaceholder1_4x1)
    remoteViews.setRoundBackground(widgets, context.resources, R.id.widget_layout4x1_background, size)
    remoteViews.setDirection(R.id.widget_layout4x1, context)
    remoteViews.setupForegroundTextColors(
        widgets,
        R.id.textPlaceholder1_4x1, R.id.textPlaceholder2_4x1, R.id.textPlaceholder3_4x1,
    )
    remoteViews.setTextViewTextSizeDp(R.id.textPlaceholder1_4x1, 30 * scale)
    remoteViews.setTextViewTextSizeDp(R.id.textPlaceholder2_4x1, 14 * scale)
    remoteViews.setTextViewTextSizeDp(R.id.textPlaceholder3_4x1, 12 * scale)
    if (widgets.clock) remoteViews.setTextViewTextSizeDp(R.id.time_header_4x1, 22 * scale)
    if (widgets.dynamicColors)
        remoteViews.setColor(
            R.id.textPlaceholder1_4x1,
            "setTextColor",
            R.color.widget_accent,
        )

    if (!widgets.clock) remoteViews.setTextViewText(R.id.textPlaceholder1_4x1, weekDayName)
    remoteViews.setTextViewText(
        R.id.textPlaceholder2_4x1,
        buildString {
            append(if (widgets.clock) widgetTitle else mainDateString)
            if (showOtherCalendars && otherCalendarsDates != null)
                append(context.calendarText.spacedComma + otherCalendarsDates)
        },
    )
    remoteViews.setInt(
        R.id.textPlaceholder2_4x1, "setMaxLines", if (showOtherCalendars) 10 else 1,
    )
    remoteViews.setTextViewText(
        R.id.textPlaceholder3_4x1,
        if (widgets.clock && context.appSettings.forceIranTime)
            "(" +
                context.getString(
                    com.byagowi.persiancalendar.shared.R.string.iran_time,
                ) + ")"
        else
            "",
    )
    remoteViews.setOnClickPendingIntent(R.id.widget_layout4x1, context.launchAppPendingIntent())
    return remoteViews
}

fun create2x2RemoteViews(
    context: Context,
    size: DpSize?,
    jdn: Jdn,
    date: AbstractDate,
    widgetTitle: String,
    otherCalendarsDates: String?,
    prayTimes: PrayTimes?,
    clock: Clock,
    preferences: SharedPreferences,
    widgetId: Int,
): RemoteViews {
    val widgets = context.appSettings.widgets
    val scale = preferences.getWidgetTextScale(widgetId)
    val weekDayName = jdn.weekDay.title(context.calendarText)
    val showOtherCalendars = OTHER_CALENDARS_KEY in widgets.contents
    val mainDateString = context.calendarText.formatDate(date, calendarNameInLinear = showOtherCalendars)
    val remoteViews =
        RemoteViews(
            context.packageName,
            if (widgets.clock) {
                if (widgets.center) R.layout.widget2x2_clock_center else R.layout.widget2x2_clock
            } else {
                if (widgets.center) R.layout.widget2x2_center else R.layout.widget2x2
            },
        )
    remoteViews.setTextViewTextSizeSp(R.id.date_2x2, 14 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.times_2x2, 14 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.holiday_2x2, 14 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.event_2x2, 14 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.time_2x2, 34 * scale)
    if (widgets.clock) {
        remoteViews.setTextViewTextSizeSp(R.id.time_header_2x2, 22 * scale)
        remoteViews.configureClock(context, R.id.time_2x2)
    }
    remoteViews.setRoundBackground(widgets, context.resources, R.id.widget_layout2x2_background, size)
    remoteViews.setDirection(R.id.widget_layout2x2, context)
    remoteViews.setupForegroundTextColors(
        widgets,
        R.id.time_2x2, R.id.date_2x2, R.id.event_2x2, R.id.times_2x2,
    )
    remoteViews.setupTamilTimeSlot(context.calendarText.language, widgets, clock, R.id.time_header_2x2)
    if (widgets.dynamicColors)
        remoteViews.setColor(
            R.id.time_2x2,
            "setTextColor",
            R.color.widget_accent,
        )

    context.setEventsInWidget(jdn, remoteViews, R.id.holiday_2x2, R.id.event_2x2)

    val owghat = getOwghat(context, prayTimes, clock)
    if (OWGHAT_KEY in widgets.contents && owghat.isNotEmpty()) {
        remoteViews.setTextViewText(R.id.times_2x2, owghat)
        remoteViews.setViewVisibility(R.id.times_2x2, View.VISIBLE)
    } else {
        remoteViews.setViewVisibility(R.id.times_2x2, View.GONE)
    }

    if (!widgets.clock) remoteViews.setTextViewText(R.id.time_2x2, weekDayName)
    remoteViews.setTextViewText(
        R.id.date_2x2,
        buildString {
            append(if (widgets.clock) widgetTitle else mainDateString)
            if (showOtherCalendars && otherCalendarsDates != null) {
                appendLine().append(otherCalendarsDates)
            }
        },
    )

    remoteViews.setOnClickPendingIntent(R.id.widget_layout2x2, context.launchAppPendingIntent())
    return remoteViews
}

@IdRes
private val widget4x2TimesViewsIds =
    listOf(
        R.id.textPlaceholder4times_1_4x2,
        R.id.textPlaceholder4times_2_4x2,
        R.id.textPlaceholder4times_3_4x2,
        R.id.textPlaceholder4times_4_4x2,
        R.id.textPlaceholder4times_5_4x2,
    )

private fun RemoteViews.setupTamilTimeSlot(
    language: Language, widgets: WidgetPreferences, clock: Clock, @IdRes id: Int,
) {
    if (widgets.clock) {
        setupForegroundTextColors(widgets, id)
        if (widgets.dynamicColors) setColor(id, "setTextColor", R.color.widget_accent)
        setTextViewTextOrHideIfEmpty(
            id,
            if (language.isTamil) clock.timeSlot.tamilName else "",
        )
    }
}

private fun PrayTime.widgetTitle(context: Context): String {
    val name = context.getString(stringResId)
    return if (isAthan)
        context.getString(
            com.byagowi.persiancalendar.shared.R.string.prayer_athan,
            name,
        )
    else
        name
}

fun create4x2RemoteViews(
    context: Context,
    size: DpSize?,
    jdn: Jdn,
    date: AbstractDate,
    clock: Clock,
    prayTimes: PrayTimes?,
    preferences: SharedPreferences,
    widgetId: Int,
): RemoteViews {
    val language = context.calendarText.language
    val widgets = context.appSettings.widgets
    val scale = preferences.getWidgetTextScale(widgetId)
    val weekDayName = jdn.weekDay.title(context.calendarText)
    val showOtherCalendars = OTHER_CALENDARS_KEY in widgets.contents
    val remoteViews =
        RemoteViews(
            context.packageName, if (widgets.clock) R.layout.widget4x2_clock else R.layout.widget4x2,
        )

    remoteViews.setTextViewTextSizeSp(
        R.id.textPlaceholder0_4x2, scale * if (widgets.clock) 48 else 40,
    )
    if (widgets.clock)
        remoteViews.setTextViewTextSizeSp(
            R.id.time_header_4x2, (if (language.isTamil) 22f else 48f) * scale,
        )
    remoteViews.setTextViewTextSizeSp(R.id.textPlaceholder1_4x2, 13 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.textPlaceholder2_4x2, 13 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.textPlaceholder4times_1_4x2, 14 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.textPlaceholder4times_2_4x2, 14 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.textPlaceholder4times_3_4x2, 14 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.textPlaceholder4times_4_4x2, 14 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.textPlaceholder4times_5_4x2, 14 * scale)
    remoteViews.setTextViewTextSizeSp(R.id.event_4x2, 13 * scale)

    if (widgets.clock) remoteViews.configureClock(context, R.id.textPlaceholder0_4x2)
    remoteViews.setRoundBackground(widgets, context.resources, R.id.widget_layout4x2_background, size)
    remoteViews.setDirection(R.id.widget_layout4x2, context)

    remoteViews.setupForegroundTextColors(
        widgets,
        R.id.textPlaceholder0_4x2,
        R.id.textPlaceholder1_4x2,
        R.id.textPlaceholder2_4x2,
        R.id.textPlaceholder4times_3_4x2,
        R.id.textPlaceholder4times_1_4x2,
        R.id.textPlaceholder4times_4_4x2,
        R.id.textPlaceholder4times_2_4x2,
        R.id.textPlaceholder4times_5_4x2,
        R.id.event_4x2,
    )
    remoteViews.setupTamilTimeSlot(context.calendarText.language, widgets, clock, R.id.time_header_4x2)
    if (widgets.dynamicColors)
        remoteViews.setColor(
            R.id.textPlaceholder0_4x2,
            "setTextColor",
            R.color.widget_accent,
        )

    if (!widgets.clock) remoteViews.setTextViewText(R.id.textPlaceholder0_4x2, weekDayName)
    remoteViews.setTextViewText(
        R.id.textPlaceholder1_4x2,
        buildString {
            if (widgets.clock) append(jdn.weekDay.title(context.calendarText) + "\n")
            append(context.calendarText.formatDate(date, calendarNameInLinear = showOtherCalendars))
            if (showOtherCalendars) appendLine().append(context.dateStringOfOtherCalendars(jdn, "\n"))
        },
    )

    if (prayTimes != null && OWGHAT_KEY in widgets.contents) {
        // Set text of owghats
        val times = context.timesToShow(clock, prayTimes)
        val next = prayTimes.upcomingPrayer(times, clock, context::tomorrowPrayTimes)
        widget4x2TimesViewsIds.zip(times).forEach { [viewId, prayTime] ->
            val timeClock = prayTimes[prayTime]
            remoteViews.setTextViewText(
                viewId,
                buildString {
                    appendLine(prayTime.widgetTitle(context))
                    append(timeClock.toFormattedString(context.calendarText, printAmPm = false))
                },
            )
            remoteViews.setupForegroundTextColors(widgets, viewId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) remoteViews.setViewAlpha(viewId, 1f)
            if (next == null || next.tomorrow || prayTime != next.prayer) {
                if (widgets.dynamicColors) {
                    remoteViews.setViewAlpha(viewId, .6f)
                    remoteViews.setColor(viewId, "setTextColor", R.color.widget_foreground)
                } else {
                    remoteViews.setTextColor(
                        viewId, ColorUtils.setAlphaComponent(widgets.textColor, 180),
                    )
                }
            }
        }

        if (next != null) {
            val date = GregorianCalendar()
            val now = date.timeInMillis
            if (next.tomorrow) date.add(GregorianCalendar.DAY_OF_MONTH, 1)
            val trigger = prayTimeInMillis(date, next.time, date.prayTimeOffsetMillis())
            val difference = Clock((trigger - now).coerceAtLeast(0L).milliseconds / 1.hours)
            remoteViews.setTextViewText(
                R.id.textPlaceholder2_4x2,
                context.getString(
                    com.byagowi.persiancalendar.shared.R.string.n_till,
                    difference.asRemainingTime(context.resources, context.calendarText, short = language.isTamil),
                    context.getString(next.prayer.stringResId),
                ),
            )
        }

        val pendingIntent =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, Widget4x2::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        remoteViews.setOnClickPendingIntent(R.id.refresh_wrapper, pendingIntent)

        remoteViews.setViewVisibility(R.id.widget4x2_times, View.VISIBLE)
        remoteViews.setViewVisibility(
            R.id.textPlaceholder2_4x2, if (next == null) View.GONE else View.VISIBLE,
        )
    } else {
        remoteViews.setViewVisibility(R.id.widget4x2_times, View.GONE)
        remoteViews.setViewVisibility(R.id.textPlaceholder2_4x2, View.GONE)
    }

    context.setEventsInWidget(jdn, remoteViews, R.id.holiday_4x2, R.id.event_4x2)

    remoteViews.setOnClickPendingIntent(R.id.widget_layout4x2, context.launchAppPendingIntent())
    return remoteViews
}

fun createWeekViewRemoteViews(
    context: Context,
    size: DpSize?,
    date: AbstractDate,
    today: Jdn,
    preferences: SharedPreferences,
    widgetId: Int,
): RemoteViews {
    val [language, numeral] = context.calendarText
    val mainCalendar = context.appSettings.calendars.mainCalendar
    val widgets = context.appSettings.widgets
    val scale = preferences.getWidgetTextScale(widgetId)
    val weekDays =
        listOf(
            Triple(today - 3, R.id.textWeekDayText1, R.id.textWeekDayNumber1),
            Triple(today - 2, R.id.textWeekDayText2, R.id.textWeekDayNumber2),
            Triple(today - 1, R.id.textWeekDayText3, R.id.textWeekDayNumber3),
            Triple(today, R.id.textWeekDayText4, R.id.textWeekDayNumber4),
            Triple(today + 1, R.id.textWeekDayText5, R.id.textWeekDayNumber5),
            Triple(today + 2, R.id.textWeekDayText6, R.id.textWeekDayNumber6),
            Triple(today + 3, R.id.textWeekDayText7, R.id.textWeekDayNumber7),
        )

    val remoteViews = RemoteViews(context.packageName, R.layout.widget_week_view)
    remoteViews.setDirection(R.id.widget_layout_week_view, context)
    remoteViews.setRoundBackground(widgets, context.resources, R.id.widget_layout_week_view_background, size)

    val weekDaysViews = weekDays.flatMap { listOf(it.second, it.third) } + R.id.textDate
    remoteViews.setupForegroundTextColors(widgets, *weekDaysViews.toIntArray())

    val holidaysColor =
        if (widgets.dynamicColors) {
            context.getColor(android.R.color.system_accent1_300)
        } else {
            0xFFE51C23.toInt()
        }

    remoteViews.setTextViewTextSizeSp(R.id.textDate, 14 * scale)

    val deviceEvents = context.readDaysDeviceEvents(today - 3, 7.days, limit = 750)
    weekDays.forEachIndexed { index, [day, weekDayNameViewId, weekDayNumberViewId] ->
        remoteViews.setTextViewTextSizeSp(weekDayNameViewId, 14 * scale)
        remoteViews.setTextViewTextSizeSp(weekDayNumberViewId, 14 * scale)
        val events = context.eventsRepository.getEvents(day, deviceEvents)
        val isHoliday = events.any { it.isHoliday } || day.weekDay in context.appSettings.week.weekends

        if (isHoliday) remoteViews.setTextColor(weekDayNumberViewId, holidaysColor)

        if (index == 3) {
            // the day is today
            val drawable = context.resources.getDrawableOrFallback(R.drawable.hollow_circle)
            drawable.colorFilter =
                BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
                    if (widgets.dynamicColors) {
                        if (isSystemInDarkTheme(context.resources.configuration)) Color.WHITE else Color.BLACK
                    } else {
                        widgets.textColor
                    },
                    BlendModeCompat.SRC_ATOP,
                )
            remoteViews.setImageViewBitmap(
                R.id.today_background,
                drawable.toBitmap(
                    32.dp.roundToPx(context.resources),
                    32.dp.roundToPx(context.resources),
                ),
            )
        } else {
            val weekDayNameColor =
                when {
                    widgets.dynamicColors ->
                        if (isSystemInDarkTheme(context.resources.configuration)) Color.WHITE else Color.BLACK

                    else -> widgets.textColor
                }
            val weekDayNameColorInt =
                ColorUtils.setAlphaComponent(
                    weekDayNameColor,
                    (AppBlendAlpha * 255).toInt(),
                )

            remoteViews.setTextColor(weekDayNameViewId, weekDayNameColorInt)
        }
        remoteViews.setContentDescription(weekDayNameViewId, day.weekDay.title(context.calendarText))
        remoteViews.setTextViewText(weekDayNameViewId, day.weekDay.shortTitle(context.calendarText))

        val dayOfMonth = (day on mainCalendar).dayOfMonth
        remoteViews.setTextViewText(weekDayNumberViewId, numeral.format(dayOfMonth))

        val action = jdnActionKey + day.value
        remoteViews.setOnClickPendingIntent(
            weekDayNumberViewId, context.launchAppPendingIntent(action),
        )
        remoteViews.setInt(
            weekDayNumberViewId, "setBackgroundResource", R.drawable.widget_month_day_ripple,
        )
    }

    remoteViews.setTextViewText(
        R.id.textDate, language.my.format(date.monthName(context.calendarText), numeral.format(date.year)),
    )

    remoteViews.setOnClickPendingIntent(
        R.id.widget_layout_week_view, context.launchAppPendingIntent(),
    )
    return remoteViews
}

private fun SharedPreferences.getWidgetTextScale(widgetId: Int): Float =
    getFloat(PREF_WIDGET_TEXT_SCALE + widgetId, DEFAULT_WIDGET_TEXT_SCALE)

private fun Context.timesToShow(clock: Clock, prayTimes: PrayTimes): List<PrayTime> {
    return if (appSettings.prayerSettings.method.isJafari) {
        if (clock.value in prayTimes.dhuhr..prayTimes.isha) {
            PrayTime.timesBetweenDhuhrAndIshaForJafari
        } else {
            PrayTime.timesNotBetweenDhuhrAndIshaForJafari
        }
    } else {
        PrayTime.athans
    }
}

private fun Context.setEventsInWidget(
    jdn: Jdn, remoteViews: RemoteViews, holidaysId: Int, eventsId: Int,
) {
    val widgets = appSettings.widgets
    val events = eventsRepository.getEvents(jdn, deviceCalendarEvents)
    val holidays =
        calendarText.getEventsTitle(
            events,
            holiday = true,
            showDeviceCalendarEvents = true,
            insertRLM = resources.isRtl(calendarText.language),
            addIsHoliday = highTextContrastEnabled,
        )
    remoteViews.setTextViewTextOrHideIfEmpty(holidaysId, holidays)
    if (touchExplorationEnabled) remoteViews.setContentDescription(holidaysId, holidays)

    val nonHolidays =
        if (NON_HOLIDAYS_EVENTS_KEY in widgets.contents)
            calendarText.getEventsTitle(
                events,
                holiday = false,
                showDeviceCalendarEvents = true,
                insertRLM = resources.isRtl(calendarText.language),
                addIsHoliday = false,
            )
        else
            ""
    remoteViews.setTextViewTextOrHideIfEmpty(eventsId, nonHolidays)

    if (!widgets.dynamicColors)
        remoteViews.setInt(
            holidaysId, "setTextColor", 0xFFFF8A65.toInt(),
        )
}

private var latestPostedNotification: NotificationData? = null

private fun updateNotification(
    context: Context, title: String, otherCalendarsDates: String?, jdn: Jdn, date: AbstractDate,
    prayTimes: PrayTimes?, clock: Clock,
) {
    val [language, numeral] = context.calendarText
    val widgets = context.appSettings.widgets
    val preferences = context.preferences
    if (!preferences.getBoolean(PREF_NOTIFY_DATE, DEFAULT_NOTIFY_DATE)) {
        val notificationManager = context.getSystemService<NotificationManager>()
        latestPostedNotification = null
        notificationManager?.cancel(NOTIFICATION_ID_LOW_PRIORITY)
        notificationManager?.cancel(NOTIFICATION_ID_DEFAULT_PRIORITY)
        return
    }

    val isLargeDayNumberOnNotification =
        preferences.getBoolean(PREF_LARGE_DAY_NUMBER_ON_NOTIFICATION, DEFAULT_LARGE_ICON_ON_NOTIFICATION)
    val timesToShow =
        if (prayTimes != null && OWGHAT_KEY in widgets.contents) {
            if (isLargeDayNumberOnNotification)
                listOf(
                    PrayTime.FAJR, PrayTime.DHUHR, PrayTime.MAGHRIB,
                )
            else
                context.timesToShow(clock, prayTimes)
        } else {
            null
        }

    val nextPrayTime = timesToShow?.let { prayTimes?.nextPrayerToday(it, clock) }

    val notificationData =
        NotificationData(
            title = title,
            otherCalendarsDates = otherCalendarsDates,
            jdn = jdn,
            date = date,
            owghat = getOwghat(context, prayTimes, clock),
            prayTimes = prayTimes,
            nextPrayTime = nextPrayTime,
            timesToShow = timesToShow,
            isRtl = context.resources.isRtl(language),
            events = context.eventsRepository.getEvents(jdn, deviceCalendarEvents),
            isTalkBackEnabled = context.touchExplorationEnabled,
            isHighTextContrastEnabled = context.highTextContrastEnabled,
            isNotifyDateOnLockScreen = preferences.getBoolean(
                PREF_NOTIFY_DATE_LOCK_SCREEN, DEFAULT_NOTIFY_DATE_LOCK_SCREEN,
            ),
            isLargeDayNumberOnNotification = isLargeDayNumberOnNotification,
            deviceOccurrences = deviceCalendarEvents.occurrenceKeys(),
            whatToShowOnWidgets = widgets.contents,
            spacedComma = context.calendarText.spacedComma,
            language = language,
            customFontName = context.appearance.customFontName,
            isBoldFont = context.appearance.isBoldFont,
            numeral = numeral,
        )
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || // always update as complains in 8.3.0
        latestPostedNotification != notificationData
    ) {
        if (notificationData.post(context)) latestPostedNotification = notificationData
    }
}

private val notificationTimesViewsIds =
    listOf(
        R.id.head1 to R.id.time1, R.id.head2 to R.id.time2, R.id.head3 to R.id.time3,
        R.id.head4 to R.id.time4, R.id.head5 to R.id.time5,
    )

private data class NotificationData(
    private val title: String,
    private val otherCalendarsDates: String?,
    private val jdn: Jdn,
    private val date: AbstractDate,
    private val owghat: String,
    private val prayTimes: PrayTimes?,
    private val nextPrayTime: PrayTime?,
    private val timesToShow: List<PrayTime>?,
    private val isRtl: Boolean,
    private val events: List<CalendarEvent<*>>,
    private val isTalkBackEnabled: Boolean,
    private val isHighTextContrastEnabled: Boolean,
    private val isNotifyDateOnLockScreen: Boolean,
    private val isLargeDayNumberOnNotification: Boolean,
    // The rendered title includes the time, which CalendarEvent.equals does not compare.
    private val deviceOccurrences: List<DeviceCalendarEventsStore.OccurrenceKey>,
    private val whatToShowOnWidgets: Set<String>,
    private val spacedComma: String,
    private val language: Language,
    private val customFontName: String?,
    private val numeral: Numeral,
    private val isBoldFont: Boolean,
) {
    @CheckResult
    fun post(context: Context): Boolean {
        val useDefaultPriority = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && isNotifyDateOnLockScreen
        val notificationId = if (useDefaultPriority) NOTIFICATION_ID_DEFAULT_PRIORITY else NOTIFICATION_ID_LOW_PRIORITY
        val notificationManager = context.getSystemService<NotificationManager>() ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(
                    notificationId.toString(),
                    context.getString(com.byagowi.persiancalendar.shared.R.string.app_name),
                    if (useDefaultPriority)
                        NotificationManager.IMPORTANCE_DEFAULT
                    else
                        NotificationManager.IMPORTANCE_LOW,
                )
            if (useDefaultPriority) {
                channel.setSound(null, null)
                channel.enableVibration(false)
            }
            channel.setShowBadge(false)
            notificationManager.createNotificationChannel(channel)
        }

        val builder =
            NotificationCompat
                .Builder(context, notificationId.toString())
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setWhen(0)
                .setContentIntent(context.launchAppPendingIntent())
                .setVisibility(
                    if (isNotifyDateOnLockScreen)
                        NotificationCompat.VISIBILITY_PUBLIC
                    else
                        NotificationCompat.VISIBILITY_SECRET,
                ).setContentTitle(title)
                .setContentText(
                    when {
                        isTalkBackEnabled -> {
                            context.getA11yDaySummary(
                                jdn = jdn,
                                isToday = false, // Don't set isToday, per a feedback
                                deviceCalendarEvents = deviceCalendarEvents,
                                withZodiac = true,
                                withOtherCalendars = true,
                                withTitle = false,
                            ) + if (owghat.isEmpty()) "" else spacedComma + owghat
                        }

                        else -> {
                            otherCalendarsDates
                        }
                    },
                )

        val customFontFile = if (customFontName != null) resolveCustomFontPath(context) else null
        // Dynamic small icon generator, usually disabled as it needs API 23 and, we need to have
        // the other path anyway
        if (when {
                customFontFile != null || isBoldFont -> {
                    true
                }
                // Nepali has 32 days months, necessary to use bitmap provided icons
                date.calendar == Calendar.NEPALI -> {
                    true
                }
                else -> {
                    when (numeral) {
                        // Numerals we have dedicated image files, 'true' means better to use bitmap
                        Numeral.ARABIC, Numeral.ARABIC_INDIC, Numeral.PERSIAN -> false
                        else -> true
                    }
                }
            }
        ) {
            val icon = createStatusIcon(date.dayOfMonth, numeral, customFontFile, isBoldFont)
            builder.setSmallIcon(IconCompat.createWithBitmap(icon))
        } else {
            builder.setSmallIcon(getDayIconResource(date.dayOfMonth, numeral))
        }
        if (isLargeDayNumberOnNotification) {
            builder.setLargeIcon(
                createStatusIcon(
                    dayOfMonth = date.dayOfMonth,
                    numeral = numeral,
                    customFontFile = customFontFile,
                    isBoldFont = context.appearance.isBoldFont,
                    color = 0xFF929292.toInt(),
                    addShadow = true,
                ),
            )
        }

        // Night mode doesn't like our custom notifications in Samsung and HTC One UI,
        // apparently fixed in newer version of Samsung UI
        val shouldDisableCustomNotification =
            when (Build.BRAND) {
                "samsung", "htc" -> isSystemInDarkTheme(context.resources.configuration)
                else -> false
            } && Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE

        if (!isTalkBackEnabled) {
            val holidays =
                context.calendarText.getEventsTitle(
                    events,
                    holiday = true,
                    showDeviceCalendarEvents = true,
                    insertRLM = isRtl,
                    addIsHoliday = shouldDisableCustomNotification || isHighTextContrastEnabled,
                )

            val nonHolidays =
                if (NON_HOLIDAYS_EVENTS_KEY in whatToShowOnWidgets)
                    context.calendarText.getEventsTitle(
                        events,
                        holiday = false,
                        showDeviceCalendarEvents = true,
                        insertRLM = isRtl,
                        addIsHoliday = false,
                    )
                else
                    ""

            val notificationOwghat = if (OWGHAT_KEY in whatToShowOnWidgets) owghat else ""

            if (shouldDisableCustomNotification) {
                val content =
                    listOf(
                        otherCalendarsDates, holidays.trim(), nonHolidays, notificationOwghat,
                    ).filterNot { it.isNullOrBlank() }.joinToString("\n")
                builder.setStyle(NotificationCompat.BigTextStyle().bigText(content))
            } else {
                builder.setCustomContentView(
                    RemoteViews(
                        context.packageName, R.layout.custom_notification,
                    ).also {
                        it.setDirection(R.id.custom_notification_root, context)
                        it.setTextViewText(R.id.title, title)
                        it.setTextViewTextOrHideIfEmpty(R.id.body, otherCalendarsDates.orEmpty())
                    },
                )

                if (holidays.isNotBlank() || nonHolidays.isNotBlank() || timesToShow != null)
                    builder.setCustomBigContentView(
                        RemoteViews(
                            context.packageName, R.layout.custom_notification_big,
                        ).also {
                            it.setDirection(R.id.custom_notification_root, context)
                            it.setTextViewText(R.id.title, title)
                            it.setTextViewTextOrHideIfEmpty(R.id.body, otherCalendarsDates.orEmpty())
                            it.setTextViewTextOrHideIfEmpty(R.id.holidays, holidays)
                            it.setTextViewTextOrHideIfEmpty(R.id.nonholidays, nonHolidays)
                            it.setViewVisibility(
                                R.id.times, if (timesToShow == null) View.GONE else View.VISIBLE,
                            )
                            if (timesToShow != null && prayTimes != null) {
                                notificationTimesViewsIds
                                    .zip(
                                        timesToShow,
                                    ) { [headViewId, timeViewId], prayTime ->
                                        it.setTextViewText(
                                            headViewId,
                                            prayTime.widgetTitle(context),
                                        )
                                        it.setTextViewText(
                                            timeViewId,
                                            prayTimes[prayTime].toFormattedString(
                                                context.calendarText, printAmPm = false,
                                            ),
                                        )
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            val alpha = if (prayTime == nextPrayTime) 1f else .6f
                                            it.setViewAlpha(headViewId, alpha)
                                            it.setViewAlpha(timeViewId, alpha)
                                        }
                                    }.let {}
                                it.setTextViewTextOrHideIfEmpty(
                                    R.id.city,
                                    context.appSettings.location.cityName
                                        .takeIf { OWGHAT_LOCATION_KEY in whatToShowOnWidgets }
                                        .orEmpty(),
                                )
                            } else {
                                it.setViewVisibility(R.id.city, View.GONE)
                            }
                        },
                    )

                builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
            }
        }

        if (BuildConfig.DEVELOPMENT) builder.setWhen(System.currentTimeMillis())

        notificationManager.cancel(if (notificationId == NOTIFICATION_ID_DEFAULT_PRIORITY) NOTIFICATION_ID_LOW_PRIORITY else NOTIFICATION_ID_DEFAULT_PRIORITY)
        notificationManager.notify(notificationId, builder.build())
        return true
    }
}

private fun RemoteViews.setRoundBackground(
    widgets: WidgetPreferences,
    resources: Resources,
    @IdRes viewId: Int,
    size: DpSize?,
    @ColorInt color: Int = widgets.backgroundColor,
) {
    when {
        widgets.dynamicColors -> {
            setImageViewResource(viewId, R.drawable.widget_background)
            setViewAlpha(viewId, 1 - widgets.transparency)
        }

        color == DEFAULT_SELECTED_WIDGET_BACKGROUND_COLOR -> {
            setImageViewResource(viewId, 0)
        }
        else -> {
            val roundBackground = createRoundedBitmap(resources, size, color, roundPixelSize)
            setImageViewBitmap(viewId, roundBackground)
        }
    }
}

fun RemoteViews.setDirection(@IdRes viewId: Int, context: Context) {
    val direction =
        when {
            // Apply RTL for Arabic script locales anyway just in case something went wrong
            context.calendarText.language.isArabicScript -> View.LAYOUT_DIRECTION_RTL
            else -> context.resources.configuration.layoutDirection
        }
    setViewLayoutDirection(viewId, direction)
}

private fun RemoteViews.configureClock(context: Context, @IdRes viewId: Int) {
    if (context.appSettings.forceIranTime) setTextClockTimeZone(viewId, IRAN_TIMEZONE_ID)
    val clockFormat = if (context.calendarText.clockIn24) "kk:mm" else "h:mm"
    setTextClockFormat12Hour(viewId, clockFormat)
    setTextClockFormat24Hour(viewId, clockFormat)
}

private fun RemoteViews.setupForegroundTextColors(widgets: WidgetPreferences, @IdRes vararg ids: Int) {
    ids.forEach {
        if (widgets.dynamicColors)
            setColor(it, "setTextColor", R.color.widget_foreground)
        else
            setTextColor(it, widgets.textColor)
    }
}

private fun RemoteViews.setTextViewTextOrHideIfEmpty(viewId: Int, text: CharSequence) {
    if (text.isBlank()) {
        setViewVisibility(viewId, View.GONE)
    } else {
        setViewVisibility(viewId, View.VISIBLE)
        setTextViewText(viewId, text.trim())
    }
}

fun Context.launchAppPendingIntent(
    action: String? = null,
    isMutable: Boolean = false,
): PendingIntent? {
    val mainCalendar = this.appSettings.calendars.mainCalendar
    val activityIntent =
        if (preferences.dynamicIconEnabled(mainCalendar, calendarText.language) == true) {
            val [_, _, dayOfMonth] = Jdn.today(calendarTimeZone) on mainCalendar
            Intent.makeMainActivity(
                ComponentName(this, "$dynamicIconActivityNamePrefix$dayOfMonth"),
            )
        } else {
            Intent(this, MainActivity::class.java)
        }
    return PendingIntent.getActivity(
        this, 0,
        activityIntent.setAction(action).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK.let {
                if (action != null) it or Intent.FLAG_ACTIVITY_CLEAR_TASK else it
            },
        ),
        PendingIntent.FLAG_UPDATE_CURRENT or
            when {
                isMutable -> PendingIntent.FLAG_MUTABLE
                else -> PendingIntent.FLAG_IMMUTABLE
            },
    )
}

private fun Context.launchAgeWidgetConfigurationAppPendingIntent(widgetId: Int): PendingIntent? {
    return PendingIntent.getActivity(
        this,
        0,
        Intent(
            this, WidgetAgeConfigureActivity::class.java,
        ).setAction(AppWidgetManager.EXTRA_APPWIDGET_ID + widgetId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
