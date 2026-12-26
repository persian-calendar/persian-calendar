package com.byagowi.persiancalendar.ui.converter

import android.icu.util.ChineseCalendar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.byagowi.persiancalendar.PREF_CALCULATOR_INPUT
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.global.isAstronomicalExtraFeaturesEnabled
import com.byagowi.persiancalendar.global.isGradient
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.equivalent_to
import com.byagowi.persiancalendar.shared.generated.resources.return_to_today
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.AppModesDropDown
import com.byagowi.persiancalendar.ui.common.CalendarPicker
import com.byagowi.persiancalendar.ui.common.CalendarsOverview
import com.byagowi.persiancalendar.ui.common.DatePicker
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.NavigationOpenNavigationRailIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.common.ShareActionButton
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.backspaceIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.doneIcon
import com.byagowi.persiancalendar.ui.theme.appTopAppBarColors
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
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@Composable
fun SharedTransitionScope.ConverterScreen(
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
            TopAppBar(
                title = {
                    AppModesDropDown(
                        value = screenMode,
                        onValueChange = { screenMode = it },
                        onHapticFeedback = LocalHapticFeedback.current::performLongPress,
                        items = ConverterScreenMode.entries.associateWith { stringResource(it.titleRes) },
                    )
                },
                colors = appTopAppBarColors(),
                navigationIcon = {
                    if (noBackStackAction != null) NavigationNavigateUpIcon(noBackStackAction)
                    else NavigationOpenNavigationRailIcon(openNavigationRail)
                },
                actions = {
                    val anyPendingConfirm = pendingConfirms.isNotEmpty()
                    if (screenMode.backspaceReset) CompositionLocalProvider(
                        LocalLayoutDirection provides LayoutDirection.Ltr,
                    ) {
                        AnimatedVisibility(resetButtonVisibility) {
                            AppIconButton(
                                icon = backspaceIcon,
                                title = stringResource(Res.string.return_to_today),
                                onClick = resetAction,
                            )
                        }
                    } else TodayActionButton(visible = resetButtonVisibility && !anyPendingConfirm) {
                        resetAction()
                    }
                    AnimatedVisibility(anyPendingConfirm) {
                        AppIconButton(
                            icon = doneIcon,
                            title = stringResource(Res.string.accept),
                            onClick = { pendingConfirms.forEach { it() } },
                        )
                    }
                    AnimatedVisibility(visible = !anyPendingConfirm && (screenMode != ConverterScreenMode.QR_CODE || qrInputFits)) {
                        ShareActionButton(action = { shareAction(shareFacilitator) })
                    }
                },
            )
        },
    ) { paddingValues ->
        ScreenSurface(Modifier.padding(top = paddingValues.calculateTopPadding())) {
            val scrollState = rememberScrollState()
            BoxWithConstraints {
                val maxHeight = this.maxHeight
                Column(
                    Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(scrollState)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                ) {
                    val topPadding = 24.dp
                    Spacer(Modifier.height(topPadding))

                    run {
                        val isTimeZones = screenMode == ConverterScreenMode.TIME_ZONES
                        AnimatedVisibility(visible = isTimeZones) {
                            TimeZones(
                                pendingConfirms = pendingConfirms,
                                onShareActionChange = { if (isTimeZones) shareAction = it },
                                onResetActionChange = { if (isTimeZones) resetAction = it },
                                onResetButtonVisibilityChange = {
                                    if (isTimeZones) resetButtonVisibility = it
                                },
                            )
                        }
                    }

                    run {
                        val isConverterOrDistance = when (screenMode) {
                            ConverterScreenMode.CONVERTER, ConverterScreenMode.DISTANCE -> true
                            else -> false
                        }
                        AnimatedVisibility(visible = isConverterOrDistance) {
                            ConverterAndDistance(
                                navigateToAstronomy = navigateToAstronomy,
                                navigateToCalendarsPrioritySettings = navigateToCalendarsPrioritySettings,
                                pendingConfirms = pendingConfirms,
                                screenMode = screenMode,
                                onShareActionChange = {
                                    if (isConverterOrDistance) shareAction = it
                                },
                                onResetActionChange = {
                                    if (isConverterOrDistance) resetAction = it
                                },
                                onResetButtonVisibilityChange = {
                                    if (isConverterOrDistance) resetButtonVisibility = it
                                },
                                today = today,
                            )
                        }
                    }

                    run {
                        val isCalculator = screenMode == ConverterScreenMode.CALCULATOR
                        AnimatedVisibility(visible = isCalculator) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                val preferences = LocalContext.current.preferences
                                Calculator(
                                    landscape = isLandscape(),
                                    initialInput = remember { preferences.getString(PREF_CALCULATOR_INPUT, "").orEmpty() },
                                    saveInput = { preferences.edit { putString(PREF_CALCULATOR_INPUT, it) } },
                                    onShareActionChange = { if (isCalculator) shareAction = it },
                                    onResetActionChange = { if (isCalculator) resetAction = it },
                                    onResetButtonVisibilityChange = {
                                        if (isCalculator) resetButtonVisibility = it
                                    },
                                )
                            }
                        }
                    }

                    val bottomPadding = paddingValues.calculateBottomPadding().coerceAtLeast(24.dp)
                    run {
                        val isQrCode = screenMode == ConverterScreenMode.QR_CODE
                        AnimatedVisibility(visible = isQrCode) {
                            val originalLayoutDirection = LocalLayoutDirection.current
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                QrCode(
                                    landscape = isLandscape(),
                                    originalLayoutDirection = originalLayoutDirection,
                                    onCapacityChange = { qrInputFits = it },
                                    onShareActionChange = { if (isQrCode) shareAction = it },
                                    onResetActionChange = { if (isQrCode) resetAction = it },
                                    onResetButtonVisibilityChange = {
                                        if (isQrCode) resetButtonVisibility = it
                                    },
                                    maxHorizontalHeight = maxHeight - bottomPadding - topPadding,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(bottomPadding))
                }
                ScrollShadow(scrollState)
            }
        }
    }
}

private val oneMinutes = 1.minutes.inWholeMilliseconds

@Composable
private fun TimeZones(
    pendingConfirms: SnapshotStateList<() -> Unit>,
    onShareActionChange: ((ShareFacilitator) -> Unit) -> Unit,
    onResetActionChange: (() -> Unit) -> Unit,
    onResetButtonVisibilityChange: (Boolean) -> Unit,
) {
    var firstTimeZone by rememberSaveable { mutableStateOf<TimeZone?>(TimeZone.getDefault()) }
    val utc = TimeZone.getTimeZone("UTC")
    var secondTimeZone by rememberSaveable { mutableStateOf<TimeZone?>(utc) }
    val clock = rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    onResetButtonVisibilityChange(
        run {
            val sameClock = abs(clock.longValue - System.currentTimeMillis()) > oneMinutes
            sameClock || firstTimeZone != TimeZone.getDefault() || secondTimeZone != utc
        },
    )
    LaunchedEffect(key1 = Unit) {
        onShareActionChange { shareFacilitator ->
            shareFacilitator.shareText(
                listOf(firstTimeZone, secondTimeZone).joinToString("\n") { timeZone ->
                    timeZone?.displayName.orEmpty() + ": " + Clock(
                        GregorianCalendar(timeZone).also {
                            it.timeInMillis = clock.longValue
                        },
                    ).toBasicFormatString()
                },
            )
        }
        onResetActionChange {
            firstTimeZone = TimeZone.getDefault()
            secondTimeZone = utc
            clock.longValue = System.currentTimeMillis()
        }
    }
    val zones = remember {
        TimeZone.getAvailableIDs().orEmpty().map(TimeZone::getTimeZone).sortedBy { it.rawOffset }
    }
    val difference = run {
        val distance =
            (secondTimeZone?.getOffset(clock.longValue)
                ?: 0).milliseconds - (firstTimeZone?.getOffset(clock.longValue)
                ?: 0).milliseconds
        Clock(abs(distance.inWholeMinutes / 60.0)).asRemainingTime(LocalResources.current)
    }

    @Composable
    fun FirstTimeZoneClock(timeZoneModifier: Modifier = Modifier) = TimeZoneClock(
        timeZone = firstTimeZone,
        onTimeZoneChange = { firstTimeZone = it },
        clock = clock,
        zones = zones,
        pendingConfirms = pendingConfirms,
        modifier = timeZoneModifier,
    )

    @Composable
    fun SecondTimeZoneClock(timeZoneModifier: Modifier = Modifier) = TimeZoneClock(
        timeZone = secondTimeZone,
        onTimeZoneChange = { secondTimeZone = it },
        clock = clock,
        zones = zones,
        pendingConfirms = pendingConfirms,
        modifier = timeZoneModifier,
    )

    TimeZonePanes(isLandscape(), difference, { FirstTimeZoneClock(it) }, { SecondTimeZoneClock(it) })
}

@Composable
private fun SharedTransitionScope.ConverterAndDistance(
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
    val resources = LocalResources.current
    LaunchedEffect(screenMode, today) {
        onResetActionChange {
            when (screenMode) {
                ConverterScreenMode.CONVERTER -> selectedDate = today
                ConverterScreenMode.DISTANCE -> {
                    selectedDate = today
                    secondSelectedDate = today
                }

                else -> {}
            }
        }
        onShareActionChange { shareFacilitator ->
            if (screenMode == ConverterScreenMode.CONVERTER) {
                val calendarsList = enabledCalendarsWithDefault
                val otherCalendars = calendarsList - calendar
                shareFacilitator.shareText(
                    text = listOf(
                        dayTitleSummary(
                            jdn = selectedDate,
                            date = selectedDate on calendar,
                        ),
                        equivalentToString,
                        otherCalendars.joinToString(spacedComma) {
                            formatDate(date = selectedDate on it)
                        },
                    ).joinToString(separator = " "),
                )
            } else if (screenMode == ConverterScreenMode.DISTANCE) {
                shareFacilitator.shareText(
                    text = listOf(
                        calculateDaysDifference(
                            resources,
                            jdn = selectedDate,
                            baseJdn = secondSelectedDate,
                            calendar = calendar,
                        ),
                        formatDate(selectedDate on calendar),
                        formatDate(secondSelectedDate on calendar),
                    ).joinToString("\n"),
                )
            }
        }
    }

    @Composable
    fun DaysDistanceSecondPart() {
        Column {
            TextWithSlideAnimation(
                text = calculateDaysDifference(
                    resources = LocalResources.current,
                    jdn = selectedDate,
                    baseJdn = secondSelectedDate,
                    calendar = calendar,
                ),
            )
            DatePicker(
                today = today,
                calendar = calendar,
                value = secondSelectedDate,
                pendingConfirms = pendingConfirms,
                onValueChange = { secondSelectedDate = it },
            )
        }
    }

    val calendarsList = enabledCalendarsWithDefault
    if (calendar !in calendarsList) calendar = mainCalendar
    var isExpanded by rememberSaveable { mutableStateOf(true) }

    @Composable
    fun CalendarsOverview(calendarsOverviewModifier: Modifier = Modifier) = CalendarsOverview(
        modifier = calendarsOverviewModifier,
        jdn = selectedDate,
        today = today,
        selectedCalendar = calendar,
        shownCalendars = calendarsList - calendar,
        isExpanded = isExpanded,
        navigateToCalendarsPrioritySettings = navigateToCalendarsPrioritySettings,
        navigateToAstronomy = navigateToAstronomy,
    )

    Column(modifier.padding(horizontal = 24.dp)) {
        ConverterPanes(
            landscape = isLandscape(),
            distance = screenMode == ConverterScreenMode.DISTANCE,
            isGradient = isGradient,
            toggleExpanded = { isExpanded = !isExpanded },
            controls = {
                CalendarPicker(
                    value = calendar,
                    items = calendarsList,
                    backgroundColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                ) { calendar = it }
                DatePicker(
                    today = today,
                    calendar = calendar,
                    value = selectedDate,
                    pendingConfirms = pendingConfirms,
                    onValueChange = { selectedDate = it },
                )
            },
            overview = { CalendarsOverview(it) },
            distancePicker = { DaysDistanceSecondPart() },
        )

        AnimatedVisibility(
            isAstronomicalExtraFeaturesEnabled && screenMode == ConverterScreenMode.DISTANCE && !(secondSelectedDate == selectedDate && selectedDate == today),
        ) {
            val isPersian = calendar == Calendar.SHAMSI
            val zodiacs = listOf(selectedDate, secondSelectedDate).map {
                if (isPersian) ChineseZodiac.fromPersianCalendar(it.toPersianDate())
                else ChineseZodiac.fromChineseCalendar(ChineseCalendar(it.toGregorianCalendar().time)[ChineseCalendar.YEAR])
            }
            TextWithSlideAnimation(
                @Suppress("SimplifiableCallChain") zodiacs.map { it.format(true, isPersian) }
                    .joinToString(spacedComma) + spacedColon + stringResource((zodiacs[0] compatibilityWith zodiacs[1]).title),
            )
        }
    }
}

@Composable
private fun TimeZoneClock(
    timeZone: TimeZone?,
    onTimeZoneChange: (TimeZone) -> Unit,
    clock: MutableLongState,
    zones: List<TimeZone>,
    pendingConfirms: SnapshotStateList<() -> Unit>,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val time = GregorianCalendar(timeZone).also { it.timeInMillis = clock.longValue }
    fun setTime(field: Int, value: Int) {
        view.performHapticFeedbackVirtualKey()
        time.timeInMillis = clock.longValue
        time[field] = value
        clock.longValue = time.timeInMillis
    }
    TimeZoneWheels(
        numeral = numeral,
        zoneCount = zones.size,
        selected = zones.indexOf(timeZone).coerceAtLeast(0),
        zoneLabel = {
            val hoursFraction =
                (zones[it].getOffset(clock.longValue)).milliseconds / 1.hours
            val [h, m] = Clock(abs(hoursFraction)).toHoursAndMinutesPair()
            val sign = if (hoursFraction < 0) "-" else "+"
            val offset = "%s%02d:%02d".format(Locale.ENGLISH, sign, h, m)
            val id = zones[it].id.replace("_", " ").replace(Regex(".*/"), "")
            "$id ($offset)"
        },
        hour = time[GregorianCalendar.HOUR_OF_DAY],
        minute = time[GregorianCalendar.MINUTE],
        onZone = {
            view.performHapticFeedbackVirtualKey()
            onTimeZoneChange(zones[it])
        },
        onHour = { setTime(GregorianCalendar.HOUR_OF_DAY, it) },
        onMinute = { setTime(GregorianCalendar.MINUTE, it) },
        pendingConfirms = pendingConfirms,
        modifier = modifier,
    )
}
