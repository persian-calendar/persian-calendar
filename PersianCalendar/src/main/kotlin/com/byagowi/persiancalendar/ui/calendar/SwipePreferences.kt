package com.byagowi.persiancalendar.ui.calendar

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.byagowi.persiancalendar.PREF_SWIPE_DOWN_ACTION
import com.byagowi.persiancalendar.PREF_SWIPE_UP_ACTION
import com.byagowi.persiancalendar.ui.preferencesUpdateToken
import com.byagowi.persiancalendar.utils.preferences

internal data class SwipePreferences(val up: SwipeUpAction, val down: SwipeDownAction)

internal fun SharedPreferences.readSwipePreferences(): SwipePreferences {
    val up = getString(PREF_SWIPE_UP_ACTION, null)
    val down = getString(PREF_SWIPE_DOWN_ACTION, null)
    return SwipePreferences(
        SwipeUpAction.entries.find { it.name == up } ?: SwipeUpAction.entries.first(),
        SwipeDownAction.entries.find { it.name == down } ?: SwipeDownAction.entries.first(),
    )
}

@Composable
internal fun rememberSwipePreferences(): State<SwipePreferences> {
    val context = LocalContext.current
    val actions = remember(context, preferencesUpdateToken) { context.preferences.readSwipePreferences() }
    // Long-lived pointer input handlers must see the latest selection.
    return rememberUpdatedState(actions)
}
