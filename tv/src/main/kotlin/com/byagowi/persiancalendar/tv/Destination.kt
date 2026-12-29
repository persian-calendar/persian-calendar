package com.byagowi.persiancalendar.tv

import androidx.compose.ui.graphics.vector.ImageVector
import com.byagowi.persiancalendar.ui.icons.astrologyIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.brightness4Icon
import com.byagowi.persiancalendar.ui.icons.material.filled.dateRangeIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.exploreIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.infoIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.mapIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.settingsIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.swapVerticalCircleIcon
import com.byagowi.persiancalendar.shared.R as SharedR

internal enum class Destination(val title: Int, val icon: ImageVector) {
    Calendar(SharedR.string.calendar, dateRangeIcon),
    Prayers(R.string.tv_prayers, brightness4Icon),
    Converter(SharedR.string.converter, swapVerticalCircleIcon),
    Astronomy(SharedR.string.astronomy, astrologyIcon),
    Map(SharedR.string.map, mapIcon),
    Compass(SharedR.string.compass, exploreIcon),
    Settings(SharedR.string.settings, settingsIcon),
    About(SharedR.string.about, infoIcon),
}
