package com.byagowi.persiancalendar.utils

import com.byagowi.persiancalendar.entities.Calendar
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.calendar.NepaliDate
import io.github.persiancalendar.calendar.islamic.IranianIslamicDateConverter
import io.github.persiancalendar.praytimes.Coordinates

expect val logException: (Throwable) -> Unit

expect var isDebugBuild: Boolean

@Suppress("CheckUsage") // This is the sanctioned debug-only assertion helper.
inline val <T> T.debugAssertNotNull: T
    inline get() = if (isDebugBuild) checkNotNull(this) else this

val Coordinates.isSouthernHemisphere get() = latitude < .0

expect fun debugLog(vararg message: Any?)

val supportedYearOfIranCalendar: Int get() = IranianIslamicDateConverter.latestSupportedYearOfIran

val AbstractDate.calendar: Calendar
    get() =
        when (this) {
            is IslamicDate -> Calendar.ISLAMIC
            is CivilDate -> Calendar.GREGORIAN
            is NepaliDate -> Calendar.NEPALI
            else -> Calendar.SHAMSI
        }

val AbstractDate.monthLength get() = this.calendar.getMonthLength(this.year, this.month)
