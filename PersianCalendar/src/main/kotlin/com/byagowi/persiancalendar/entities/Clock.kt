package com.byagowi.persiancalendar.entities

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.collection.IntIntPair
import com.byagowi.persiancalendar.EN_DASH
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.utils.CalendarText
import io.github.persiancalendar.praytimes.PrayTimes
import java.util.GregorianCalendar
import java.util.Locale
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

operator fun PrayTimes.get(prayer: PrayTime) = Clock(hourOf(prayer))

@JvmInline
value class Clock(val value: Double/*A real number, usually [0-24), portion of a day*/) {
    constructor(date: GregorianCalendar) : this(
        (date[GregorianCalendar.HOUR_OF_DAY].hours +
            date[GregorianCalendar.MINUTE].minutes +
            date[GregorianCalendar.SECOND].seconds +
            date[GregorianCalendar.MILLISECOND].milliseconds) / 1.hours,
    )

    fun toMillis() = if (value.isFinite()) value.hours.inWholeMilliseconds else 0L

    fun toHoursAndMinutesPair(): IntIntPair {
        val totalMinutes = toMillis() / 60_000
        return IntIntPair((totalMinutes / 60).toInt(), (totalMinutes % 60).toInt())
    }

    fun toHoursMinutesSecondsTriplet(): Triple<Int, Int, Int> {
        val totalSeconds = toMillis() / 1_000
        return Triple(
            (totalSeconds / 3_600).toInt(),
            (totalSeconds / 60 % 60).toInt(),
            (totalSeconds % 60).toInt(),
        )
    }

    fun toBasicFormatString(numeral: Numeral, withSeconds: Boolean = false): String {
        if (!value.isFinite()) return EN_DASH
        val [hours, minutes, seconds] = toHoursMinutesSecondsTriplet()
        return if (withSeconds) {
            linearFormat(numeral, hours, minutes, seconds)
        } else {
            val [hours, minutes] = toHoursAndMinutesPair()
            linearFormat(numeral, hours, minutes)
        }
    }

    fun toFormattedString(
        text: CalendarText,
        printAmPm: Boolean = true,
        withSeconds: Boolean = false,
    ): String {
        if (!value.isFinite()) return EN_DASH
        val numeral = text.numeral
        if (text.clockIn24) return toBasicFormatString(numeral, withSeconds = withSeconds)
        val [hours, minutes] = toHoursAndMinutesPair()
        val fixedHours = (hours % 12).takeIf { it != 0 } ?: 12
        val clockString =
            if (withSeconds) {
                val [_, minutes, seconds] = toHoursMinutesSecondsTriplet()
                linearFormat(numeral, fixedHours, minutes, seconds)
            } else {
                linearFormat(numeral, fixedHours, minutes)
            }
        if (!printAmPm) return clockString
        return text.language.clockAmPmOrder.format(
            clockString,
            if (hours >= 12) text.pm else text.am,
        )
    }

    fun asRemainingTime(resources: Resources, text: CalendarText, short: Boolean = false): String {
        val [hours, minutes] = toHoursAndMinutesPair()
        val numeral = text.numeral
        val pairs =
            listOf(R.plurals.hours to hours, R.plurals.minutes to minutes)
                .filter { [_, n] -> n != 0 }
                .ifEmpty { listOf(R.plurals.minutes to 0) }
        // if both present special casing the short form makes sense
        return if (pairs.size == 2 && short)
            resources.getString(
                R.string.n_hours_minutes, numeral.format(hours), numeral.format(minutes),
            )
        else
            pairs.joinToString(text.spacedAndInDates) { [@PluralsRes pluralId: Int, n: Int] ->
                resources.getQuantityString(pluralId, n, numeral.format(n))
            }
    }

    operator fun compareTo(clock: Clock) = value compareTo clock.value

    operator fun minus(clock: Clock) = Clock(value - clock.value)

    operator fun plus(clock: Clock) = Clock(value + clock.value)

    val timeSlot get() = TimeSlot.entries.getOrNull(((value + 2).toInt() / 4) - 1) ?: TimeSlot.Dusk

    enum class TimeSlot(val tamilName: String) {
        Dawn("வைகறை"/*Vaikarai 2-6*/),
        Morning("காலை"/*Kalai 6-10*/),
        Midday("நண்பகல்"/*Nanpagal 10-14*/),
        Sunset("எற்பாடு"/*Erppadu 14-18*/),
        Evening("மாலை"/*Maalai 18-22*/),
        Dusk("யாமம்"/*Yaamam 22-0,0-2*/)
    }

    companion object {
        private fun linearFormat(numeral: Numeral, hours: Int, minutes: Int) =
            numeral.format("%d:%02d".format(Locale.ENGLISH, hours, minutes))

        private fun linearFormat(numeral: Numeral, hours: Int, minutes: Int, seconds: Int) =
            numeral.format("%d:%02d:%02d".format(Locale.ENGLISH, hours, minutes, seconds))

        val zero = Clock(.0)
    }
}
