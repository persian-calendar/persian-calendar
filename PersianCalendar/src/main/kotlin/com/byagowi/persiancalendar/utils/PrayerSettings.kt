package com.byagowi.persiancalendar.utils

import android.content.SharedPreferences
import com.byagowi.persiancalendar.DEFAULT_HIGH_LATITUDES_METHOD
import com.byagowi.persiancalendar.DEFAULT_PRAY_TIME_METHOD
import com.byagowi.persiancalendar.PREF_ASR_HANAFI_JURISTIC
import com.byagowi.persiancalendar.PREF_HIGH_LATITUDES_METHOD
import com.byagowi.persiancalendar.PREF_MIDNIGHT_METHOD
import com.byagowi.persiancalendar.PREF_PRAY_TIME_METHOD
import com.byagowi.persiancalendar.entities.Language
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.MidnightMethod

internal data class PrayerSettings(
    val method: CalculationMethod = CalculationMethod.valueOf(DEFAULT_PRAY_TIME_METHOD),
    val asr: AsrMethod = AsrMethod.Standard,
    val highLatitudes: HighLatitudesMethod = HighLatitudesMethod.valueOf(DEFAULT_HIGH_LATITUDES_METHOD),
    val midnight: MidnightMethod = method.defaultMidnight,
)

internal fun SharedPreferences.readPrayerSettings(language: Language, coordinates: Coordinates?): PrayerSettings {
    val name = getString(PREF_PRAY_TIME_METHOD, null)
    val method = CalculationMethod.entries.find { it.name == name }
        ?: CalculationMethod.valueOf(DEFAULT_PRAY_TIME_METHOD)
    val midnight = getString(PREF_MIDNIGHT_METHOD, null)
    val highLatitudes = if (coordinates?.isHighLatitude == true) getString(PREF_HIGH_LATITUDES_METHOD, null) else null
    return PrayerSettings(
        method = method,
        asr = method.resolveAsr(getBoolean(PREF_ASR_HANAFI_JURISTIC, language.isHanafiMajority)),
        highLatitudes = HighLatitudesMethod.entries.find { it.name == highLatitudes }
            ?: HighLatitudesMethod.valueOf(DEFAULT_HIGH_LATITUDES_METHOD),
        midnight = MidnightMethod.entries.find { it.name == midnight && (!it.isJafariOnly || method.isJafari) }
            ?: method.defaultMidnight,
    )
}
