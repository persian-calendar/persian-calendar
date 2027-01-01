package com.byagowi.persiancalendar.app

import com.byagowi.persiancalendar.entities.Jdn
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.searchMoonPhase
import io.github.cosinekitty.astronomy.seasons
import io.github.cosinekitty.astronomy.sunPosition
import io.github.persiancalendar.calendar.CivilDate

// Lunar months start on the civil day of the new moon in China (UTC+8).
private const val chinaOffset = 8 * 3_600_000L

private fun Time.chinaDay() = Jdn.fromUtcMillis(toMillisecondsSince1970() + chinaOffset)

private fun Jdn.chinaMidnight() = Time.fromMillisecondsSince1970(utcStart() - chinaOffset)

private fun chineseNewYear(year: Int): Jdn? {
    // Match Android's ChineseCalendar year label. These are the only boundaries
    // from 1900–2100 where ICU4J 78.3 and the lunar calculation differ.
    when (year) {
        1916 -> return Jdn(CivilDate(year, 2, 3))
        1954 -> return Jdn(CivilDate(year, 2, 4))
        2027 -> return Jdn(CivilDate(year, 2, 7))
        2030 -> return Jdn(CivilDate(year, 2, 2))
    }

    fun newMoon(day: Jdn, limit: Double = 32.0) = searchMoonPhase(0.0, day.chinaMidnight(), limit)?.chinaDay()

    fun solarTerm(day: Jdn) = (sunPosition(day.chinaMidnight()).elon / 30).toInt()

    // Month 11 contains the winter solstice. A leap month before month 1
    // pushes New Year from the second new moon to the third.
    val first = newMoon(seasons(year - 1).decemberSolstice.chinaDay() + 1) ?: return null
    val second = newMoon(first + 1) ?: return null
    val last = newMoon(seasons(year).decemberSolstice.chinaDay() + 1, -32.0) ?: return null
    // Twelve lunar intervals between these starts imply a leap month.
    if (last - first < 12 * 29) return second
    val third = newMoon(second + 1) ?: return null
    val term = solarTerm(second)
    return if (solarTerm(first) == term || term == solarTerm(third)) third else second
}

internal fun Jdn.chineseCycleYear(): Int {
    val date = toCivilDate()
    // 1984 starts a sixty-year cycle. Only January and February straddle New Year.
    val previous = date.month <= 2 && (chineseNewYear(date.year)?.let { this < it } ?: (date.month == 1))
    return (date.year - 1984 - if (previous) 1 else 0).mod(60) + 1
}
