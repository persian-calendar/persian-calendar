package com.byagowi.persiancalendar

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.core.content.edit
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.startWorker
import com.byagowi.persiancalendar.utils.update

abstract class WidgetProvider : AppWidgetProvider() {
    // onReceive will be called on any kind of calls to widget provider
    // such as onUpdate so no need to implement that specifically
    override fun onReceive(context: Context?, intent: Intent?) {
        super.onReceive(context, intent)
        context ?: return
        startWorker(context)
        val result = goAsync()
        update(context, intent?.action == AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED)
            .invokeOnCompletion { result?.finish() }
    }

    protected open val preferenceKeys = listOf(PREF_WIDGET_TEXT_SCALE)

    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) {
        restorePreferences(context.preferences, oldWidgetIds, newWidgetIds)
    }

    internal fun restorePreferences(
        preferences: SharedPreferences, oldIds: IntArray, newIds: IntArray,
    ) {
        if (oldIds.size != newIds.size || oldIds.isEmpty()) return
        // Read from one snapshot so overlapping ID mappings cannot overwrite later sources.
        val saved = preferences.all
        preferences.edit {
            oldIds.forEach { id -> preferenceKeys.forEach { remove(it + id) } }
            oldIds.forEachIndexed { index, oldId ->
                preferenceKeys.forEach { prefix ->
                    val key = prefix + newIds[index]
                    when (val value = saved[prefix + oldId]) {
                        is Float -> putFloat(key, value)
                        is Long -> putLong(key, value)
                        is String -> putString(key, value)
                        else -> remove(key)
                    }
                }
            }
        }
    }

    override fun onDeleted(context: Context?, appWidgetIds: IntArray?) {
        if (context == null || appWidgetIds == null || appWidgetIds.isEmpty()) return
        super.onDeleted(context, appWidgetIds)
        context.preferences.edit {
            appWidgetIds.forEach { id -> preferenceKeys.forEach { remove(it + id) } }
        }
    }
}

class Widget1x1 : WidgetProvider()

class Widget2x2 : WidgetProvider()

class Widget4x1 : WidgetProvider()

class Widget4x2 : WidgetProvider()

class WidgetMap : WidgetProvider()

class WidgetMoon : WidgetProvider()

class WidgetSunView : WidgetProvider()

class WidgetMonth : WidgetProvider()

class WidgetMonthView : WidgetProvider()

class WidgetSchedule : WidgetProvider()

class WidgetWeekView : WidgetProvider()

class AgeWidget : WidgetProvider() {
    override val preferenceKeys =
        super.preferenceKeys +
            listOf(
                PREF_SELECTED_WIDGET_BACKGROUND_COLOR,
                PREF_SELECTED_WIDGET_TEXT_COLOR,
                PREF_SELECTED_DATE_AGE_WIDGET,
                PREF_SELECTED_DATE_AGE_WIDGET_START,
                PREF_TITLE_AGE_WIDGET,
            )
}
