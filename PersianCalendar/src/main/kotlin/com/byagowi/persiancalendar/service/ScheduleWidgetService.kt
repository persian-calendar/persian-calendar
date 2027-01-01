package com.byagowi.persiancalendar.service

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.graphics.Color
import android.os.Build
import android.provider.CalendarContract
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.widget.RemoteViewsCompat.setImageViewColorFilter
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.entities.eventsRepository
import com.byagowi.persiancalendar.entities.get
import com.byagowi.persiancalendar.entities.shortTitle
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.global.holidayString
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.nothingScheduledString
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.prayTimesTitles
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.ui.calendar.eventTextColor
import com.byagowi.persiancalendar.utils.calculatePrayTimes
import com.byagowi.persiancalendar.utils.calendar
import com.byagowi.persiancalendar.utils.calendarText
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import com.byagowi.persiancalendar.utils.eventKey
import com.byagowi.persiancalendar.utils.getEnabledAlarms
import com.byagowi.persiancalendar.utils.jdnActionKey
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.monthName
import com.byagowi.persiancalendar.utils.prayTimeInMillis
import com.byagowi.persiancalendar.utils.prayTimeOffsetMillis
import com.byagowi.persiancalendar.utils.readTwoWeekDeviceEvents
import com.byagowi.persiancalendar.utils.withOccurrence
import io.github.persiancalendar.calendar.AbstractDate
import java.util.GregorianCalendar
import java.util.concurrent.atomic.AtomicLong

class ScheduleWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        EventsViewFactory(this.applicationContext, intent.getIntExtra(widgetWidthCellKey, -1))
}

const val widgetWidthCellKey = "width"

private val calendarRevision = AtomicLong()
internal val scheduleCalendarRevision get() = calendarRevision.get()

private class EventsViewFactory(
    val context: Context,
    val widthCells: Int,
) : RemoteViewsService.RemoteViewsFactory {
    // Today's event list cannot detect edits to the other thirteen days.
    private val observer =
        object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                calendarRevision.incrementAndGet()
            }
        }

    override fun onCreate() {
        if (context.appSettings.deviceCalendars.enabled)
            runCatching {
                context.contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
            }.onFailure(logException)
    }

    override fun onDestroy() {
        runCatching { context.contentResolver.unregisterContentObserver(observer) }.onFailure(logException)
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = true

    @Volatile
    private var rows: ScheduleRows? = null

    override fun onDataSetChanged() {
        val today = Jdn.today(context.calendarTimeZone)
        rows = ScheduleRows(context, today, context.readTwoWeekDeviceEvents(today))
    }

    override fun getCount(): Int = rows?.count ?: 0

    override fun getViewAt(position: Int) =
        rows?.viewAt(position, widthCells)
            ?: RemoteViews(context.packageName, R.layout.widget_schedule_item)
}

internal const val maxInlineScheduleRows = 48

internal class ScheduleRows(
    private val context: Context,
    today: Jdn,
    deviceEvents: DeviceCalendarEventsStore,
) {
    private object Spacer

    private data class Header(
        val day: Jdn,
        val date: AbstractDate,
        val secondaryDate: AbstractDate?,
        val withMonth: Boolean,
    )

    private data class Item(
        val value: Any,
        val day: Jdn,
        val date: AbstractDate,
        val secondaryDate: AbstractDate?,
        val today: Boolean,
        val first: Boolean,
    )

    private val calendarText = context.calendarText
    private val items: List<Any> =
        run {
            val calendarSettings = context.appSettings.calendars
            val mainCalendar = calendarSettings.mainCalendar
            val secondaryCalendar = calendarSettings.secondaryCalendar
            val nextPrayer = context.getNextEnabledTime(getEnabledAlarms(context))
            val days = (today..<today + 14).toList()
            val dates = days.map { it on mainCalendar }
            val secondaryDates = secondaryCalendar?.let { calendar -> days.map { it on calendar } }
            var monthChange = false
            var secondaryMonthChange = false
            days
                .map {
                    it to context.eventsRepository.getEvents(it, deviceEvents)
                }.flatMapIndexed { i, [day, events] ->
                    val items =
                        buildList {
                            val shiftWorkTitle = context.appSettings.shiftWork.workTitle(day)
                            if (shiftWorkTitle != null) add(shiftWorkTitle)
                            if (events.isEmpty() && shiftWorkTitle == null && i == 0) {
                                add(nothingScheduledString)
                            } else {
                                addAll(events)
                            }
                            if (nextPrayer != null && i == 0) add(nextPrayer)
                        }
                    val date = dates[i]
                    val secondaryDate = secondaryDates?.let { it[i] }
                    when {
                        i != 0 && items.isEmpty() -> {
                            emptyList()
                        }
                        dates[0].month != date.month && !monthChange -> {
                            monthChange = true
                            if (secondaryDates?.get(0)?.month != secondaryDate?.month) {
                                secondaryMonthChange = true
                            }
                            listOf(Header(day, date, secondaryDate, true))
                        }

                        secondaryDates?.get(0)?.month != secondaryDate?.month && !secondaryMonthChange -> {
                            secondaryMonthChange = true
                            listOf(Header(day, date, secondaryDate, true))
                        }

                        else -> {
                            listOf(Header(day, date, secondaryDate, false))
                        }
                    } + items.mapIndexed { j, item -> Item(item, day, date, secondaryDate, i == 0, j == 0) }
                }
        } + listOf(Spacer)

    val count get() = items.size

    // Both widths share a Binder transaction. Shift names are user-defined and can repeat daily.
    val canInline get() =
        count <= maxInlineScheduleRows &&
            items.none {
                it is Item && it.value is String && it.value.length > 512
            }

    @RequiresApi(Build.VERSION_CODES.S_V2)
    fun collection(widthCells: Int): RemoteViews.RemoteCollectionItems {
        val builder =
            RemoteViews.RemoteCollectionItems
                .Builder()
                .setHasStableIds(true)
                .setViewTypeCount(1)
        items.indices.forEach { builder.addItem(it.toLong(), viewAt(it, widthCells)) }
        return builder.build()
    }

    fun viewAt(position: Int, widthCells: Int): RemoteViews {
        val row = RemoteViews(context.packageName, R.layout.widget_schedule_item)
        val entry = items.getOrNull(position) ?: return row
        row.setInt(R.id.event, "setTextColor", Color.WHITE)

        if (entry == Spacer) {
            row.setOnClickFillInIntent(R.id.widget_schedule_item_root, Intent())
            row.setViewVisibility(R.id.header, View.GONE)
            row.setViewVisibility(R.id.event_parent, View.GONE)
            return row
        }

        (entry as? Header)?.let { header ->
            val headerContent =
                run {
                    val headerFirstPart =
                        if (widthCells < 3) {
                            header.day.weekDay.shortTitle(calendarText) + spacedComma +
                                language.dm.format(
                                    numeral.format(header.date.dayOfMonth),
                                    header.date.monthName(calendarText),
                                )
                        } else {
                            header.date.monthName(calendarText)
                        }
                    header.secondaryDate?.let {
                        language.inParentheses.format(
                            headerFirstPart,
                            if (widthCells < 3)
                                it.calendar.preferredNumeral.format(it.dayOfMonth)
                            else
                                it.monthName(calendarText),
                        )
                    } ?: headerFirstPart
                }
            if (position == 0) {
                row.setViewVisibility(R.id.first_header, View.VISIBLE)
                row.setViewVisibility(R.id.other_header, View.GONE)
                row.setTextViewText(R.id.first_header, headerContent)
            } else if (widthCells < 3 || header.withMonth) {
                row.setViewVisibility(R.id.first_header, View.GONE)
                row.setViewVisibility(R.id.other_header, View.VISIBLE)
                row.setTextViewText(R.id.other_header, headerContent)
            } else {
                row.setViewVisibility(R.id.first_header, View.GONE)
                row.setViewVisibility(R.id.other_header, View.GONE)
            }
            row.setViewVisibility(R.id.header, View.VISIBLE)
            row.setViewVisibility(R.id.event_parent, View.GONE)
            val clickIntent = Intent().putExtra(jdnActionKey, header.day.value)
            row.setOnClickFillInIntent(R.id.widget_schedule_item_root, clickIntent)
            return row
        }

        val item = (entry as? Item).debugAssertNotNull ?: return row
        val event = item.value as? CalendarEvent<*>
        val backgroundColor =
            if (item.value is NextTime) {
                val [title, color] = item.value
                row.setTextViewText(R.id.event, title)
                row.setViewVisibility(R.id.event_time, View.GONE)
                color
            } else {
                val title =
                    when {
                        event?.isHoliday == true -> "[$holidayString] ${event.title}"
                        event is CalendarEvent -> event.title
                        item.value is String -> item.value
                        else -> ""
                    }
                row.setTextViewText(R.id.event, title)
                (event as? CalendarEvent.DeviceCalendarEvent)?.time?.let {
                    row.setTextViewText(R.id.event_time, it)
                    row.setViewVisibility(R.id.event_time, View.VISIBLE)
                } ?: row.setViewVisibility(R.id.event_time, View.GONE)

                if (item.value is String) {
                    ContextCompat.getColor(context, R.color.widget_nothing_scheduled)
                } else if (event is CalendarEvent<*>) {
                    if (event is CalendarEvent.DeviceCalendarEvent) {
                        if (event.color.isEmpty()) Color.GRAY else event.color.toLong().toInt()
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        ContextCompat.getColor(
                            context,
                            if (event.isHoliday)
                                android.R.color.system_accent1_200
                            else
                                android.R.color.system_accent1_100,
                        )
                    } else if (event.isHoliday) {
                        0xFFB0C6FF.toInt()
                    } else {
                        0xFFD9E2FF.toInt()
                    }
                } else {
                    null.debugAssertNotNull ?: Color.TRANSPARENT
                }
            }
        row.setImageViewColorFilter(R.id.event_background, backgroundColor)
        val textColor = eventTextColor(backgroundColor)
        row.setTextColor(R.id.event, textColor)
        row.setTextColor(R.id.event_time, textColor)

        row.setViewVisibility(R.id.header, View.GONE)
        row.setViewVisibility(R.id.event_parent, View.VISIBLE)
        if (widthCells > 2) {
            if (item.first) {
                if (item.today) {
                    if (item.secondaryDate == null) {
                        row.setViewVisibility(R.id.today_first_line, View.VISIBLE)
                        row.setViewVisibility(R.id.today_second_line, View.VISIBLE)
                        row.setViewVisibility(R.id.today_with_secondary_first_line, View.GONE)
                        row.setViewVisibility(R.id.today_with_secondary_second_line, View.GONE)
                        row.setViewVisibility(R.id.day_first_line, View.GONE)
                        row.setViewVisibility(R.id.day_second_line, View.GONE)
                        row.setInt(
                            R.id.day_wrapper, "setBackgroundResource",
                            R.drawable.widget_schedule_day_today,
                        )
                    } else {
                        row.setViewVisibility(R.id.today_first_line, View.GONE)
                        row.setViewVisibility(R.id.today_second_line, View.GONE)
                        row.setViewVisibility(R.id.today_with_secondary_first_line, View.VISIBLE)
                        row.setViewVisibility(R.id.today_with_secondary_second_line, View.VISIBLE)
                        row.setViewVisibility(R.id.day_first_line, View.GONE)
                        row.setViewVisibility(R.id.day_second_line, View.GONE)
                        row.setInt(R.id.day_wrapper, "setBackgroundResource", 0)
                    }
                } else {
                    row.setViewVisibility(R.id.today_first_line, View.GONE)
                    row.setViewVisibility(R.id.today_second_line, View.GONE)
                    row.setViewVisibility(R.id.today_with_secondary_first_line, View.GONE)
                    row.setViewVisibility(R.id.today_with_secondary_second_line, View.GONE)
                    row.setViewVisibility(R.id.day_first_line, View.VISIBLE)
                    row.setViewVisibility(R.id.day_second_line, View.VISIBLE)
                    row.setInt(R.id.day_wrapper, "setBackgroundResource", 0)
                }
                row.setViewVisibility(R.id.day_wrapper, View.VISIBLE)
                row.setTextViewText(
                    if (item.today) {
                        if (item.secondaryDate == null)
                            R.id.today_first_line
                        else
                            R.id.today_with_secondary_first_line
                    } else {
                        R.id.day_first_line
                    },
                    item.day.weekDay.shortTitle(calendarText) + (item.secondaryDate
                        ?.let {
                            "(${it.calendar.preferredNumeral.format(it.dayOfMonth)})"
                        }.orEmpty()),
                )
                row.setTextViewText(
                    if (item.today) {
                        if (item.secondaryDate == null)
                            R.id.today_second_line
                        else
                            R.id.today_with_secondary_second_line
                    } else {
                        R.id.day_second_line
                    },
                    numeral.format(item.date.dayOfMonth),
                )
            } else {
                row.setViewVisibility(R.id.day_wrapper, View.INVISIBLE)
            }
        } else {
            row.setViewVisibility(R.id.day_wrapper, View.GONE)
        }
        val clickIntent =
            if (event is CalendarEvent.DeviceCalendarEvent) {
                Intent().putExtra(eventKey, event.id).withOccurrence(event)
            } else {
                Intent().putExtra(jdnActionKey, item.day.value)
            }
        row.setOnClickFillInIntent(R.id.widget_schedule_item_root, clickIntent)
        return row
    }
}

internal data class NextTime(val title: String, val color: Int)

internal fun Context.getNextEnabledTime(enabledAlarms: Set<PrayTime>): NextTime? {
    if (enabledAlarms.isEmpty()) return null
    val location = appSettings.location.coordinates ?: return null
    val date = GregorianCalendar()
    val now = date.timeInMillis
    repeat(2) {
        val times = location.calculatePrayTimes(appSettings.prayerSettings, date)
        val offset = date.prayTimeOffsetMillis()
        val next =
            enabledAlarms
                .mapNotNull { prayer ->
                    val clock = times[prayer]
                    if (!clock.value.isFinite()) return@mapNotNull null
                    val instant = prayTimeInMillis(date, clock, offset)
                    if (instant > now) prayer to instant else null
                }.minByOrNull { it.second }
                ?.first
        if (next != null) {
            val title =
                prayTimesTitles[next].orEmpty() + spacedColon + times[next].toFormattedString(calendarText)
            return NextTime(title, next.tint.toArgb())
        }
        date.add(GregorianCalendar.DAY_OF_MONTH, 1)
    }
    return null
}
