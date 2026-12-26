package com.byagowi.persiancalendar.utils

import android.content.Context
import android.widget.Toast
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.global.asrMethod
import com.byagowi.persiancalendar.global.calculationMethod
import com.byagowi.persiancalendar.global.highLatitudesMethod
import com.byagowi.persiancalendar.global.midnightMethod
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.empty
import com.byagowi.persiancalendar.shared.generated.resources.not_supported_action
import io.github.cosinekitty.astronomy.Observer
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.MidnightMethod
import io.github.persiancalendar.praytimes.PrayTimes
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import java.util.GregorianCalendar
import kotlin.math.abs
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

// .split() turns an empty string into an array with an empty string which is undesirable
// for our use so this filter any non-empty string after split, its name rhymes with .filterNotNull
fun String.splitFilterNotEmpty(delim: String) = this.split(delim).filter { it.isNotEmpty() }

fun Coordinates.calculatePrayTimes(calendar: GregorianCalendar = GregorianCalendar()): PrayTimes =
    calculatePrayTimes(
        calendar = calendar,
        calculationMethod = calculationMethod,
        asrMethod = asrMethod,
        highLatitudesMethod = highLatitudesMethod,
        midnightMethod = midnightMethod,
    )

internal fun Coordinates.calculatePrayTimes(
    calendar: GregorianCalendar,
    calculationMethod: CalculationMethod,
    asrMethod: AsrMethod,
    highLatitudesMethod: HighLatitudesMethod,
    midnightMethod: MidnightMethod,
): PrayTimes {
    val year = calendar[GregorianCalendar.YEAR]
    val month = calendar[GregorianCalendar.MONTH] + 1
    val day = calendar[GregorianCalendar.DAY_OF_MONTH]
    val offset = calendar.prayTimeOffsetMillis().milliseconds / 1.hours
    return PrayTimes(
        calculationMethod, year, month, day, offset, this, asrMethod, highLatitudesMethod,
        midnightMethod,
    )
}

fun Coordinates.toObserver() = Observer(this.latitude, this.longitude, this.elevation)
fun Coordinates.toEarthPosition() = EarthPosition(this.latitude, this.longitude)

fun showUnsupportedActionToast(context: Context) {
    val title = runBlocking { getString(Res.string.not_supported_action) }
    Toast.makeText(context, title, Toast.LENGTH_SHORT)?.show()
}

// As "twilight may persist throughout the night during some months of the year" can happen in latitudes
val Coordinates.isHighLatitude: Boolean get() = abs(latitude) > 48

@Suppress("NOTHING_TO_INLINE")
inline fun handleAngleWrapping(angleChange: Float, pi: Float = Math.PI.toFloat()): Float {
    return when {
        angleChange > pi -> 2 * pi - angleChange
        angleChange < -pi -> 2 * pi + angleChange
        else -> angleChange
    }
}

@Suppress("NOTHING_TO_INLINE")
inline fun handleAngleWrappingDegrees(angleChange: Float): Float {
    val delta = angleChange % 360f
    return when {
        delta > 180f -> delta - 360f
        delta < -180f -> delta + 360f
        else -> delta
    }
}

val PrayTime.stringResId
    get() = when (this) {
        PrayTime.IMSAK -> R.string.imsak
        PrayTime.FAJR -> R.string.fajr
        PrayTime.SUNRISE -> R.string.sunrise
        PrayTime.DHUHR -> R.string.dhuhr
        PrayTime.ASR -> R.string.asr
        PrayTime.SUNSET -> R.string.sunset
        PrayTime.MAGHRIB -> R.string.maghrib
        PrayTime.ISHA -> R.string.isha
        PrayTime.MIDNIGHT -> R.string.midnight
    }
