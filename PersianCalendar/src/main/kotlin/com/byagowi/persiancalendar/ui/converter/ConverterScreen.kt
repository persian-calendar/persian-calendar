package com.byagowi.persiancalendar.ui.converter

import android.icu.util.ChineseCalendar
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.core.content.edit
import com.byagowi.persiancalendar.PREF_CALCULATOR_INPUT
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.equivalent_to
import com.byagowi.persiancalendar.ui.LocalAppearance
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac
import com.byagowi.persiancalendar.ui.common.CalendarsOverview
import com.byagowi.persiancalendar.ui.common.DatePicker
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.NavigationOpenNavigationRailIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.ShareActionButton
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import com.byagowi.persiancalendar.ui.utils.enabledCalendarsWithDefault
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.ui.utils.performHapticFeedbackVirtualKey
import com.byagowi.persiancalendar.ui.utils.performLongPress
import com.byagowi.persiancalendar.utils.calculateDaysDifference
import com.byagowi.persiancalendar.utils.dayTitleSummary
import com.byagowi.persiancalendar.utils.formatDate
import com.byagowi.persiancalendar.utils.preferences
import org.jetbrains.compose.resources.stringResource
import java.util.GregorianCalendar
import java.util.TimeZone

@Composable
fun SharedTransitionScope.ConverterScreen(
    showAncientEvents: Boolean,
    openNavigationRail: () -> Unit,
    navigateToAstronomy: (Jdn) -> Unit,
    navigateToCalendarsPrioritySettings: () -> Unit,
    noBackStackAction: (() -> Unit)?,
    today: Jdn,
    modifier: Modifier = Modifier,
    initialScreenMode: ConverterScreenMode = ConverterScreenMode.entries[0],
) {
    var screenMode by rememberSaveable { mutableStateOf(initialScreenMode) }
    var resetButtonVisibility by remember { mutableStateOf(false) }
    var qrInputFits by remember { mutableStateOf(true) }
    var shareAction by remember { mutableStateOf<(ShareFacilitator) -> Unit>({}) }
    val shareFacilitator = ShareFacilitator.create(stringResource(screenMode.titleRes))
    var resetAction by remember { mutableStateOf({}) }
    val pendingConfirms = remember { mutableStateListOf<() -> Unit>() }
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                title = {
                    ConverterModePicker(
                        mode = screenMode,
                        onModeChange = { screenMode = it },
                        onHapticFeedback = LocalHapticFeedback.current::performLongPress,
                    )
                },
                navigationIcon = {
                    if (noBackStackAction != null)
                        NavigationNavigateUpIcon(noBackStackAction)
                    else
                        NavigationOpenNavigationRailIcon(openNavigationRail)
                },
                actions = {
                    ConverterActions(
                        mode = screenMode,
                        resetVisible = resetButtonVisibility,
                        onReset = resetAction,
                        pendingConfirms = pendingConfirms,
                        canShare = screenMode != ConverterScreenMode.QR_CODE || qrInputFits,
                    ) { ShareActionButton(action = { shareAction(shareFacilitator) }) }
                },
            )
        },
    ) { paddingValues ->
        ScreenSurface(Modifier.padding(top = paddingValues.calculateTopPadding())) {
            val context = LocalContext.current
            ConverterContent(
                mode = screenMode,
                landscape = isLandscape(),
                loadInput = { context.preferences.getString(PREF_CALCULATOR_INPUT, "").orEmpty() },
                saveInput = { context.preferences.edit { putString(PREF_CALCULATOR_INPUT, it) } },
                onShareActionChange = { shareAction = it },
                onResetActionChange = { resetAction = it },
                onResetButtonVisibilityChange = { resetButtonVisibility = it },
                onCapacityChange = { qrInputFits = it },
                bottomInset = paddingValues.calculateBottomPadding(),
                timeZones = { active ->
                    TimeZones(
                        pendingConfirms = pendingConfirms,
                        onShareActionChange = { if (active) shareAction = it },
                        onResetActionChange = { if (active) resetAction = it },
                        onResetButtonVisibilityChange = { if (active) resetButtonVisibility = it },
                    )
                },
                dates = { active ->
                    ConverterAndDistance(
                        showAncientEvents = showAncientEvents,
                        navigateToAstronomy = navigateToAstronomy,
                        navigateToCalendarsPrioritySettings = navigateToCalendarsPrioritySettings,
                        pendingConfirms = pendingConfirms,
                        screenMode = screenMode,
                        onShareActionChange = { if (active) shareAction = it },
                        onResetActionChange = { if (active) resetAction = it },
                        onResetButtonVisibilityChange = { if (active) resetButtonVisibility = it },
                        today = today,
                    )
                },
            )
        }
    }
}

@Composable
private fun TimeZones(
    pendingConfirms: SnapshotStateList<() -> Unit>,
    onShareActionChange: ((ShareFacilitator) -> Unit) -> Unit,
    onResetActionChange: (() -> Unit) -> Unit,
    onResetButtonVisibilityChange: (Boolean) -> Unit,
) {
    val calendarText = LocalCalendarText.current
    val view = LocalView.current
    val zones =
        remember {
            TimeZone
                .getAvailableIDs()
                .orEmpty()
                .map(TimeZone::getTimeZone)
                .sortedBy { it.rawOffset }
                .map { it.id }
        }
    TimeZoneConverter(
        zones, TimeZone.getDefault()?.id ?: "UTC", numeral, isLandscape(), pendingConfirms,
        offsetMinutes = { id, millis -> (TimeZone.getTimeZone(id)?.getOffset(millis) ?: 0) / 60_000 },
        formatDifference = { Clock(it / 60.0).asRemainingTime(LocalResources.current, calendarText) },
        formatZone = { id, millis, _ ->
            val zone = TimeZone.getTimeZone(id)
            (zone?.displayName ?: id) + ": " + Clock(GregorianCalendar(zone).also { it.timeInMillis = millis }).toBasicFormatString(calendarText.numeral)
        },
        updateActions = { changed, reset, share ->
            onResetButtonVisibilityChange(changed)
            onResetActionChange(reset)
            onShareActionChange(share)
        },
        feedback = { view.performHapticFeedbackVirtualKey() },
        setTime = { id, millis, _, after ->
            GregorianCalendar(TimeZone.getTimeZone(id))
                .apply {
                    timeInMillis = millis
                    set(GregorianCalendar.HOUR_OF_DAY, after / 60)
                    set(GregorianCalendar.MINUTE, after % 60)
                }.timeInMillis
        },
    )
}

@Composable
private fun SharedTransitionScope.ConverterAndDistance(
    showAncientEvents: Boolean,
    navigateToAstronomy: (Jdn) -> Unit,
    navigateToCalendarsPrioritySettings: () -> Unit,
    pendingConfirms: SnapshotStateList<() -> Unit>,
    screenMode: ConverterScreenMode,
    onShareActionChange: ((ShareFacilitator) -> Unit) -> Unit,
    onResetActionChange: (() -> Unit) -> Unit,
    onResetButtonVisibilityChange: (Boolean) -> Unit,
    today: Jdn,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    val astronomy = LocalContext.current.appSettings.astronomy
    val calendarsList = enabledCalendarsWithDefault
    val mainCalendar = LocalCalendars.current.mainCalendar
    val isGradient = LocalAppearance.current.isGradient
    var calendar by rememberSaveable { mutableStateOf(mainCalendar) }
    var selectedDate by rememberSaveable { mutableStateOf(today) }
    var secondSelectedDate by rememberSaveable { mutableStateOf(today) }

    onResetButtonVisibilityChange(
        when (screenMode) {
            ConverterScreenMode.CONVERTER -> selectedDate != today
            ConverterScreenMode.DISTANCE -> selectedDate != today || secondSelectedDate != today
            else -> false
        },
    )

    val equivalentToString by rememberUpdatedState(stringResource(Res.string.equivalent_to))
    val context = LocalContext.current
    LaunchedEffect(screenMode, today) {
        onResetActionChange {
            when (screenMode) {
                ConverterScreenMode.CONVERTER -> {
                    selectedDate = today
                }
                ConverterScreenMode.DISTANCE -> {
                    selectedDate = today
                    secondSelectedDate = today
                }

                else -> {}
            }
        }
        onShareActionChange { shareFacilitator ->
            if (screenMode == ConverterScreenMode.CONVERTER) {
                val otherCalendars = calendarsList - calendar
                shareFacilitator.shareText(
                    text =
                        listOf(
                            calendarText.dayTitleSummary(
                                jdn = selectedDate,
                                date = selectedDate on calendar,
                            ),
                            equivalentToString,
                            otherCalendars.joinToString(spacedComma) {
                                calendarText.formatDate(date = selectedDate on it)
                            },
                        ).joinToString(separator = " "),
                )
            } else if (screenMode == ConverterScreenMode.DISTANCE) {
                shareFacilitator.shareText(
                    text =
                        listOf(
                            context.calculateDaysDifference(
                                jdn = selectedDate,
                                baseJdn = secondSelectedDate,
                                calendar = calendar,
                            ),
                            calendarText.formatDate(selectedDate on calendar),
                            calendarText.formatDate(secondSelectedDate on calendar),
                        ).joinToString("\n"),
                )
            }
        }
    }

    if (calendar !in calendarsList) calendar = mainCalendar
    val view = LocalView.current
    DateConversion(
        calendar, calendarsList, {
            calendar = it
            view.performHapticFeedbackVirtualKey()
        },
        selectedDate, secondSelectedDate, today, screenMode == ConverterScreenMode.DISTANCE,
        isLandscape(), isGradient,
        distanceLabel = { context.calculateDaysDifference(selectedDate, secondSelectedDate, calendar) },
        datePicker = { second ->
            DatePicker(
                today = today,
                calendar = calendar,
                value = if (second) secondSelectedDate else selectedDate,
                pendingConfirms = pendingConfirms,
                onValueChange = { if (second) secondSelectedDate = it else selectedDate = it },
            )
        },
        overview = { overviewModifier, expanded ->
            CalendarsOverview(
                showAncientEvents = showAncientEvents,
                modifier = overviewModifier, jdn = selectedDate, today = today, selectedCalendar = calendar,
                shownCalendars = calendarsList - calendar, isExpanded = expanded,
                navigateToCalendarsPrioritySettings = navigateToCalendarsPrioritySettings,
                navigateToAstronomy = navigateToAstronomy,
            )
        },
        modifier = modifier,
        shortName = language.betterToUseShortCalendarName,
        compatibility =
            if (!astronomy.enabled)
                null
            else
                ({
                    val isPersian = calendar == Calendar.SHAMSI
                    val zodiacs =
                        listOf(selectedDate, secondSelectedDate).map {
                            if (isPersian)
                                ChineseZodiac.fromPersianCalendar(it.toPersianDate())
                            else
                                ChineseZodiac.fromChineseCalendar(ChineseCalendar(it.toGregorianCalendar().time)[ChineseCalendar.YEAR])
                        }
                    zodiacs.map { it.format(true, isPersian) }.joinToString(spacedComma) +
                        spacedColon + stringResource((zodiacs[0] compatibilityWith zodiacs[1]).title)
                }),
    )
}
