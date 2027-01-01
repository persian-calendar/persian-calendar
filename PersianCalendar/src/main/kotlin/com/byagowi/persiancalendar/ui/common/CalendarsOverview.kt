package com.byagowi.persiancalendar.ui.common

import android.content.ClipData
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.PREF_CALENDARS_PRIORITY_OPENED_ONCE
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MOON
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.entities.toAstronomyTime
import com.byagowi.persiancalendar.global.isAstronomicalExtraFeaturesEnabled
import com.byagowi.persiancalendar.global.isForcedIranTimeEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.showMoonInScorpio
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.calendars_priority
import com.byagowi.persiancalendar.shared.generated.resources.iran_time
import com.byagowi.persiancalendar.shared.generated.resources.moon_enters_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio_constellation
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio_sign
import com.byagowi.persiancalendar.shared.generated.resources.moon_leaves_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.solar_zodiac
import com.byagowi.persiancalendar.ui.LocalWeekPreferences
import com.byagowi.persiancalendar.ui.astronomy.LunarAge
import com.byagowi.persiancalendar.ui.astronomy.Tithi
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import com.byagowi.persiancalendar.ui.calendar.TabEditButton
import com.byagowi.persiancalendar.ui.touchExplorationEnabled
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import com.byagowi.persiancalendar.utils.MoonInScorpioState
import com.byagowi.persiancalendar.utils.calculateDaysDifference
import com.byagowi.persiancalendar.utils.formatDate
import com.byagowi.persiancalendar.utils.generateYearName
import com.byagowi.persiancalendar.utils.getA11yDaySummary
import com.byagowi.persiancalendar.utils.isOldEra
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.monthName
import com.byagowi.persiancalendar.utils.moonInScorpioState
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.searchMoonAgeTime
import com.byagowi.persiancalendar.utils.toLinearDate
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.sunPosition
import io.github.persiancalendar.calendar.PersianDate
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun SharedTransitionScope.CalendarsOverview(
    showAncientEvents: Boolean,
    jdn: Jdn,
    today: Jdn,
    selectedCalendar: Calendar,
    navigateToCalendarsPrioritySettings: () -> Unit,
    shownCalendars: List<Calendar>,
    isExpanded: Boolean,
    navigateToAstronomy: (Jdn) -> Unit,
    modifier: Modifier = Modifier,
) {
    val weekPreferences = LocalWeekPreferences.current
    val isTalkBackEnabled = touchExplorationEnabled()
    val context = LocalContext.current
    val isToday = today == jdn
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    CalendarOverview(
        jdn, today, selectedCalendar, shownCalendars, weekPreferences.start, numeral, spacedColon,
        weekday =
            if (isToday && isForcedIranTimeEnabled)
                language.inParentheses.format(
                    jdn.weekDay.title, stringResource(Res.string.iran_time),
                )
            else
                jdn.weekDay.title,
        isExpanded = isExpanded,
        alwaysShowMoon = language.alwaysNeedMoonState,
        astronomicalExtras = isAstronomicalExtraFeaturesEnabled,
        persian = language.isPersian,
        ancientEvents = showAncientEvents,
        monthName = { it.monthName },
        linearDate = { it.toLinearDate() },
        formatDate = { formatDate(it) },
        copyDate = { text ->
            ClipData.newPlainText("date", text)?.let { entry ->
                scope.launch { clipboard.setClipEntry(entry.toClipEntry()) }
            }
        },
        distance = { context.calculateDaysDifference(jdn, today, selectedCalendar) },
        modifier =
            modifier.semantics {
                if (isTalkBackEnabled)
                    this.contentDescription =
                        context.getA11yDaySummary(
                            jdn,
                            isToday,
                            deviceCalendarEvents = DeviceCalendarEventsStore.empty(),
                            withZodiac = true,
                            withOtherCalendars = true,
                            withTitle = true,
                        )
            },
        moon = {
            MoonView(
                jdn = jdn,
                modifier =
                    Modifier
                        .padding(end = 8.dp)
                        .semantics { this.hideFromAccessibility() }
                        .clickable { navigateToAstronomy(jdn) }
                        .size(20.dp)
                        .screenBounds(SHARED_CONTENT_KEY_MOON),
            )
        },
        edit = {
            val context = LocalContext.current
            TabEditButton(
                action = navigateToCalendarsPrioritySettings,
                title = stringResource(Res.string.calendars_priority),
                visible =
                    isExpanded &&
                        remember {
                            PREF_MAIN_CALENDAR_KEY !in context.preferences && PREF_CALENDARS_PRIORITY_OPENED_ONCE !in context.preferences
                        },
            )
        },
        lunar = {
            AnimatedVisibility(
                isExpanded && (isAstronomicalExtraFeaturesEnabled || language.isNepali),
            ) {
                val time = jdn.toAstronomyTime(hourOfDay = 12)
                val lunarAge = LunarAge.fromDegrees(eclipticGeoMoon(time).lon - sunPosition(time).elon)
                val phase = lunarAge.toPhase()
                val exactTime =
                    remember(jdn) {
                        val targetDegrees =
                            when (phase) {
                                LunarAge.Phase.NEW_MOON -> 0.0
                                LunarAge.Phase.FIRST_QUARTER -> 90.0
                                LunarAge.Phase.FULL_MOON -> 180.0
                                LunarAge.Phase.THIRD_QUARTER -> 270.0
                                else -> return@remember ""
                            }
                        runCatching {
                            searchMoonAgeTime(jdn, targetDegrees)?.let {
                                spacedColon + it.toFormattedString()
                            }
                        }.onFailure(logException).getOrNull().orEmpty()
                    }
                val coordinates = LocalContext.current.appSettings.location.coordinates
                val moonName = stringResource(phase.title)
                AutoSizedBodyText(
                    if (language.isNepali) {
                        phase.emoji(coordinates) + " " + jdn.toNepaliDate().monthName + " " + moonName +
                            " ~" + Tithi.tithiName(time.toMillisecondsSince1970())
                    } else {
                        phase.emoji(coordinates) + " " + moonName + exactTime
                    },
                )
            }
        },
    ) {
        val moonInScorpioState = if (showMoonInScorpio) moonInScorpioState(jdn) else null
        AnimatedVisibility(moonInScorpioState != null) {
            val text =
                when (moonInScorpioState) {
                    MoonInScorpioState.Borji -> {
                        stringResource(Res.string.moon_in_scorpio_sign)
                    }
                    MoonInScorpioState.Falaki -> {
                        stringResource(Res.string.moon_in_scorpio_constellation)
                    }
                    is MoonInScorpioState.Start -> {
                        stringResource(
                            Res.string.moon_enters_scorpio,
                            moonInScorpioState.clock.toFormattedString(),
                        )
                    }

                    is MoonInScorpioState.End -> {
                        stringResource(
                            Res.string.moon_leaves_scorpio,
                            moonInScorpioState.clock.toFormattedString(),
                        )
                    }

                    else -> {
                        ""
                    }
                }
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .padding(horizontal = 24.dp)
                        .fillMaxWidth(),
            ) {
                SelectionContainer {
                    Text(
                        text =
                            buildAnnotatedString {
                                append("$text ")
                                withStyle(
                                    MaterialTheme.typography.bodyMedium.toSpanStyle().copy(
                                        fontFamily =
                                            FontFamily(
                                                Font(R.font.notosanssymbolsregularzodiacsubset),
                                            ),
                                    ),
                                ) { append(Zodiac.SCORPIO.symbol) }
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier =
                            Modifier
                                .animateContentSize(appContentSizeAnimationSpec)
                                .semantics { this.contentDescription = text },
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        val isAstronomicalExtraFeaturesEnabled = isAstronomicalExtraFeaturesEnabled
        val persianDate = jdn.toPersianDate()
        AnimatedVisibility(isExpanded && isAstronomicalExtraFeaturesEnabled) {
            val yearName =
                generateYearName(
                    jdn,
                    withOldEraName = persianDate.isOldEra && language.isUserAbleToReadPersian,
                    withEmoji = true,
                )
            AutoSizedBodyText(yearName)
        }

        AnimatedVisibility(
            ((isExpanded && isAstronomicalExtraFeaturesEnabled)) && !persianDate.isOldEra,
        ) {
            val zodiacString = stringResource(Res.string.solar_zodiac)
            val borji = PersianDate.borjiFromJdn(jdn.value)
            val zodiac = Zodiac.entries.getOrNull(borji.month - 1) ?: Zodiac.ARIES
            val zodiacTitle =
                language.dm.format(
                    numeral.format(borji.dayOfMonth),
                    stringResource(zodiac.titleRes),
                )
            AutoSizedBodyText(
                text = zodiacString + spacedColon + zodiac.symbol + " " + zodiacTitle,
                contentDescriptionOverride = zodiacString + spacedColon + zodiacTitle,
            )
        }
    }
}
