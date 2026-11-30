package com.byagowi.persiancalendar.ui.common

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.byagowi.persiancalendar.PREF_CALENDARS_PRIORITY_OPENED_ONCE
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MOON
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.entities.toAstronomyTime
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.global.eventsRepository
import com.byagowi.persiancalendar.global.isAstronomicalExtraFeaturesEnabled
import com.byagowi.persiancalendar.global.isForcedIranTimeEnabled
import com.byagowi.persiancalendar.global.isTalkBackEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.showMoonInScorpio
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.weekStart
import com.byagowi.persiancalendar.persianDelimiter
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.calendars_priority
import com.byagowi.persiancalendar.shared.generated.resources.days_distance
import com.byagowi.persiancalendar.shared.generated.resources.end_of_year_diff
import com.byagowi.persiancalendar.shared.generated.resources.iran_time
import com.byagowi.persiancalendar.shared.generated.resources.month
import com.byagowi.persiancalendar.shared.generated.resources.moon_enters_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio_constellation
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio_sign
import com.byagowi.persiancalendar.shared.generated.resources.moon_leaves_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.sacred_month
import com.byagowi.persiancalendar.shared.generated.resources.season
import com.byagowi.persiancalendar.shared.generated.resources.solar_zodiac
import com.byagowi.persiancalendar.shared.generated.resources.start_of_year_diff
import com.byagowi.persiancalendar.shared.generated.resources.week
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.ui.astronomy.LunarAge
import com.byagowi.persiancalendar.ui.astronomy.Tithi
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import com.byagowi.persiancalendar.ui.calendar.TabEditButton
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.utils.ItemWidth
import com.byagowi.persiancalendar.ui.utils.appBoundsTransform
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import com.byagowi.persiancalendar.utils.HistoricalPersianDate
import com.byagowi.persiancalendar.utils.MoonInScorpioState
import com.byagowi.persiancalendar.utils.calculateDaysDifference
import com.byagowi.persiancalendar.utils.formatAsSeleucidAndYazdegerdDate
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
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.calendar.PersianDate
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun SharedTransitionScope.CalendarsOverview(
    jdn: Jdn,
    today: Jdn,
    selectedCalendar: Calendar,
    navigateToCalendarsPrioritySettings: () -> Unit,
    shownCalendars: List<Calendar>,
    isExpanded: Boolean,
    navigateToAstronomy: (Jdn) -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val isToday = today == jdn
    Column(
        modifier.semantics {
            if (isTalkBackEnabled) this.contentDescription = getA11yDaySummary(
                resources,
                jdn,
                isToday,
                deviceCalendarEvents = DeviceCalendarEventsStore.empty(),
                withZodiac = true,
                withOtherCalendars = true,
                withTitle = true,
            )
        },
    ) {
        Box(Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp),
            ) {
                AnimatedVisibility(isExpanded || language.alwaysNeedMoonState) {
                    MoonView(
                        jdn = jdn,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .semantics { this.hideFromAccessibility() }
                            .clickable { navigateToAstronomy(jdn) }
                            .size(20.dp)
                            .sharedBounds(
                                sharedContentState = rememberSharedContentState(
                                    key = SHARED_CONTENT_KEY_MOON,
                                ),
                                animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                                boundsTransform = appBoundsTransform,
                            ),
                    )
                }
                AnimatedContent(
                    if (isToday && isForcedIranTimeEnabled) language.inParentheses.format(
                        jdn.weekDay.title,
                        stringResource(Res.string.iran_time),
                    ) else jdn.weekDay.title,
                    transitionSpec = appCrossfadeSpec,
                ) { SelectionContainer { Text(it, color = MaterialTheme.colorScheme.primary) } }
            }
            val context = LocalContext.current
            TabEditButton(
                action = navigateToCalendarsPrioritySettings,
                title = stringResource(Res.string.calendars_priority),
                visible = isExpanded && remember {
                    PREF_MAIN_CALENDAR_KEY !in context.preferences && PREF_CALENDARS_PRIORITY_OPENED_ONCE !in context.preferences
                },
            )
        }
        CalendarsFlow(shownCalendars, jdn, isExpanded, numeral)
        Spacer(Modifier.height(4.dp))

        val date = jdn on selectedCalendar

        AnimatedVisibility(!isToday) {
            AutoSizedBodyText(
                listOf(
                    stringResource(Res.string.days_distance),
                    spacedColon,
                    calculateDaysDifference(resources, jdn, today, selectedCalendar),
                ).joinToString(""),
            )
        }

        val moonInScorpioState = if (showMoonInScorpio) moonInScorpioState(jdn) else null
        AnimatedVisibility(moonInScorpioState != null) {
            val text = when (moonInScorpioState) {
                MoonInScorpioState.Borji -> stringResource(Res.string.moon_in_scorpio_sign)
                MoonInScorpioState.Falaki -> stringResource(Res.string.moon_in_scorpio_constellation)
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

                else -> ""
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth(),
            ) {
                SelectionContainer {
                    Text(
                        text = buildAnnotatedString {
                            append("$text ")
                            withStyle(
                                MaterialTheme.typography.bodyMedium.toSpanStyle().copy(
                                    fontFamily = FontFamily(
                                        Font(R.font.notosanssymbolsregularzodiacsubset),
                                    ),
                                ),
                            ) { append(Zodiac.SCORPIO.symbol) }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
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
            val yearName = generateYearName(
                resources,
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
            val zodiacTitle = language.dm.format(
                numeral.format(borji.dayOfMonth),
                stringResource(zodiac.titleRes),
            )
            AutoSizedBodyText(
                text = zodiacString + spacedColon + zodiac.symbol + " " + zodiacTitle,
                contentDescriptionOverride = zodiacString + spacedColon + zodiacTitle,
            )
        }

        if (language.isPersian) {
            val enableExtra =
                eventsRepository.iranAncient || (isAstronomicalExtraFeaturesEnabled && isExpanded)
            AnimatedVisibility(enableExtra || persianDate.isOldEra) {
                val historicalPersianDate = HistoricalPersianDate(persianDate)
                AutoSizedBodyText(
                    historicalPersianDate.jalaliName + persianDelimiter + historicalPersianDate.fasliDayName,
//                            + run {
//                        historicalPersianDate.extraTitle?.let { " ($it)" }.orEmpty()
//                    },
                )
            }
//            AnimatedVisibility(enableExtra && BuildConfig.DEVELOPMENT) {
//                AutoSizedBodyText(alternativeEpochs(persianDate))
//            }
            AnimatedVisibility(enableExtra) {
                AutoSizedBodyText(formatAsSeleucidAndYazdegerdDate(jdn))
            }
        }

        AnimatedVisibility(
            isExpanded && (isAstronomicalExtraFeaturesEnabled || language.isNepali),
        ) {
            val time = jdn.toAstronomyTime(hourOfDay = 12)
            val lunarAge = LunarAge.fromDegrees(eclipticGeoMoon(time).lon - sunPosition(time).elon)
            val phase = lunarAge.toPhase()
            val exactTime = remember(jdn) {
                val targetDegrees = when (phase) {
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
            val coordinates = coordinates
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

        val startOfYearJdn = Jdn(selectedCalendar, date.year, 1, 1)
        val endOfYearJdn = Jdn(selectedCalendar, date.year + 1, 1, 1) - 1
        val currentWeek = jdn.getWeekOfYear(startOfYearJdn, weekStart)
        val weeksCount = endOfYearJdn.getWeekOfYear(startOfYearJdn, weekStart)
        val progresses = remember(jdn, selectedCalendar, weekStart) {
            val (passedDaysInSeason, totalSeasonDays) = jdn.getPositionInSeason()
            val monthLength = selectedCalendar.getMonthLength(date.year, date.month)
            listOf(
                Triple(Res.string.week, jdn.weekDay - weekStart + 1, 7),
                Triple(Res.string.month, date.dayOfMonth, monthLength),
                Triple(Res.string.season, passedDaysInSeason, totalSeasonDays),
                Triple(Res.string.year, jdn - startOfYearJdn, endOfYearJdn - startOfYearJdn),
            )
        }

        var firstShow by rememberSaveable { mutableStateOf(true) }
        LaunchedEffect(Unit) { firstShow = false }
        val indicatorStrokeWidth by animateDpAsState(
            targetValue = if (isExpanded && !firstShow) ProgressIndicatorDefaults.CircularStrokeWidth else 0.dp,
            animationSpec = tween(durationMillis = 800),
        )

        AnimatedVisibility(isExpanded) {
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth(),
            ) {
                val indicatorColor = animateColor(ProgressIndicatorDefaults.circularColor).value
                val indicatorTrackColor =
                    animateColor(ProgressIndicatorDefaults.circularDeterminateTrackColor).value
                progresses.forEach { (stringId, current, max) ->
                    val title = stringResource(stringId)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .focusable(true)
                            .semantics {
                                this.contentDescription = "$title$spacedColon$current / $max"
                            }
                            .padding(all = 8.dp),
                    ) {
                        val progress by animateFloatAsState(
                            targetValue = current.toFloat() / max,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow,
                            ),
                        )
                        CircularProgressIndicator(
                            modifier = Modifier.semantics { this.hideFromAccessibility() },
                            progress = { progress },
                            strokeWidth = indicatorStrokeWidth,
                            color = indicatorColor,
                            trackColor = indicatorTrackColor,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(title, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        AnimatedVisibility(isExpanded) {
            AutoSizedBodyText(
                stringResource(
                    Res.string.start_of_year_diff,
                    numeral.format(jdn - startOfYearJdn + 1),
                    numeral.format(currentWeek),
                    numeral.format(date.month),
                ),
            )
        }
        AnimatedVisibility(isExpanded) {
            AutoSizedBodyText(
                stringResource(
                    Res.string.end_of_year_diff,
                    numeral.format(endOfYearJdn - jdn),
                    numeral.format(weeksCount - currentWeek),
                    numeral.format(12 - date.month),
                ),
                topPadding = 0.dp,
            )
        }

        Spacer(Modifier.height(8.dp))
        ExpandArrow(
            modifier = Modifier
                .size(with(LocalDensity.current) { 20.sp.toDp() })
                .align(Alignment.CenterHorizontally),
            isExpanded = isExpanded,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun AutoSizedBodyText(
    text: String,
    topPadding: Dp = 4.dp,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    contentDescriptionOverride: String? = null,
) {
    Box(
        modifier = Modifier
            .padding(top = topPadding, start = 24.dp, end = 24.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        SelectionContainer {
            Text(
                text = text,
                style = textStyle,
                modifier = Modifier
                    .animateContentSize(appContentSizeAnimationSpec)
                    .semantics {
                        if (contentDescriptionOverride != null) {
                            this.contentDescription = contentDescriptionOverride
                        }
                    },
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = MaterialTheme.typography.labelSmall.fontSize,
                    maxFontSize = textStyle.fontSize,
                ),
            )
        }
    }
}

@Composable
private fun CalendarsFlow(
    calendarsToShow: List<Calendar>,
    jdn: Jdn,
    isExpanded: Boolean,
    numeral: Numeral,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        calendarsToShow.forEach { calendar ->
            val date = jdn on calendar
            Column(
                modifier = Modifier.defaultMinSize(minWidth = ItemWidth.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val clipboard = LocalClipboard.current
                val coroutineScope = rememberCoroutineScope()
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable(
                            interactionSource = null,
                            indication = ripple(bounded = false),
                        ) {
                            val entry =
                                ClipData.newPlainText("date", formatDate(date)) ?: return@clickable
                            coroutineScope.launch { clipboard.setClipEntry(entry.toClipEntry()) }
                        }
                        .semantics { this.contentDescription = formatDate(date) },
                ) {
                    Text(
                        numeral.format(date.dayOfMonth),
                        style = MaterialTheme.typography.displayMedium,
                        modifier = Modifier
                            .animateContentSize(appContentSizeAnimationSpec)
                            .semantics { this.hideFromAccessibility() },
                    )
                    HandleSacredMonth(isExpanded, date) {
                        Text(
                            date.monthName,
                            modifier = Modifier
                                .animateContentSize(appContentSizeAnimationSpec)
                                .semantics { this.hideFromAccessibility() },
                        )
                    }
                }
                SelectionContainer(Modifier.semantics { this.hideFromAccessibility() }) {
                    Text(
                        date.toLinearDate(),
                        modifier = Modifier.animateContentSize(appContentSizeAnimationSpec),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HandleSacredMonth(
    isExpanded: Boolean,
    date: AbstractDate,
    content: @Composable () -> Unit,
) {
    val displaySacredness =
        isExpanded && date is IslamicDate && date.isSacredMonths && isAstronomicalExtraFeaturesEnabled
    val backgroundColor by animateColor(
        if (displaySacredness) MaterialTheme.colorScheme.error.copy(alpha = .1f)
        else Color.Transparent,
    )
    val tooltipState = rememberTooltipState()
    val coroutine = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(stringResource(Res.string.sacred_month)) } },
        state = tooltipState,
        enableUserInput = false,
        modifier = Modifier
            .background(color = backgroundColor, shape = MaterialTheme.shapes.small)
            .then(
                if (displaySacredness) {
                    Modifier
                        .clip(shape = MaterialTheme.shapes.small)
                        .clickable { coroutine.launch { tooltipState.show() } }
                } else Modifier,
            )
            .padding(horizontal = 4.dp),
        content = content,
    )
}

// https://en.wikipedia.org/wiki/Sacred_months
private val IslamicDate.isSacredMonths
    get() = when (this.month) {
        1, 7, 11, 12 -> true
        else -> false
    }
