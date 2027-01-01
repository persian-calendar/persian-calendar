package com.byagowi.persiancalendar.utils

import io.github.persiancalendar.calendar.CivilDate
import java.util.Calendar

fun Calendar.toCivilDate() = CivilDate(this[Calendar.YEAR], this[Calendar.MONTH] + 1, this[Calendar.DAY_OF_MONTH])
