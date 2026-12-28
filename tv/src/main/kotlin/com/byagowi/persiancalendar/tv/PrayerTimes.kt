package com.byagowi.persiancalendar.tv

import android.content.Context
import androidx.annotation.StringRes
import com.byagowi.persiancalendar.entities.Jdn
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.PrayTimes
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import com.byagowi.persiancalendar.shared.R as SharedR

internal fun PrayerSettings.prayTimes(day: Jdn, coordinates: Coordinates, noon: Long = millis(day)): PrayTimes {
    val (year, month, date) = day.toCivilDate()
    return PrayTimes(
        method, year, month, date, zone.getOffset(noon) / 3_600_000.0, coordinates,
        if (hanafi && !method.isJafari) AsrMethod.Hanafi else AsrMethod.Standard,
        highLatitudes, midnight,
    )
}

internal fun TvState.formatHour(hour: Double): String {
    if (!hour.isFinite()) return "—"
    val minutes = (hour * 60).roundToInt().mod(1440)
    return format("${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}")
}

internal enum class Prayer(
    @param:StringRes val label: Int,
    val time: (PrayTimes) -> Double,
    val canAlert: Boolean = false,
) {
    Imsak(SharedR.string.imsak, PrayTimes::imsak),
    Fajr(SharedR.string.fajr, PrayTimes::fajr, true),
    Sunrise(SharedR.string.sunrise, PrayTimes::sunrise),
    Dhuhr(SharedR.string.dhuhr, PrayTimes::dhuhr, true),
    Asr(SharedR.string.asr, PrayTimes::asr, true),
    Sunset(SharedR.string.sunset, PrayTimes::sunset),
    Maghrib(SharedR.string.maghrib, PrayTimes::maghrib, true),
    Isha(SharedR.string.isha, PrayTimes::isha, true),
    Midnight(SharedR.string.midnight, PrayTimes::midnight),
}

internal data class PrayerMoment(val prayers: List<Prayer>, val millis: Long) {
    fun names(context: Context) = prayers.joinToString(context.getString(SharedR.string.spaced_comma)) {
        context.getString(it.label)
    }
}

// PrayTimes uses the noon offset for the whole date, even on days with a DST change.
internal fun prayerMillis(noon: Long, hour: Double): Long? {
    if (!hour.isFinite()) return null
    return noon - 12.hours.inWholeMilliseconds + (hour * 60).roundToInt().minutes.inWholeMilliseconds
}

internal fun nextPrayer(
    after: Long,
    enabled: Set<String>,
    days: Sequence<Pair<Long, PrayTimes>>,
): PrayerMoment? = days.flatMap { (noon, times) ->
    Prayer.entries.mapNotNull { prayer ->
        if (!prayer.canAlert || prayer.name !in enabled) return@mapNotNull null
        val time = prayerMillis(noon, prayer.time(times)) ?: return@mapNotNull null
        if (time > after) time to prayer else null
    }
}.groupBy({ it.first }, { it.second }).minByOrNull { it.key }?.let { PrayerMoment(it.value, it.key) }

internal fun PrayerSettings.nextPrayer(
    coordinates: Coordinates,
    after: Long,
    enabled: Set<String>,
): PrayerMoment? {
    val date = dayInZone(after, zone)
    return nextPrayer(after, enabled, (-1..1).asSequence().map {
        val day = date + it
        val noon = millis(day)
        noon to prayTimes(day, coordinates, noon)
    })
}
