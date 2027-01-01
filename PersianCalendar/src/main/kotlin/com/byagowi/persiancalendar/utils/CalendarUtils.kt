package com.byagowi.persiancalendar.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.CancellationSignal
import android.provider.CalendarContract
import androidx.annotation.PluralsRes
import androidx.core.app.ActivityCompat
import com.byagowi.persiancalendar.EN_DASH
import com.byagowi.persiancalendar.IRAN_TIMEZONE_ID
import com.byagowi.persiancalendar.RLM
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.DeviceEventInterval
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.global.calendarsTitlesAbbr
import com.byagowi.persiancalendar.global.deviceCalendarSettings
import com.byagowi.persiancalendar.global.enabledCalendars
import com.byagowi.persiancalendar.global.eventsRepository
import com.byagowi.persiancalendar.global.holidayString
import com.byagowi.persiancalendar.global.isForcedIranTimeEnabled
import com.byagowi.persiancalendar.global.isShowWeekOfYearEnabled
import com.byagowi.persiancalendar.global.isTalkBackEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.numericalDatePreferred
import com.byagowi.persiancalendar.global.shiftWorkSettings
import com.byagowi.persiancalendar.global.showMoonInScorpio
import com.byagowi.persiancalendar.global.spacedAndInDates
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.global.spacedOr
import com.byagowi.persiancalendar.global.weekEnds
import com.byagowi.persiancalendar.global.weekStart
import com.byagowi.persiancalendar.global.yearAwareMonthsNames
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.ui.calendar.createSearchRegex
import io.github.persiancalendar.calendar.AbstractDate
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

fun dayTitleSummary(jdn: Jdn, date: AbstractDate, calendarNameInLinear: Boolean = true): String =
    jdn.weekDay.title + spacedComma + formatDate(date, calendarNameInLinear)

val AbstractDate.monthName get() = yearAwareMonthsNames(this).getOrNull(month - 1).orEmpty()

// Generating text used in TalkBack / Voice Assistant
fun getA11yDaySummary(
    resources: Resources,
    jdn: Jdn,
    isToday: Boolean,
    deviceCalendarEvents: DeviceCalendarEventsStore,
    withZodiac: Boolean,
    withOtherCalendars: Boolean,
    withTitle: Boolean,
    withWeekOfYear: Boolean = isShowWeekOfYearEnabled,
): String =
    buildString {
        // It has some expensive calculations, lets not do that when not needed
        if (!isTalkBackEnabled) return@buildString

        if (isToday) appendLine(resources.getString(R.string.today))

        val mainDate = jdn on mainCalendar

        if (withTitle) {
            appendLine()
            append(dayTitleSummary(jdn, mainDate))
        }

        val shift = shiftWorkSettings.workTitle(jdn)
        if (shift != null) {
            appendLine()
            append(shift)
        }

        if (withOtherCalendars) {
            val otherCalendars = dateStringOfOtherCalendars(jdn, spacedComma)
            if (otherCalendars != null) {
                appendLine()
                appendLine()
                append(resources.getString(R.string.equivalent_to))
                append(" ")
                append(otherCalendars)
            }
        }

        val events = eventsRepository.getEvents(jdn, deviceCalendarEvents)
        val holidays =
            getEventsTitle(
                events,
                true,
                showDeviceCalendarEvents = true,
                insertRLM = false,
                addIsHoliday = false,
            )
        if (holidays.isNotEmpty()) appendLine().appendLine().appendLine(holidays)

        val nonHolidays =
            getEventsTitle(
                events,
                false,
                showDeviceCalendarEvents = true,
                insertRLM = false,
                addIsHoliday = false,
            )
        if (nonHolidays.isNotEmpty()) {
            appendLine()
            appendLine()
            appendLine(resources.getString(R.string.events))
            append(nonHolidays)
        }

        if (withWeekOfYear) {
            val startOfYearJdn = Jdn(mainCalendar, mainDate.year, 1, 1)
            val weekOfYearStart = jdn.getWeekOfYear(startOfYearJdn, weekStart)
            appendLine()
            appendLine()
            append(
                resources.getString(
                    R.string.nth_week_of_year, numeral.format(weekOfYearStart),
                ),
            )
        }

        if (withZodiac && showMoonInScorpio) {
            appendLine()
            appendLine()
            if (isMoonInScorpio(jdn)) append(resources.getString(R.string.moon_in_scorpio))
        }
    }

/** Keep the wall clock in this calendar's zone, including across offset changes. */
internal fun GregorianCalendar.millisOn(day: Jdn): Long {
    val date = day.toCivilDate()
    val copy =
        (clone() as? GregorianCalendar) ?: GregorianCalendar(timeZone).also {
            it.timeInMillis = timeInMillis
        }
    return copy
        .apply {
            set(date.year, date.month - 1, date.dayOfMonth)
        }.timeInMillis
}

internal fun Long.shiftCalendarDays(days: Int): Long {
    val calendar = Date(this).toGregorianCalendar()
    return calendar.millisOn(Jdn(calendar.toCivilDate()) + days)
}

fun Date.toGregorianCalendar(forceLocalTime: Boolean = false): GregorianCalendar {
    val calendar = GregorianCalendar()
    if (!forceLocalTime && isForcedIranTimeEnabled)
        calendar.timeZone =
            TimeZone.getTimeZone(IRAN_TIMEZONE_ID)
    calendar.time = this
    return calendar
}

fun GregorianCalendar.formatDateAndTime(
    withWeekDay: Boolean = false,
    withSeconds: Boolean = false,
): String {
    val jdn = Jdn(this.toCivilDate())
    val weekDayName = if (withWeekDay) jdn.weekDay.title + spacedComma else ""
    return language.timeAndDateFormat.format(
        Clock(this).toFormattedString(withSeconds = withSeconds),
        weekDayName + formatDate(jdn on mainCalendar, forceNonNumerical = true),
    )
}

// Google Meet generates weird and ugly descriptions with lines having such patterns, let's get rid of them
private val descriptionCleaningPattern = Regex("^-::~[:~]+:-$", RegexOption.MULTILINE)

internal fun readDeviceEvents(
    context: Context,
    startingDate: GregorianCalendar,
    duration: Duration,
    limit: Int,
    searchTerm: String? = null,
    settings: DeviceCalendarQuerySettings,
    cancellationSignal: CancellationSignal? = null,
    searchNowMillis: Long = System.currentTimeMillis(),
): List<CalendarEvent.DeviceCalendarEvent> {
    cancellationSignal?.throwIfCanceled()
    if (!settings.enabled) return emptyList()

    val selection: String?
    val selectionArgs: Array<String>?
    val boundaryRegex: Regex?
    if (!searchTerm.isNullOrBlank()) {
        selection =
            "(${CalendarContract.Instances.TITLE} LIKE ? OR " + "${CalendarContract.Instances.DESCRIPTION} LIKE ?)"
        selectionArgs = arrayOf("%$searchTerm%", "%$searchTerm%")
        boundaryRegex = createSearchRegex(searchTerm)
    } else {
        selection = null
        selectionArgs = null
        boundaryRegex = null
    }

    val events =
        run {
            val endingDate = startingDate.deviceQueryEnd(duration.inWholeDays.toInt())
            context.contentResolver
                .query(
                    calendarInstancesUri(startingDate.timeInMillis, endingDate.timeInMillis) ?: return emptyList(),
                    arrayOf(
                        CalendarContract.Instances.EVENT_ID, // 0
                        CalendarContract.Instances.TITLE, // 1
                        CalendarContract.Instances.DESCRIPTION, // 2
                        CalendarContract.Instances.BEGIN, // 3
                        CalendarContract.Instances.END, // 4
                        CalendarContract.Instances.VISIBLE, // 5
                        CalendarContract.Instances.ALL_DAY, // 6
                        CalendarContract.Instances.EVENT_COLOR, // 7
                        CalendarContract.Instances.DISPLAY_COLOR, // 8
                        CalendarContract.Instances.CALENDAR_ID, // 9
                    ),
                    listOfNotNull(
                        "${CalendarContract.Instances.VISIBLE} = 1",
                        settings.excludedIds.takeIf { it.isNotEmpty() }?.let { ids ->
                            "${CalendarContract.Instances.CALENDAR_ID} NOT IN (${ids.joinToString { "?" }})"
                        },
                        selection,
                    ).joinToString(" AND "),
                    (settings.excludedIds.map(Long::toString) + selectionArgs.orEmpty()).toTypedArray(),
                    CalendarContract.Instances.BEGIN + " ASC",
                    cancellationSignal,
                )?.use { cursor ->
                    val matches =
                        generateSequence {
                            cancellationSignal?.throwIfCanceled()
                            if (cursor.moveToNext()) cursor else null
                        }.filter {
                            it.getString(5) == "1" && // is visible
                                it.getLong(9) !in settings.excludedIds &&
                                run {
                                    boundaryRegex == null ||
                                        boundaryRegex.containsMatchIn(
                                            it.getString(1).orEmpty(),
                                        ) || boundaryRegex.containsMatchIn(it.getString(2).orEmpty())
                                }
                        }.map {
                            val interval =
                                DeviceEventInterval(
                                    beginMillis = it.getLong(3),
                                    endMillis = it.getLong(4),
                                    isAllDay = it.getString(6/*ALL_DAY*/) == "1",
                                    displayTimeZone = startingDate.timeZone,
                                )
                            CalendarEvent.DeviceCalendarEvent(
                                id = it.getLong(0),
                                title = it.getString(1).orEmpty(),
                                time =
                                    if (interval.isAllDay)
                                        null
                                    else
                                        settings.formatTime(interval.start) + (if (it.getLong(
                                                3,
                                            ) != it.getLong(4) && it.getLong(4) != 0L
                                        )
                                            " $EN_DASH ${settings.formatTime(interval.end)}"
                                        else
                                            ""),
                                interval = interval,
                                description =
                                    it
                                        .getString(2)
                                        ?.replace(descriptionCleaningPattern, "")
                                        .orEmpty(),
                                color = it.getString(7) ?: it.getString(8).orEmpty(),
                                isHoliday = it.getLong(9) in settings.holidayIds,
                                source = null,
                            )
                        }.filter {
                            it.interval.overlaps(startingDate.toCivilDate(), endingDate.toCivilDate())
                        }
                    if (searchTerm.isNullOrBlank())
                        matches.take(limit).toList()
                    else
                        matches.rankedMatches(limit, searchNowMillis) { it.interval.beginMillis }
                } ?: emptyList()
        }
    cancellationSignal?.throwIfCanceled()
    if (ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR,
        ) != PackageManager.PERMISSION_GRANTED
    )
        return emptyList()
    return events
}

/** Input is ordered by start time ascending, as requested from the provider. */
internal inline fun <T> Sequence<T>.rankedMatches(
    limit: Int,
    now: Long,
    begin: (T) -> Long,
): List<T> {
    if (limit <= 0) return emptyList()
    val past = ArrayDeque<T>()
    val upcoming = mutableListOf<T>()
    for (match in this) {
        if (begin(match) < now) {
            if (past.size == limit) past.removeFirst()
            past.addLast(match)
        } else {
            upcoming.add(match)
            if (upcoming.size == limit) break
        }
    }
    return upcoming + past.asReversed().take(limit - upcoming.size)
}

internal data class DeviceCalendarQuerySettings(
    val enabled: Boolean,
    val timeZone: TimeZone,
    val excludedIds: Set<Long>,
    val holidayIds: Set<Long>,
    val numeral: Numeral,
) {
    fun formatTime(calendar: GregorianCalendar): String {
        val [hours, minutes] = Clock(calendar).toHoursAndMinutesPair()
        return numeral.format("%d:%02d".format(Locale.ENGLISH, hours, minutes))
    }
}

// Capture Compose-backed preferences before crossing the provider I/O boundary.
internal fun deviceCalendarQuerySettings(): DeviceCalendarQuerySettings {
    val settings = deviceCalendarSettings
    return DeviceCalendarQuerySettings(
        enabled = settings.enabled,
        timeZone = if (isForcedIranTimeEnabled) TimeZone.getTimeZone(IRAN_TIMEZONE_ID) else TimeZone.getDefault(),
        excludedIds = settings.excludedIds,
        holidayIds = settings.holidayIds,
        numeral = numeral,
    )
}

fun Context.readDaysDeviceEvents(
    jdn: Jdn,
    duration: Duration,
    limit: Int = 100,
) = DeviceCalendarEventsStore(
    runCatching {
        val settings = deviceCalendarQuerySettings()
        readDeviceEvents(
            this,
            DeviceEventInterval.startOfDay(jdn.toCivilDate(), settings.timeZone),
            duration,
            limit = limit,
            settings = settings,
        )
    }.onFailure(logException).getOrDefault(emptyList()),
)

fun Context.readDayDeviceEvents(jdn: Jdn) = readDaysDeviceEvents(jdn, 1.days, 120)

fun Context.readTwoWeekDeviceEvents(jdn: Jdn) = readDaysDeviceEvents(jdn, 14.days)

fun Context.readMonthDeviceEvents(jdn: Jdn) = readDaysDeviceEvents(jdn, 32.days, 750)

fun createMonthEventsList(
    date: AbstractDate, deviceEvents: DeviceCalendarEventsStore,
): Map<Jdn, List<CalendarEvent<*>>> {
    val baseJdn = Jdn(date)
    return (0..<mainCalendar.getMonthLength(date.year, date.month))
        .map { baseJdn + it }
        .associateWith { eventsRepository.getEvents(it, deviceEvents) }
}

fun getEventsTitle(
    dayEvents: List<CalendarEvent<*>>,
    holiday: Boolean,
    showDeviceCalendarEvents: Boolean,
    insertRLM: Boolean,
    addIsHoliday: Boolean,
) =
    dayEvents
        .filter { it.isHoliday == holiday && (it !is CalendarEvent.DeviceCalendarEvent || showDeviceCalendarEvents) }
        .map {
            val title =
                when {
                    it is CalendarEvent.DeviceCalendarEvent -> it.oneLinerTitleWithTime
                    else -> it.title
                }

            if (addIsHoliday && it.isHoliday) "$title ($holidayString)" else title
        }.joinToString("\n") { if (insertRLM) RLM + it else it }

fun calculateDatePartsDifference(
    fromDate: AbstractDate, toDate: AbstractDate, calendar: Calendar,
): Triple<Int, Int, Int> {
    var y = toDate.year - fromDate.year
    var m = toDate.month - fromDate.month
    var d = toDate.dayOfMonth - fromDate.dayOfMonth
    if (d < 0) {
        m--
        d += calendar.getMonthLength(fromDate.year, fromDate.month)
    }
    if (m < 0) {
        y--
        m += calendar.getYearMonths(fromDate.year)
    }
    return Triple(y, m, d)
}

fun calculateDaysDifference(
    resources: Resources,
    jdn: Jdn,
    baseJdn: Jdn,
    calendar: Calendar = mainCalendar,
    isInWidget: Boolean = false,
): String {
    val baseDate = baseJdn on calendar
    val date = jdn on calendar
    val [years, months, daysOfMonth] =
        calculateDatePartsDifference(
            if (baseJdn > jdn) date else baseDate, if (baseJdn > jdn) baseDate else date, calendar,
        )
    val days = abs(baseJdn - jdn)
    val daysString = resources.getQuantityString(R.plurals.days, days, numeral.format(days))
    val weeks = if (isInWidget || days < 7) 0 else (days / 7.0).roundToInt()
    val result =
        listOfNotNull(
            if (months == 0 && years == 0)
                null
            else
                listOf(
                    R.plurals.years to years, R.plurals.months to months, R.plurals.days to daysOfMonth,
                ).filter { [_, n] -> n != 0 }.joinToString(spacedAndInDates) { [@PluralsRes pluralId, n] ->
                    resources.getQuantityString(pluralId, n, numeral.format(n))
                },
            if (weeks == 0)
                null
            else
                (if (days % 7 == 0) "" else "~") +
                    resources.getQuantityString(
                        R.plurals.weeks,
                        weeks,
                        numeral.format(weeks),
                    ),
            run {
                if (years != 0 || isInWidget) return@run null
                val workDays =
                    eventsRepository.calculateWorkDays(
                        if (baseJdn > jdn) jdn else baseJdn,
                        if (baseJdn > jdn) baseJdn else jdn,
                        weekEnds,
                    )
                if (workDays == days || workDays == 0) return@run null
                resources.getQuantityString(
                    R.plurals.work_days, workDays, numeral.format(workDays),
                )
            },
        )
    if (result.isEmpty()) return daysString
    return language.inParentheses.format(daysString, result.joinToString(spacedOr))
}

fun formatDate(
    date: AbstractDate,
    calendarNameInLinear: Boolean = true,
    forceNonNumerical: Boolean = false,
): String {
    return if (numericalDatePreferred && !forceNonNumerical)
        buildString {
            append(date.toLinearDate())
            if (calendarNameInLinear) {
                append(" ")
                append(calendarsTitlesAbbr[date.calendar].orEmpty())
            }
        }.trim()
    else
        language.dmy.format(
            numeral.format(date.dayOfMonth),
            date.monthName,
            numeral.format(date.year),
        )
}

fun AbstractDate.toLinearDate(numeral: Numeral = com.byagowi.persiancalendar.global.numeral) =
    language.allNumericsDateFormat(year, month, dayOfMonth, numeral)

fun monthFormatForSecondaryCalendar(
    date: AbstractDate,
    secondaryCalendar: Calendar,
    spaced: Boolean = false,
): String {
    val mainCalendar = date.calendar
    val from =
        Jdn(
            mainCalendar.createDate(date.year, date.month, 1),
        ) on secondaryCalendar
    val to =
        Jdn(
            mainCalendar.createDate(
                date.year, date.month, date.calendar.getMonthLength(date.year, date.month),
            ),
        ) on secondaryCalendar
    val separator = if (spaced) " $EN_DASH " else EN_DASH
    return when {
        from.month == to.month -> {
            language.my.format(
                from.monthName, numeral.format(from.year),
            )
        }

        from.year != to.year -> {
            listOf(
                from.year to from.month..secondaryCalendar.getYearMonths(from.year),
                to.year to 1..to.month,
            ).joinToString(separator) { [year, months] ->
                language.my.format(
                    months.joinToString(separator) { month ->
                        from.calendar.createDate(year, month, 1).monthName
                    },
                    numeral.format(year),
                )
            }
        }

        else -> {
            language.my.format(
                (from.month..to.month).joinToString(separator) { month ->
                    from.calendar.createDate(from.year, month, 1).monthName
                },
                numeral.format(from.year),
            )
        }
    }
}

fun getSecondaryCalendarNumeral(secondaryCalendar: Calendar?) =
    when {
        !language.canHaveLocalNumeral -> Numeral.ARABIC
        numeral.isArabic -> Numeral.ARABIC
        else -> secondaryCalendar?.preferredNumeral ?: Numeral.ARABIC
    }

fun dateStringOfOtherCalendars(jdn: Jdn, separator: String): String? {
    return enabledCalendars
        .drop(1)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(separator) { formatDate(jdn on it) }
}
