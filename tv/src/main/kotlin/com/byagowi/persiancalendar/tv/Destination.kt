package com.byagowi.persiancalendar.tv

import com.byagowi.persiancalendar.shared.R as SharedR

internal enum class Destination(val title: Int) {
    Calendar(SharedR.string.calendar),
    Prayers(R.string.tv_prayers),
    Converter(SharedR.string.converter),
    Settings(SharedR.string.settings),
}
