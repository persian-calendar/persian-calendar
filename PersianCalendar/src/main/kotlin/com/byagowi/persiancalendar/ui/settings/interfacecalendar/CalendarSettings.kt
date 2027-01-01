package com.byagowi.persiancalendar.ui.settings.interfacecalendar

import android.Manifest
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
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
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.title
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.events
import com.byagowi.persiancalendar.shared.generated.resources.events_summary
import com.byagowi.persiancalendar.shared.generated.resources.settings
import com.byagowi.persiancalendar.shared.generated.resources.show_device_calendar_events
import com.byagowi.persiancalendar.shared.generated.resources.show_device_calendar_events_summary
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.LocalWeekPreferences
import com.byagowi.persiancalendar.ui.about.EnableInDeviceCalendar
import com.byagowi.persiancalendar.ui.calendar.DeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.common.AskForCalendarPermissionDialog
import com.byagowi.persiancalendar.ui.icons.material.filled.settingsIcon
import com.byagowi.persiancalendar.ui.preferencesUpdateToken
import com.byagowi.persiancalendar.ui.settings.AstronomySettings
import com.byagowi.persiancalendar.ui.settings.CalendarOrderPreference
import com.byagowi.persiancalendar.ui.settings.HijriOffsetChoice
import com.byagowi.persiancalendar.ui.settings.SettingsClickable
import com.byagowi.persiancalendar.ui.settings.SettingsSwitch
import com.byagowi.persiancalendar.ui.settings.WeekNumberPreference
import com.byagowi.persiancalendar.ui.settings.WeekSettings
import com.byagowi.persiancalendar.ui.settings.interfacecalendar.calendarsorder.CalendarPreferenceDialog
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appSwitchColors
import com.byagowi.persiancalendar.ui.utils.highlightItem
import com.byagowi.persiancalendar.ui.utils.performLongPress
import com.byagowi.persiancalendar.utils.DeviceCalendarSettings
import com.byagowi.persiancalendar.utils.isIslamicOffsetExpired
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.readHijriOffset
import com.byagowi.persiancalendar.utils.showUnsupportedActionToast
import org.jetbrains.compose.resources.stringResource
import java.util.TimeZone

@Composable
fun CalendarSettings(
    hasEvents: Boolean,
    destination: String?,
    destinationItem: String?,
    deviceEventsCache: DeviceCalendarEventsCache,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    val [language, numeral] = calendarText
    val astronomy = LocalContext.current.appSettings.astronomy
    val deviceCalendarSettings = LocalContext.current.appSettings.deviceCalendars
    val enabledCalendars = LocalCalendars.current.enabledCalendars
    val weekPreferences = LocalWeekPreferences.current
    Column(modifier = modifier) {
        val context = LocalContext.current
        val today = remember { Jdn.today(context.calendarTimeZone) }
        if ((language.isIranExclusive || language.isAfghanistanExclusive || language.isUserAbleToReadPersian) && (when (TimeZone.getDefault()?.id) {
                AFGHANISTAN_TIMEZONE_ID, IRAN_TIMEZONE_ID -> false
                else -> true
            } || !today.isYearSupportedOnApp)
        )
            EnableInDeviceCalendar(Modifier.align(Alignment.CenterHorizontally))
        AnimatedVisibility(language.isIranExclusive || language.isAfghanistanExclusive || language.isUserAbleToReadPersian || hasEvents || Calendar.SHAMSI in enabledCalendars) {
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
                value = deviceCalendarSettings.enabled,
                title = stringResource(Res.string.show_device_calendar_events),
                summary = stringResource(Res.string.show_device_calendar_events_summary),
                onBeforeToggle = {
                    if (it && ActivityCompat.checkSelfPermission(
                            context, Manifest.permission.READ_CALENDAR,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        showPermissionDialog = true
                        false
                    } else {
                        it
                    }
                },
                extraWidget = {
                    var showEventsSettingsDialog by rememberSaveable { mutableStateOf(false) }
                    Row {
                        AnimatedVisibility(
                            deviceCalendarSettings.enabled &&
                                resolveDeviceCalendars(deviceEventsCache) {}
                                    .orEmpty()
                                    .isNotEmpty(),
                        ) { FilledSettingsButton { showEventsSettingsDialog = true } }
                    }
                    if (showEventsSettingsDialog)
                        EventsSettingsDialog(deviceCalendarSettings, deviceEventsCache) {
                            showEventsSettingsDialog = false
                        }
                },
            )
            if (showPermissionDialog)
                AskForCalendarPermissionDialog {
                    showPermissionDialog = false
                }
        }
        Box(Modifier.highlightItem(destination == PREF_MAIN_CALENDAR_KEY)) {
            CalendarOrderPreference(defaultOpen = destination == PREF_MAIN_CALENDAR_KEY) {
                CalendarPreferenceDialog(onDismissRequest = it)
            }
        }
        WeekOfYearSetting()
        val feedback = LocalHapticFeedback.current
        AstronomySettings(
            astronomy.enabled, astronomy.showMoonInScorpio,
            onEnabledChange = { enabled ->
                feedback.performLongPress()
                val preferences = context.preferences
                preferences.edit {
                    if (PREF_SHOW_MOON_IN_SCORPIO !in preferences) {
                        putBoolean(PREF_SHOW_MOON_IN_SCORPIO, DEFAULT_SHOW_MOON_IN_SCORPIO)
                    }
                    putBoolean(PREF_ASTRONOMICAL_FEATURES, enabled)
                }
            },
            onScorpioChange = { enabled ->
                feedback.performLongPress()
                context.preferences.edit { putBoolean(PREF_SHOW_MOON_IN_SCORPIO, enabled) }
            },
            colors = appSwitchColors(),
            symbolFont = FontFamily(Font(R.font.notosanssymbolsregularzodiacsubset)),
        )
        AnimatedVisibility(Calendar.ISLAMIC in enabledCalendars) {
            val preferences = context.preferences
            LaunchedEffect(Unit) {
                if (PREF_HIJRI_OFFSET in preferences &&
                    preferences.isIslamicOffsetExpired(Jdn.today(context.calendarTimeZone))
                ) {
                    preferences.edit { putString(PREF_HIJRI_OFFSET, DEFAULT_HIJRI_OFFSET.toString()) }
                }
            }
            val offset =
                remember(preferences, preferencesUpdateToken) {
                    preferences.readHijriOffset(Jdn.today(context.calendarTimeZone))
                }
            HijriOffsetChoice(offset, numeral) { value ->
                preferences.edit { putString(PREF_HIJRI_OFFSET, value.toString()) }
            }
        }
        WeekSettings(
            weekPreferences.start, weekPreferences.weekends, title = { it.title(calendarText) },
            onStartChange = { day ->
                context.preferences.edit { putString(PREF_WEEK_START, day.ordinal.toString()) }
            },
            onWeekendsChange = { days ->
                context.preferences.edit { putStringSet(PREF_WEEK_ENDS, days.map { it.ordinal.toString() }.toSet()) }
            },
        )
    }
}

@Composable
fun WeekOfYearSetting() {
    val weekPreferences = LocalWeekPreferences.current
    val preferences = LocalContext.current.preferences
    val feedback = LocalHapticFeedback.current
    WeekNumberPreference(weekPreferences.showWeekNumbers, appSwitchColors()) {
        feedback.performLongPress()
        preferences.edit { putBoolean(PREF_SHOW_WEEK_OF_YEAR_NUMBER, it) }
    }
}

@Composable
private fun FilledSettingsButton(onClick: () -> Unit) {
    val defaultColors = IconButtonDefaults.filledIconButtonColors()
    val colors =
        defaultColors.copy(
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
    settings: DeviceCalendarSettings,
    deviceEventsCache: DeviceCalendarEventsCache,
    onDismissRequest: () -> Unit,
) {
    val language = LocalCalendarText.current.language
    val holidayString = LocalCalendarText.current.holidayString
    val context = LocalContext.current
    val idsToExclude = remember { settings.excludedIds.toMutableStateList() }
    val holidaysIds = remember { settings.holidayIds.toMutableStateList() }
    var showHolidaysToggles by rememberSaveable { mutableStateOf(holidaysIds.isNotEmpty()) }
    val calendars =
        resolveDeviceCalendars(deviceEventsCache) {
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
            val shownIds =
                latestCalendars
                    ?.values
                    ?.flatten()
                    ?.map { it.id }
                    ?.toSet()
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
    val holidayLabel =
        if (language.isArabicScript)
            holidayString
        else
            holidayString.replaceFirstChar { it.uppercaseChar() }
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
                    modifier =
                        Modifier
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
                            }.padding(end = 16.dp),
                    )
                }
            }
            values.forEach { entry ->
                val visibility = entry.id !in idsToExclude
                val isHoliday = entry.id in holidaysIds
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .toggleable(visibility, role = Role.Checkbox) {
                                if (!it) {
                                    idsToExclude += entry.id
                                } else {
                                    idsToExclude -= entry.id
                                    if (isHoliday) holidaysIds -= entry.id
                                }
                            }.height(42.dp),
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = visibility,
                            onCheckedChange = null,
                            modifier = Modifier.padding(start = 24.dp, end = 16.dp),
                            colors =
                                CheckboxDefaults.colors().let { colors ->
                                    if (entry.color != null)
                                        colors.copy(
                                            checkedBorderColor = entry.color,
                                            checkedBoxColor = entry.color,
                                            uncheckedBorderColor = entry.color,
                                        )
                                    else
                                        colors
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
                            modifier =
                                Modifier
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
    val result =
        deviceEventsCache.rememberProviderQuery<Map<String, List<CalendarsEntry>>?>(
            key = context,
            empty = null,
            permissionGranted = {
                ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                    PackageManager.PERMISSION_GRANTED
            },
        ) { cancellationSignal ->
            context.contentResolver
                .query(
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
