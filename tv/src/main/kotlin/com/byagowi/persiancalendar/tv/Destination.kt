package com.byagowi.persiancalendar.tv

import com.byagowi.persiancalendar.shared.R as SharedR

internal enum class Destination(val title: Int) {
    Calendar(SharedR.string.calendar),
    Prayers(R.string.tv_prayers),
    Converter(SharedR.string.converter),
    Astronomy(SharedR.string.astronomy),
    Map(SharedR.string.map),
    Compass(SharedR.string.compass),
    Settings(SharedR.string.settings),
    About(SharedR.string.about),
}
