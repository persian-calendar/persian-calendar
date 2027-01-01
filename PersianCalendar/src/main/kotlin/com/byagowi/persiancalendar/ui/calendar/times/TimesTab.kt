package com.byagowi.persiancalendar.ui.calendar.times

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.byagowi.persiancalendar.EXPANDED_TIME_STATE_KEY
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MOON
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.calendar.PrayerTimesPanel
import com.byagowi.persiancalendar.ui.common.MoonView
import com.byagowi.persiancalendar.ui.common.screenBounds
import com.byagowi.persiancalendar.ui.theme.appSunViewColors
import com.byagowi.persiancalendar.ui.theme.resolveAndroidCustomTypeface
import com.byagowi.persiancalendar.utils.PrayerSettings
import com.byagowi.persiancalendar.utils.calculatePrayTimes
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.PrayTimes
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SharedTransitionScope.TimesTab(
    selectedDay: Jdn,
    navigateToSettingsLocationTab: () -> Unit,
    navigateToAstronomy: (Jdn) -> Unit,
    coordinates: Coordinates,
    cityName: String?,
    settings: PrayerSettings,
    now: Long,
    today: Jdn,
    modifier: Modifier = Modifier,
) {
    val language = LocalCalendarText.current.language
    val context = LocalContext.current
    var isExpanded by remember {
        mutableStateOf(context.preferences.getBoolean(EXPANDED_TIME_STATE_KEY, false))
    }
    LaunchedEffect(isExpanded) {
        context.preferences.edit { putBoolean(EXPANDED_TIME_STATE_KEY, isExpanded) }
    }

    val prayTimes = coordinates.calculatePrayTimes(settings, selectedDay.toGregorianCalendar())

    val isToday = selectedDay == today
    PrayerTimesPanel(
        expanded = isExpanded,
        city = cityName,
        methodLabel =
            if (settings.method != language.preferredCalculationMethod) {
                stringResource(settings.method.titleStringRes)
            } else {
                null
            },
        toggle = { isExpanded = !isExpanded },
        openSettings = navigateToSettingsLocationTab,
        modifier = modifier,
        showSun = isToday,
        overview = { sun ->
            AstronomicalOverview(selectedDay, prayTimes, now, sun, navigateToAstronomy = navigateToAstronomy)
        },
        times = { Times(isExpanded, prayTimes, now, isToday, settings.method.isJafari) },
    )
}

// @Composable
// private fun showEnableAthanForPersianUsers(): Boolean {
//     // As the message is only translated in Persian
//     if (!language.isPersianOrDari) return false
//     val context = LocalContext.current
//     return PREF_ATHAN_ALARM !in context.preferences
// }

@Composable
private fun SharedTransitionScope.AstronomicalOverview(
    selectedDay: Jdn,
    prayTimes: PrayTimes,
    now: Long,
    showSun: Boolean,
    navigateToAstronomy: (Jdn) -> Unit,
) {
    val sunViewColors = appSunViewColors()
    val typeface = resolveAndroidCustomTypeface()
    if (showSun)
        SunView(
            prayTimes = prayTimes,
            sunViewColors = sunViewColors,
            now = now,
            typeface = typeface,
        )
    else
        Box(Modifier.fillMaxSize()) {
            MoonView(
                jdn = selectedDay,
                modifier =
                    Modifier
                        .size(70.dp)
                        .align(Alignment.Center)
                        .semantics { this.hideFromAccessibility() }
                        .screenBounds(SHARED_CONTENT_KEY_MOON)
                        .clickable(
                            indication = ripple(bounded = false),
                            interactionSource = null,
                        ) { navigateToAstronomy(selectedDay) },
            )
        }
}
