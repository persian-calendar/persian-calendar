package com.byagowi.persiancalendar.utils

import com.byagowi.persiancalendar.entities.Jdn
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.MidnightMethod
import io.github.persiancalendar.praytimes.PrayTimes
import kotlin.math.roundToInt

fun CalculationMethod.resolveAsr(hanafi: Boolean) =
    if (hanafi && !isJafari) AsrMethod.Hanafi else AsrMethod.Standard

fun Jdn.prayerTimesAt(
    method: CalculationMethod,
    offsetHours: Double,
    coordinates: Coordinates,
    hanafi: Boolean,
    highLatitudes: HighLatitudesMethod,
    midnight: MidnightMethod,
): PrayTimes {
    val (year, month, day) = toCivilDate()
    return PrayTimes(method, year, month, day, offsetHours, coordinates, method.resolveAsr(hanafi), highLatitudes, midnight)
}

fun prayerHourLabel(hour: Double): String {
    if (!hour.isFinite()) return "—"
    val minutes = (hour * 60).roundToInt().mod(1440)
    return "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"
}
