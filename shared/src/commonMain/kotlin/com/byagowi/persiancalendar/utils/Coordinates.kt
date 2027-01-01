package com.byagowi.persiancalendar.utils

import com.byagowi.persiancalendar.entities.EarthPosition
import io.github.cosinekitty.astronomy.Observer
import io.github.persiancalendar.praytimes.Coordinates

fun Coordinates.toObserver() = Observer(latitude, longitude, elevation)

fun Coordinates.toEarthPosition() = EarthPosition(latitude, longitude)
