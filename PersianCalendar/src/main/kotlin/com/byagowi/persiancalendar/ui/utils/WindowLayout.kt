package com.byagowi.persiancalendar.ui.utils

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

internal val DpSize.useCalendarPanes: Boolean
    get() = width >= 840.dp || (width >= 680.dp && width > height)
