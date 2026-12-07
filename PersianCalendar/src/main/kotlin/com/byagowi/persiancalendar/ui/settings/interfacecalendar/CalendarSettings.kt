package com.byagowi.persiancalendar.ui.settings.interfacecalendar

import android.Manifest
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.edit
import androidx.core.database.getIntOrNull
import com.byagowi.persiancalendar.AFGHANISTAN_TIMEZONE_ID
import com.byagowi.persiancalendar.DEFAULT_HIJRI_OFFSET
import com.byagowi.persiancalendar.DEFAULT_SHOW_MOON_IN_SCORPIO
import com.byagowi.persiancalendar.IRAN_TIMEZONE_ID
import com.byagowi.persiancalendar.PREF_ASTRONOMICAL_FEATURES
import com.byagowi.persiancalendar.PREF_CALENDARS_IDS_AS_HOLIDAY
import com.byagowi.persiancalendar.PREF_CALENDARS_IDS_TO_EXCLUDE
import com.byagowi.persiancalendar.PREF_HIJRI_OFFSET
import com.byagowi.persiancalendar.PREF_HOLIDAY_TYPES
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.PREF_SHOW_DEVICE_CALENDAR_EVENTS
import com.byagowi.persiancalendar.PREF_SHOW_MOON_IN_SCORPIO
import com.byagowi.persiancalendar.PREF_SHOW_WEEK_OF_YEAR_NUMBER
import com.byagowi.persiancalendar.PREF_WEEK_ENDS
import com.byagowi.persiancalendar.PREF_WEEK_START
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.global.enabledCalendars
import com.byagowi.persiancalendar.global.eventCalendarsIdsAsHoliday
import com.byagowi.persiancalendar.global.eventCalendarsIdsToExclude
import com.byagowi.persiancalendar.global.eventsRepository
import com.byagowi.persiancalendar.global.hijriCalendarOffset
import com.byagowi.persiancalendar.global.holidayString
import com.byagowi.persiancalendar.global.isAstronomicalExtraFeaturesEnabled
import com.byagowi.persiancalendar.global.isShowDeviceCalendarEvents
import com.byagowi.persiancalendar.global.isShowWeekOfYearEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.showMoonInScorpio
import com.byagowi.persiancalendar.global.weekEnds
import com.byagowi.persiancalendar.global.weekStart
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.astronomical_info_summary
import com.byagowi.persiancalendar.shared.generated.resources.astronomy
import com.byagowi.persiancalendar.shared.generated.resources.calendars_priority
import com.byagowi.persiancalendar.shared.generated.resources.calendars_priority_summary
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.events
import com.byagowi.persiancalendar.shared.generated.resources.events_summary
import com.byagowi.persiancalendar.shared.generated.resources.hijri_offset
import com.byagowi.persiancalendar.shared.generated.resources.hijri_offset_summary
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.scorpio_symbol
import com.byagowi.persiancalendar.shared.generated.resources.settings
import com.byagowi.persiancalendar.shared.generated.resources.show_device_calendar_events
import com.byagowi.persiancalendar.shared.generated.resources.show_device_calendar_events_summary
import com.byagowi.persiancalendar.shared.generated.resources.show_moon_in_scorpio_summary
import com.byagowi.persiancalendar.shared.generated.resources.week_ends
import com.byagowi.persiancalendar.shared.generated.resources.week_ends_summary
import com.byagowi.persiancalendar.shared.generated.resources.week_number
import com.byagowi.persiancalendar.shared.generated.resources.week_number_summary
import com.byagowi.persiancalendar.shared.generated.resources.week_start
import com.byagowi.persiancalendar.shared.generated.resources.week_start_summary
import com.byagowi.persiancalendar.ui.about.EnableInDeviceCalendar
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import com.byagowi.persiancalendar.ui.calendar.DeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.common.AskForCalendarPermissionDialog
import com.byagowi.persiancalendar.ui.icons.material.filled.settingsIcon
import com.byagowi.persiancalendar.ui.settings.SettingsClickable
import com.byagowi.persiancalendar.ui.settings.SettingsMultiSelect
import com.byagowi.persiancalendar.ui.settings.SettingsSingleSelect
import com.byagowi.persiancalendar.ui.settings.SettingsSwitch
import com.byagowi.persiancalendar.ui.settings.interfacecalendar.calendarsorder.CalendarPreferenceDialog
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.utils.highlightItem
import com.byagowi.persiancalendar.utils.isIslamicOffsetExpired
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.showUnsupportedActionToast
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.util.TimeZone

@Composable
fun CalendarSettings(
    destination: String?,
    destinationItem: String?,
    deviceEventsCache: DeviceCalendarEventsCache,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        val context = LocalContext.current
        val today = remember { Jdn.today() }
        if ((language.isIranExclusive || language.isAfghanistanExclusive || language.isUserAbleToReadPersian) && (when (TimeZone.getDefault()?.id) {
                AFGHANISTAN_TIMEZONE_ID, IRAN_TIMEZONE_ID -> false
                else -> true
            } || !today.isYearSupportedOnApp)
        ) EnableInDeviceCalendar(Modifier.align(Alignment.CenterHorizontally))
        AnimatedVisibility(language.isIranExclusive || language.isAfghanistanExclusive || language.isUserAbleToReadPersian || !eventsRepository.isEmpty || Calendar.SHAMSI in enabledCalendars) {
            var shownOnce by rememberSaveable { mutableStateOf(false) }
            SettingsClickable(
                title = stringResource(Res.string.events),
                summary = stringResource(Res.string.events_summary),
                defaultOpen = destination == PREF_HOLIDAY_TYPES && destinationItem != PREF_SHOW_DEVICE_CALENDAR_EVENTS,
            ) { onDismissRequest ->
                HolidaysTypesDialog(destinationItem = destinationItem.takeIf { !shownOnce }) {
                    shownOnce = true
                    onDismissRequest()
                }
            }
        }
        Box(Modifier.highlightItem(destinationItem == PREF_SHOW_DEVICE_CALENDAR_EVENTS)) {
            var showPermissionDialog by rememberSaveable { mutableStateOf(false) }
            SettingsSwitch(
                key = PREF_SHOW_DEVICE_CALENDAR_EVENTS,
                value = isShowDeviceCalendarEvents,
                title = stringResource(Res.string.show_device_calendar_events),
                summary = stringResource(Res.string.show_device_calendar_events_summary),
                onBeforeToggle = {
                    if (it && ActivityCompat.checkSelfPermission(
                            context, Manifest.permission.READ_CALENDAR,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        showPermissionDialog = true
                        false
                    } else it
                },
                extraWidget = {
                    var showEventsSettingsDialog by rememberSaveable { mutableStateOf(false) }
                    Row {
                        AnimatedVisibility(
                            isShowDeviceCalendarEvents && resolveDeviceCalendars(deviceEventsCache) {}.orEmpty()
                                .isNotEmpty(),
                        ) { FilledSettingsButton { showEventsSettingsDialog = true } }
                    }
                    if (showEventsSettingsDialog) EventsSettingsDialog(deviceEventsCache) {
                        showEventsSettingsDialog = false
                    }
                },
            )
            if (showPermissionDialog) AskForCalendarPermissionDialog {
                showPermissionDialog = false
            }
        }
        Box(Modifier.highlightItem(destination == PREF_MAIN_CALENDAR_KEY)) {
            SettingsClickable(
                title = stringResource(Res.string.calendars_priority),
                summary = stringResource(Res.string.calendars_priority_summary),
                defaultOpen = destination == PREF_MAIN_CALENDAR_KEY,
            ) { onDismissRequest -> CalendarPreferenceDialog(onDismissRequest = onDismissRequest) }
        }
        WeekOfYearSetting()
        run {
            val isAstronomicalExtraFeaturesEnabled = isAstronomicalExtraFeaturesEnabled
            SettingsSwitch(
                key = PREF_ASTRONOMICAL_FEATURES,
                value = isAstronomicalExtraFeaturesEnabled,
                title = stringResource(Res.string.astronomy),
                summary = stringResource(Res.string.astronomical_info_summary),
                onBeforeToggle = {
                    val preferences = context.preferences
                    if (PREF_SHOW_MOON_IN_SCORPIO !in preferences) preferences.edit {
                        putBoolean(PREF_SHOW_MOON_IN_SCORPIO, DEFAULT_SHOW_MOON_IN_SCORPIO)
                    }
                    it
                },
            )
            val showMoonInScorpio = showMoonInScorpio
            AnimatedVisibility(isAstronomicalExtraFeaturesEnabled) {
                SettingsSwitch(
                    key = PREF_SHOW_MOON_IN_SCORPIO,
                    value = showMoonInScorpio,
                    title = stringResource(Res.string.moon_in_scorpio),
                    extraWidget = {
                        Row(
                            Modifier
                                .semantics(mergeDescendants = true) { this.hideFromAccessibility() }
                                .clearAndSetSemantics {},
                        ) {
                            @OptIn(ExperimentalMaterial3Api::class) AnimatedVisibility(
                                showMoonInScorpio,
                            ) {
                                val coroutine = rememberCoroutineScope()
                                val tooltipState = rememberTooltipState()
                                TooltipBox(
                                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                        TooltipAnchorPosition.Above,
                                    ),
                                    tooltip = { PlainTooltip { Text(stringResource(Res.string.scorpio_symbol)) } },
                                    state = tooltipState,
                                    enableUserInput = false,
                                    modifier = Modifier.clickable(
                                        indication = null,
                                        interactionSource = null,
                                    ) { coroutine.launch { tooltipState.show() } },
                                ) {
                                    Text(
                                        Zodiac.SCORPIO.symbol,
                                        fontFamily = FontFamily(
                                            Font(
                                                R.font.notosanssymbolsregularzodiacsubset,
                                            ),
                                        ),
                                        fontSize = 20.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )
                                }
                            }
                        }
                    },
                    summary = stringResource(Res.string.show_moon_in_scorpio_summary),
                )
            }
        }
        AnimatedVisibility(Calendar.ISLAMIC in enabledCalendars) {
            LaunchedEffect(Unit) {
                val preferences = context.preferences
                if (PREF_HIJRI_OFFSET in preferences && preferences.isIslamicOffsetExpired) preferences.edit {
                    putString(PREF_HIJRI_OFFSET, DEFAULT_HIJRI_OFFSET.toString())
                }
            }
            SettingsSingleSelect(
                key = PREF_HIJRI_OFFSET,
                // One is formatted with locale's numerals and the other used for keys isn't
                entries = remember(numeral) { (-2..2).map(numeral::format) },
                entryValues = remember { (-2..2).map { it.toString() } },
                persistedValue = hijriCalendarOffset.toString(),
                dialogTitleResId = Res.string.hijri_offset,
                title = stringResource(Res.string.hijri_offset),
                summaryResId = Res.string.hijri_offset_summary,
            )
        }
        val weekDays = remember(weekStart) { WeekDay.entries.map { it + weekStart.ordinal } }
        val weekDaysTitles = remember(weekDays) { weekDays.map { it.title } }
        val weekDaysValues = remember(weekDays) { weekDays.map { it.ordinal.toString() } }
        SettingsSingleSelect(
            key = PREF_WEEK_START,
            entries = weekDaysTitles,
            entryValues = weekDaysValues,
            persistedValue = weekStart.ordinal.toString(),
            dialogTitleResId = Res.string.week_start_summary,
            title = stringResource(Res.string.week_start),
        )
        SettingsMultiSelect(
            key = PREF_WEEK_ENDS,
            entries = weekDaysTitles,
            entryValues = weekDaysValues,
            persistedSet = weekEnds.map { it.ordinal.toString() }.toSet(),
            dialogTitleRes = Res.string.week_ends_summary,
            title = stringResource(Res.string.week_ends),
        )
    }
}

@Composable
fun WeekOfYearSetting() {
    SettingsSwitch(
        key = PREF_SHOW_WEEK_OF_YEAR_NUMBER,
        value = isShowWeekOfYearEnabled,
        title = stringResource(Res.string.week_number),
        summary = stringResource(Res.string.week_number_summary),
    )
}

@Composable
private fun FilledSettingsButton(onClick: () -> Unit) {
    val defaultColors = IconButtonDefaults.filledIconButtonColors()
    val colors = defaultColors.copy(
        containerColor = animateColor(defaultColors.containerColor).value,
        contentColor = animateColor(defaultColors.contentColor).value,
    )
    FilledIconButton(colors = colors, onClick = onClick) {
        Icon(settingsIcon, contentDescription = stringResource(Res.string.settings))
    }
}

private data class CalendarsEntry(
    val id: Long,
    val accountName: String,
    val displayName: String,
    val color: Color?,
)

@Composable
private fun EventsSettingsDialog(
    deviceEventsCache: DeviceCalendarEventsCache,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val idsToExclude = remember {
        buildList { eventCalendarsIdsToExclude.forEach { add(it) } }.toMutableStateList()
    }
    val holidaysIds = remember {
        buildList { eventCalendarsIdsAsHoliday.forEach { add(it) } }.toMutableStateList()
    }
    var showHolidaysToggles by rememberSaveable { mutableStateOf(holidaysIds.isNotEmpty()) }
    val calendars = resolveDeviceCalendars(deviceEventsCache) {
        showUnsupportedActionToast(context)
        onDismissRequest()
    }
    var lastSuccessfulCalendars by remember {
        mutableStateOf<Map<String, List<CalendarsEntry>>?>(null)
    }
    LaunchedEffect(calendars) {
        if (calendars != null) lastSuccessfulCalendars = calendars
    }
    val latestCalendars by rememberUpdatedState(calendars ?: lastSuccessfulCalendars)
    DisposableEffect(Unit) {
        onDispose {
            // A dismissed or failed initial load must not erase the saved calendar selection.
            val shownIds = latestCalendars?.values?.flatten()?.map { it.id }?.toSet()
                ?: return@onDispose
            context.preferences.edit {
                putString(
                    PREF_CALENDARS_IDS_TO_EXCLUDE,
                    shownIds.intersect(idsToExclude).joinToString(","),
                )
                putString(
                    PREF_CALENDARS_IDS_AS_HOLIDAY,
                    shownIds.intersect(holidaysIds).joinToString(","),
                )
            }
        }
    }
    val holidayLabel = if (language.isArabicScript) holidayString
    else holidayString.replaceFirstChar { it.uppercaseChar() }
    AppDialog(
        onDismissRequest = onDismissRequest,
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.close)) }
        },
        neutralButton = {
            Row {
                AnimatedVisibility(!showHolidaysToggles) {
                    TextButton(onClick = { showHolidaysToggles = true }) { Text(holidayLabel) }
                }
            }
        },
    ) {
        var holidayTextWidth by remember { mutableStateOf(64.dp) }
        calendars.orEmpty().entries.forEachIndexed { i, [accountName, values] ->
            Spacer(Modifier.height((if (i == 0) 24 else 16).dp))
            Row {
                Text(
                    accountName,
                    modifier = Modifier
                        .alignByBaseline()
                        .padding(start = 24.dp, bottom = 8.dp)
                        .weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                AnimatedVisibility(i == 0 && showHolidaysToggles, Modifier.alignByBaseline()) {
                    val density = LocalDensity.current
                    Text(
                        holidayLabel,
                        Modifier
                            .onSizeChanged {
                                holidayTextWidth = with(density) { it.width.toDp() }
                            }
                            .padding(end = 16.dp),
                    )
                }
            }
            values.forEach { entry ->
                val visibility = entry.id !in idsToExclude
                val isHoliday = entry.id in holidaysIds
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .toggleable(visibility, role = Role.Checkbox) {
                            if (!it) idsToExclude += entry.id else {
                                idsToExclude -= entry.id
                                if (isHoliday) holidaysIds -= entry.id
                            }
                        }
                        .height(42.dp),
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = visibility,
                            onCheckedChange = null,
                            modifier = Modifier.padding(start = 24.dp, end = 16.dp),
                            colors = CheckboxDefaults.colors().let { colors ->
                                if (entry.color != null) colors.copy(
                                    checkedBorderColor = entry.color,
                                    checkedBoxColor = entry.color,
                                    uncheckedBorderColor = entry.color,
                                ) else colors
                            },
                        )
                        Text(entry.displayName)
                    }
                    AnimatedVisibility(showHolidaysToggles && visibility) {
                        Checkbox(
                            checked = isHoliday,
                            onCheckedChange = { value ->
                                if (value) holidaysIds += entry.id else holidaysIds -= entry.id
                            },
                            modifier = Modifier
                                .width(holidayTextWidth)
                                .padding(end = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun resolveDeviceCalendars(
    deviceEventsCache: DeviceCalendarEventsCache,
    onFailure: (Throwable) -> Unit,
): Map<String, List<CalendarsEntry>>? {
    val context = LocalContext.current.applicationContext
    val result = deviceEventsCache.rememberProviderQuery<Map<String, List<CalendarsEntry>>?>(
        key = context,
        empty = null,
        permissionGranted = {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                    PackageManager.PERMISSION_GRANTED
        },
    ) { cancellationSignal ->
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(
                CalendarContract.Calendars._ID, // 0
                CalendarContract.Calendars.ACCOUNT_NAME, // 1
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, // 2
                CalendarContract.Calendars.CALENDAR_COLOR, // 3
                CalendarContract.Calendars.VISIBLE, // 4
            ),
            null, null, null, cancellationSignal,
        )?.use { cursor ->
            generateSequence {
                cancellationSignal.throwIfCanceled()
                if (cursor.moveToNext()) cursor else null
            }.filter {
                it.getString(4) == "1"
            }.map {
                CalendarsEntry(
                    it.getLong(0),
                    it.getString(1).orEmpty(),
                    it.getString(2).orEmpty(),
                    it.getIntOrNull(3)?.let(::Color),
                )
            }.groupBy { it.accountName }
        }
    }
    val latestOnFailure by rememberUpdatedState(onFailure)
    LaunchedEffect(result.error) {
        result.error?.let {
            logException(it)
            latestOnFailure(it)
        }
    }
    return result.data
}
