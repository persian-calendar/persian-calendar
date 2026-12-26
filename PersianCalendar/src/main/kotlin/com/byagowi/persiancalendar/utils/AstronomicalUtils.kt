package com.byagowi.persiancalendar.utils

import android.icu.util.ChineseCalendar
import androidx.compose.runtime.Composable
import com.byagowi.persiancalendar.IRAN_TIMEZONE_ID
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.toAstronomyTime
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.chinese
import com.byagowi.persiancalendar.shared.generated.resources.persian_calendar_short
import com.byagowi.persiancalendar.shared.generated.resources.year_name
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.search
import io.github.cosinekitty.astronomy.sunPosition
import org.jetbrains.compose.resources.stringResource
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone

fun isMoonInScorpio(time: Time) = eclipticGeoMoon(time).lon in Zodiac.scorpioRange

fun lunarLongitude(jdn: Jdn, setIranTime: Boolean = false, hourOfDay: Int): Double =
    eclipticGeoMoon(jdn.toAstronomyTime(hourOfDay, setIranTime)).lon

// This only checks the midday, useful for calendar table where fast calculation is needed
fun isMoonInScorpio(jdn: Jdn, hourOfDay: Int = 12, setIranTime: Boolean = false): Boolean =
    lunarLongitude(jdn, setIranTime, hourOfDay) in Zodiac.scorpioRange

sealed interface MoonInScorpioState {
    data object Borji : MoonInScorpioState
    data object Falaki : MoonInScorpioState
    data class Start(val clock: Clock) : MoonInScorpioState
    data class End(val clock: Clock) : MoonInScorpioState
}

private fun Double.withMaxDegreeValue(max: Double): Double {
    var deg = this
    while (deg <= max - 360.0) deg += 360.0
    while (deg > max) deg -= 360.0
    return deg
}

fun searchMoonAgeTime(jdn: Jdn, targetDegrees: Double): Clock? {
    return search(jdn.toAstronomyTime(0), (jdn + 1).toAstronomyTime(0), 1.0) { time ->
        val d = eclipticGeoMoon(time).lon - sunPosition(time).elon
        (d.mod(360.0) - targetDegrees).withMaxDegreeValue(+180.0)
    }?.toMillisecondsSince1970()?.let { timestamp ->
        Clock(GregorianCalendar().also { it.timeInMillis = timestamp })
    }
}

// setIranTime should be used only for tests
fun searchLunarLongitude(jdn: Jdn, targetLon: Double, setIranTime: Boolean = false): Clock? {
    val startTime = jdn.toAstronomyTime(hourOfDay = 0, setIranTime = setIranTime)
    val endTime = startTime.addDays(1.0)
    return search(startTime, endTime, 1.0) { time ->
        (eclipticGeoMoon(time).lon - targetLon).withMaxDegreeValue(+180.0)
    }?.toMillisecondsSince1970()?.let { timeInMillis ->
        Clock(
            GregorianCalendar().also {
                if (setIranTime) it.timeZone = TimeZone.getTimeZone(IRAN_TIMEZONE_ID)
                it.timeInMillis = timeInMillis
            },
        )
    }
}

fun moonInScorpioState(jdn: Jdn, setIranTime: Boolean = false): MoonInScorpioState? {
    val end = isMoonInScorpio(jdn, 0, setIranTime)
    val start = isMoonInScorpio(jdn + 1, 0, setIranTime)
    return when {
        start && end -> if (lunarLongitude(
                jdn,
                setIranTime,
                hourOfDay = 12,
            ) <= Zodiac.SCORPIO.tropicalRange[1]
        ) MoonInScorpioState.Borji else MoonInScorpioState.Falaki

        start -> MoonInScorpioState.Start(
            searchLunarLongitude(jdn, Zodiac.scorpioRange.start, setIranTime) ?: Clock.zero,
        )

        end -> MoonInScorpioState.End(
            searchLunarLongitude(jdn, Zodiac.scorpioRange.endInclusive, setIranTime) ?: Clock.zero,
        )

        else -> null
    }
}

@Composable
fun generateYearName(
    jdn: Jdn,
    withEmoji: Boolean,
    timeInMillis: Long? = null,
    withOldEraName: Boolean = false,
): String {
    val persianDate = jdn.toPersianDate()
    val date = ChineseCalendar(Date(timeInMillis ?: jdn.toGregorianCalendar().timeInMillis))
    val yearNames = listOfNotNull(
        language.inParentheses.format(
            ChineseZodiac.fromPersianCalendar(persianDate).format(
                withEmoji = withEmoji,
                isPersian = language.isPersianOrDari,
                withOldEraName = withOldEraName,
            ),
            stringResource(Res.string.persian_calendar_short),
        ),
        language.inParentheses.format(
            ChineseZodiac.fromChineseCalendar(date[ChineseCalendar.YEAR]).format(
                isPersian = false,
                withEmoji = withEmoji,
            ),
            stringResource(Res.string.chinese) + spacedComma + numeral.format(
                date[ChineseCalendar.YEAR],
            ),
        ),
    ).let { if (language.isUserAbleToReadPersian) it else it.reversed() }.joinToString(" ")
    return "${stringResource(Res.string.year_name)}$spacedColon$yearNames"
}
