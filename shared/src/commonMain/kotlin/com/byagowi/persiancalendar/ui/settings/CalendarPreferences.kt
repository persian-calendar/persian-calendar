package com.byagowi.persiancalendar.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.astronomical_info_summary
import com.byagowi.persiancalendar.shared.generated.resources.astronomy
import com.byagowi.persiancalendar.shared.generated.resources.calendars_priority
import com.byagowi.persiancalendar.shared.generated.resources.calendars_priority_summary
import com.byagowi.persiancalendar.shared.generated.resources.hijri_offset
import com.byagowi.persiancalendar.shared.generated.resources.hijri_offset_summary
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.scorpio_symbol
import com.byagowi.persiancalendar.shared.generated.resources.show_moon_in_scorpio_summary
import com.byagowi.persiancalendar.shared.generated.resources.spaced_comma
import com.byagowi.persiancalendar.shared.generated.resources.week_ends
import com.byagowi.persiancalendar.shared.generated.resources.week_ends_summary
import com.byagowi.persiancalendar.shared.generated.resources.week_number
import com.byagowi.persiancalendar.shared.generated.resources.week_number_summary
import com.byagowi.persiancalendar.shared.generated.resources.week_start
import com.byagowi.persiancalendar.shared.generated.resources.week_start_summary
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun AstronomySettings(
    enabled: Boolean,
    showMoonInScorpio: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onScorpioChange: (Boolean) -> Unit,
    colors: SwitchColors = SwitchDefaults.colors(),
    symbolFont: FontFamily? = null,
) {
    SettingsSwitchRow(
        stringResource(Res.string.astronomy), stringResource(Res.string.astronomical_info_summary),
        enabled, onEnabledChange, colors = colors,
    )
    AnimatedVisibility(enabled) {
        SettingsSwitchRow(
            stringResource(Res.string.moon_in_scorpio), stringResource(Res.string.show_moon_in_scorpio_summary),
            showMoonInScorpio, onScorpioChange, colors = colors,
        ) {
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
                        positionProvider =
                            TooltipDefaults.rememberTooltipPositionProvider(
                                TooltipAnchorPosition.Above,
                            ),
                        tooltip = { PlainTooltip { Text(stringResource(Res.string.scorpio_symbol)) } },
                        state = tooltipState,
                        enableUserInput = false,
                        modifier =
                            Modifier.clickable(
                                indication = null,
                                interactionSource = null,
                            ) { coroutine.launch { tooltipState.show() } },
                    ) {
                        Text(
                            Zodiac.SCORPIO.symbol,
                            fontFamily = symbolFont,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HijriOffsetChoice(offset: Int, numeral: Numeral, onChange: (Int) -> Unit) {
    SettingsChoice(
        title = stringResource(Res.string.hijri_offset),
        value = offset,
        options = (-2..2).associateWith(numeral::format),
        summary = stringResource(Res.string.hijri_offset_summary),
        change = onChange,
    )
}

@Composable
fun WeekSettings(
    weekStart: WeekDay,
    weekends: Set<WeekDay>,
    title: (WeekDay) -> String,
    onStartChange: (WeekDay) -> Unit,
    onWeekendsChange: (Set<WeekDay>) -> Unit,
) {
    val options = WeekDay.entries.map { it + weekStart.ordinal }.associateWith(title)
    SettingsChoice(
        title = stringResource(Res.string.week_start),
        value = weekStart,
        options = options,
        dialogTitle = stringResource(Res.string.week_start_summary),
        change = onStartChange,
    )
    SettingsMultiChoice(
        title = stringResource(Res.string.week_ends),
        summary = options.filterKeys { it in weekends }.values.joinToString(stringResource(Res.string.spaced_comma)),
        value = weekends,
        options = options,
        dialogTitle = stringResource(Res.string.week_ends_summary),
        change = onWeekendsChange,
    )
}

@Composable
fun CalendarOrderPreference(
    defaultOpen: Boolean = false,
    content: @Composable (() -> Unit) -> Unit,
) {
    SettingsClickable(
        title = stringResource(Res.string.calendars_priority),
        summary = stringResource(Res.string.calendars_priority_summary),
        defaultOpen = defaultOpen,
        dialog = content,
    )
}

@Composable
fun WeekNumberPreference(
    enabled: Boolean,
    colors: SwitchColors = SwitchDefaults.colors(),
    change: (Boolean) -> Unit,
) {
    SettingsSwitchRow(
        stringResource(Res.string.week_number), stringResource(Res.string.week_number_summary),
        enabled, change, colors = colors,
    )
}
