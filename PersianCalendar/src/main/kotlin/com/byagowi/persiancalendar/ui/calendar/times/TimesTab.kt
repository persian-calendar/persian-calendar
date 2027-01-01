package com.byagowi.persiancalendar.ui.calendar.times

import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.byagowi.persiancalendar.EXPANDED_TIME_STATE_KEY
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MOON
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.global.calculationMethod
import com.byagowi.persiancalendar.global.cityName
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.settings
import com.byagowi.persiancalendar.ui.calendar.PrayerTimesPanel
import com.byagowi.persiancalendar.ui.calendar.TabEditButton
import com.byagowi.persiancalendar.ui.common.MoonView
import com.byagowi.persiancalendar.ui.theme.appSunViewColors
import com.byagowi.persiancalendar.ui.theme.resolveAndroidCustomTypeface
import com.byagowi.persiancalendar.ui.utils.appBoundsTransform
import com.byagowi.persiancalendar.utils.calculatePrayTimes
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.PrayTimes
import org.jetbrains.compose.resources.stringResource

@Composable
fun SharedTransitionScope.TimesTab(
    selectedDay: Jdn,
    navigateToSettingsLocationTab: () -> Unit,
    navigateToAstronomy: (Jdn) -> Unit,
    coordinates: Coordinates,
    now: Long,
    today: Jdn,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isExpanded by remember {
        mutableStateOf(context.preferences.getBoolean(EXPANDED_TIME_STATE_KEY, false))
    }
    LaunchedEffect(isExpanded) {
        context.preferences.edit { putBoolean(EXPANDED_TIME_STATE_KEY, isExpanded) }
    }

    val prayTimes = coordinates.calculatePrayTimes(selectedDay.toGregorianCalendar())

    Box(modifier) {
        val isToday = selectedDay == today
        PrayerTimesPanel(
            expanded = isExpanded,
            city = cityName,
            methodLabel = if (calculationMethod != language.preferredCalculationMethod) {
                stringResource(calculationMethod.titleStringRes)
            } else null,
            toggle = { isExpanded = !isExpanded },
            openSettings = navigateToSettingsLocationTab,
            overview = {
                AstronomicalOverview(selectedDay, prayTimes, now, isToday, navigateToAstronomy = navigateToAstronomy)
            },
            times = { Times(isExpanded, prayTimes, now, isToday) },
        )
        TabEditButton(
            action = navigateToSettingsLocationTab,
            title = stringResource(Res.string.settings),
            visible = isExpanded,
        )
    }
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
    isToday: Boolean,
    modifier: Modifier = Modifier,
    navigateToAstronomy: (Jdn) -> Unit,
) {
    Crossfade(
        targetState = isToday,
        modifier = modifier
            .fillMaxWidth()
            .height(100.dp),
    ) { state ->
        val sunViewColors = appSunViewColors()
        val typeface = resolveAndroidCustomTypeface()
        if (state) SunView(
            prayTimes = prayTimes,
            sunViewColors = sunViewColors,
            now = now,
            typeface = typeface,
        ) else Box(Modifier.fillMaxSize()) {
            MoonView(
                jdn = selectedDay,
                modifier = Modifier
                    .size(70.dp)
                    .align(Alignment.Center)
                    .semantics { this.hideFromAccessibility() }
                    .sharedBounds(
                        sharedContentState = rememberSharedContentState(
                            key = SHARED_CONTENT_KEY_MOON,
                        ),
                        animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                        boundsTransform = appBoundsTransform,
                    )
                    .clickable(
                        indication = ripple(bounded = false),
                        interactionSource = null,
                    ) { navigateToAstronomy(selectedDay) },
            )
        }
    }
}
