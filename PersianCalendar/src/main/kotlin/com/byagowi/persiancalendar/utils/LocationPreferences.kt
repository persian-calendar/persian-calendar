package com.byagowi.persiancalendar.utils

import android.content.SharedPreferences
import com.byagowi.persiancalendar.DEFAULT_CITY
import com.byagowi.persiancalendar.PREF_ALTITUDE
import com.byagowi.persiancalendar.PREF_GEOCODED_CITYNAME
import com.byagowi.persiancalendar.PREF_LATITUDE
import com.byagowi.persiancalendar.PREF_LONGITUDE
import com.byagowi.persiancalendar.PREF_SELECTED_LOCATION
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.generated.citiesStore
import io.github.persiancalendar.praytimes.Coordinates

internal data class LocationPreferences(val coordinates: Coordinates? = null, val cityName: String? = null)

internal fun SharedPreferences.readLocation(language: Language): LocationPreferences {
    val storedCity =
        getString(PREF_SELECTED_LOCATION, null)
            ?.takeIf { it.isNotEmpty() && it != DEFAULT_CITY }
            ?.let { citiesStore[it] }
    val coordinates = storedCity?.coordinates ?: run {
        listOf(PREF_LATITUDE, PREF_LONGITUDE, PREF_ALTITUDE)
            .map {
                getString(it, null)?.toDoubleOrNull() ?: .0
            }.takeIf { coords -> coords.any { it != .0 } } // if all were zero preference isn't set yet
            ?.let { [lat, lng, alt] -> Coordinates(lat, lng, alt) }
    }
    val cityName = storedCity?.let(language::getCityName)
        ?: getString(PREF_GEOCODED_CITYNAME, null)?.takeIf { it.isNotEmpty() }
    return LocationPreferences(coordinates, cityName)
}
