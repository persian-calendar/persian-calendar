package com.byagowi.persiancalendar.ui.utils

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

// Keep both panes usable after reserving space for the rail on expanded windows.
internal val DpSize.useCalendarPanes: Boolean
    get() = width >= 840.dp || (width >= 680.dp && width > height)

// A short landscape phone needs the full width for the calendar and agenda.
internal val DpSize.usePersistentRail: Boolean
    get() = width >= 840.dp && height >= 480.dp
