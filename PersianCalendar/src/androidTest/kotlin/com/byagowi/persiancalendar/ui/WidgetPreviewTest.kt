package com.byagowi.persiancalendar.ui

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Parcel
import android.util.SizeF
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SdkSuppress
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_AZERI_ALTERNATIVE_PERSIAN_MONTHS
import com.byagowi.persiancalendar.PREF_EASTERN_GREGORIAN_ARABIC_MONTHS
import com.byagowi.persiancalendar.PREF_ENGLISH_GREGORIAN_PERSIAN_MONTHS
import com.byagowi.persiancalendar.PREF_ENGLISH_WEEKDAYS_IN_IRAN_ENGLISH
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.PREF_OTHER_CALENDARS_KEY
import com.byagowi.persiancalendar.PREF_WIDGET_TEXT_SCALE
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.eventsRepository
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.global.updateStoredPreference
import com.byagowi.persiancalendar.service.ScheduleRows
import com.byagowi.persiancalendar.service.maxInlineScheduleRows
import com.byagowi.persiancalendar.ui.settings.widgetnotification.BaseWidgetConfigurationActivity
import com.byagowi.persiancalendar.ui.settings.widgetnotification.WidgetMapConfigurationActivity
import com.byagowi.persiancalendar.ui.settings.widgetnotification.WidgetMonthViewConfigurationActivity
import com.byagowi.persiancalendar.ui.settings.widgetnotification.WidgetWeekViewConfigurationActivity
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.scheduleAdapterIntent
import com.byagowi.persiancalendar.utils.scheduleSizes
import com.byagowi.persiancalendar.utils.scheduleWidthCells
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

class WidgetPreviewTest {
    private val context = checkNotNull(ApplicationProvider.getApplicationContext<Context>())
    private val widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    @Test
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.S_V2)
    fun scheduleCollectionsKeepRowsAndAdaptDayLabels() {
        updateStoredPreference(context)
        val rows = ScheduleRows(context, Jdn.today(), DeviceCalendarEventsStore.empty())
        assertTrue(rows.count >= 3) // Today's header, first item and trailing spacer.
        for (size in scheduleSizes) {
            val collection = rows.collection(size.scheduleWidthCells)
            assertEquals(rows.count, collection.itemCount)
            assertTrue(collection.hasStableIds())
            repeat(rows.count) { assertEquals(it.toLong(), collection.getItemId(it)) }
            val first = checkNotNull(collection.getItemView(1).apply(context, FrameLayout(context)))
            assertEquals(
                if (size.scheduleWidthCells < 3) View.GONE else View.VISIBLE,
                checkNotNull(first.findViewById<View>(R.id.day_wrapper)).visibility,
            )
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.S_V2)
    fun bothScheduleWidthsFitInOneUpdate() {
        updateStoredPreference(context)
        val rows = ScheduleRows(context, Jdn.today(), DeviceCalendarEventsStore.empty())
        val views =
            RemoteViews(
                scheduleSizes.associate { size ->
                    val builder = RemoteViews.RemoteCollectionItems.Builder()
                    repeat(maxInlineScheduleRows) {
                        val row = rows.viewAt(1, size.scheduleWidthCells)
                        row.setTextViewText(R.id.event, "x".repeat(512))
                        builder.addItem(it.toLong(), row)
                    }
                    SizeF(size.width, size.height) to
                        RemoteViews(context.packageName, R.layout.widget_schedule)
                            .apply { setRemoteAdapter(R.id.widget_schedule_content, builder.build()) }
                }
            )
        val parcel = Parcel.obtain()
        val size =
            runCatching {
                views.writeToParcel(parcel, 0)
                parcel.dataSize()
            }
        parcel.recycle()
        val bytes = size.getOrThrow()
        assertTrue("Schedule size $bytes bytes", bytes < 512 * 1024)
    }

    @Test
    fun scheduleWidthsUseDistinctAdapters() {
        val [narrow, wide] = scheduleSizes.map { it.scheduleWidthCells }
        assertTrue(narrow < 3 && wide >= 3)
        val adapter = scheduleAdapterIntent(context, narrow, widgetId)
        assertFalse(adapter.filterEquals(scheduleAdapterIntent(context, wide, widgetId)))
    }

    @Test
    fun scheduleAdapterTracksLabelsAndAdditionalCalendars() {
        val labels =
            mapOf(
                Language.FA to PREF_ENGLISH_GREGORIAN_PERSIAN_MONTHS,
                Language.AR to PREF_EASTERN_GREGORIAN_ARABIC_MONTHS,
                Language.AZB to PREF_AZERI_ALTERNATIVE_PERSIAN_MONTHS,
                Language.EN_IR to PREF_ENGLISH_WEEKDAYS_IN_IRAN_ENGLISH,
            )
        val saved = context.preferences.all

        fun adapter(): Intent {
            updateStoredPreference(context)
            return scheduleAdapterIntent(context, 3, widgetId)
        }
        val outcome =
            runCatching {
                for ([language, key] in labels) {
                    context.preferences.edit {
                        putString(PREF_APP_LANGUAGE, language.code)
                        putBoolean(key, false)
                    }
                    val original = adapter()
                    assertTrue(original.filterEquals(adapter()))
                    context.preferences.edit { putBoolean(key, true) }
                    assertFalse(key, original.filterEquals(adapter()))
                }
                context.preferences.edit {
                    putString(PREF_MAIN_CALENDAR_KEY, "SHAMSI")
                    putString(PREF_OTHER_CALENDARS_KEY, "GREGORIAN")
                }
                val original = adapter()
                context.preferences.edit { putString(PREF_OTHER_CALENDARS_KEY, "GREGORIAN,ISLAMIC") }
                assertFalse(original.filterEquals(adapter()))
            }
        context.preferences.edit {
            for (key in labels.values) {
                val value = saved[key] as? Boolean
                if (value == null) remove(key) else putBoolean(key, value)
            }
            for (key in listOf(PREF_APP_LANGUAGE, PREF_MAIN_CALENDAR_KEY, PREF_OTHER_CALENDARS_KEY)) {
                putString(key, saved[key] as? String)
            }
        }
        updateStoredPreference(context)
        outcome.getOrThrow()
    }

    @Test
    fun accessibilityFollowsActivityResume() {
        launch(WidgetWeekViewConfigurationActivity::class.java).use { scenario ->
            scenario.moveToState(Lifecycle.State.CREATED)
            scenario.moveToState(Lifecycle.State.RESUMED)
            scenario.onActivity {
                assertEquals(it.touchExplorationEnabled, it.touchExploration)
                assertEquals(it.highTextContrastEnabled, it.highTextContrast)
            }
        }
    }

    private fun launch(type: Class<out BaseWidgetConfigurationActivity>) =
        checkNotNull(
            ActivityScenario.launch<BaseWidgetConfigurationActivity>(
                Intent(context, type).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
            )
        )

    private fun ActivityScenario<BaseWidgetConfigurationActivity>.awaitPreview(
        ready: (BaseWidgetConfigurationActivity) -> Boolean,
    ) = runBlocking {
        withTimeout(15_000.milliseconds) {
            var displayed = false
            while (!displayed) {
                onActivity { displayed = ready(it) }
                if (!displayed) delay(50.milliseconds)
            }
        }
    }

    @Test
    fun monthAndMapPreviewsRender() {
        val previews =
            listOf(
                WidgetMonthViewConfigurationActivity::class.java,
                WidgetMapConfigurationActivity::class.java,
            )
        for (type in previews) {
            launch(type).use { scenario ->
                scenario.awaitPreview { it.findViewById<ImageView>(R.id.image)?.drawable != null }
            }
        }
    }

    @Test
    fun weekPreviewUsesLatestScaleWithoutRebuildingEvents() {
        val key = PREF_WIDGET_TEXT_SCALE + widgetId
        val saved = context.preferences.all[key] as? Float
        context.preferences.edit { putFloat(key, 1f) }
        val outcome =
            runCatching {
                launch(WidgetWeekViewConfigurationActivity::class.java).use { scenario ->
                    val repository = context.eventsRepository
                    var originalSize = 0f
                    scenario.awaitPreview {
                        originalSize = it.findViewById<TextView>(R.id.textWeekDayNumber1)?.textSize ?: 0f
                        originalSize > 0f
                    }
                    scenario.onActivity {
                        for (scale in listOf(1.5f, .75f, 2f)) {
                            context.preferences.edit { putFloat(key, scale) }
                        }
                    }
                    scenario.awaitPreview {
                        (it.findViewById<TextView>(R.id.textWeekDayNumber1)?.textSize ?: 0f) > originalSize * 1.6f
                    }
                    assertSame(repository, context.eventsRepository)
                }
            }
        context.preferences.edit { if (saved == null) remove(key) else putFloat(key, saved) }
        outcome.getOrThrow()
    }
}
