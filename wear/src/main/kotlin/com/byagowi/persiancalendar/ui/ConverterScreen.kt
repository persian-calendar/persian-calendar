package com.byagowi.persiancalendar.ui

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.DatePickerDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.PickerGroup
import androidx.wear.compose.material3.PickerState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.tooling.preview.devices.WearDevices
import com.byagowi.persiancalendar.LocaleUtils
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.today

@Composable
private fun PickerState.rememberSelectedIndex(): Int {
    val index by remember(this) { derivedStateOf { selectedOptionIndex } }
    return index
}

@Composable
fun ConverterScreen(todayJdn: Jdn, modifier: Modifier = Modifier) {
    val localeUtils = LocaleUtils()
    val today = listOf(todayJdn.toPersianDate(), todayJdn.toCivilDate(), todayJdn.toIslamicDate())

    var selectedIndex by rememberSaveable { mutableIntStateOf(1) }
    // This one could use rememberPickerState but the rest doesn't as we need to control the keys
    // and, it's great they were generous enough to make PickerState public say unlike pager state…
    val calendarPickerState =
        rememberSaveable(saver = PickerState.Saver) {
            PickerState(3, 0, false)
        }
    val calendarIndex = calendarPickerState.rememberSelectedIndex()
    val yearsLimit = 200
    val yearPickerState =
        rememberSaveable(
            calendarIndex, yearsLimit, saver = PickerState.Saver,
        ) { PickerState(yearsLimit, yearsLimit / 2) }
    val monthPickerState =
        rememberSaveable(
            calendarIndex, today[calendarIndex].month, saver = PickerState.Saver,
        ) { PickerState(12, today[calendarIndex].month - 1) }
    val year = yearPickerState.rememberSelectedIndex() - yearsLimit / 2 + today[calendarIndex].year
    val month = monthPickerState.rememberSelectedIndex() + 1
    val calendar =
        when (calendarIndex) {
            0 -> Calendar.SHAMSI
            1 -> Calendar.GREGORIAN
            else -> Calendar.ISLAMIC
        }
    val days = calendar.getMonthLength(year, month)
    val dayPickerState =
        rememberSaveable(calendarIndex, saver = PickerState.Saver) {
            PickerState(days, (today[calendarIndex].dayOfMonth - 1).coerceAtMost(days - 1))
        }
    SideEffect {
        if (dayPickerState.numberOfOptions != days) dayPickerState.numberOfOptions = days
    }
    val currentJdn =
        Jdn(calendar, year, month, (dayPickerState.rememberSelectedIndex() + 1).coerceAtMost(days))

    ScreenScaffold(modifier) {
        val pickerStates =
            listOf(
                calendarPickerState,
                dayPickerState,
                monthPickerState,
                yearPickerState,
            )
        PickerGroup(selectedPickerState = pickerStates[selectedIndex]) {
            pickerStates.forEachIndexed { i, pickerState ->
                PickerGroupItem(
                    pickerState = pickerState,
                    selected = selectedIndex == i,
                    onSelected = { selectedIndex = i },
                ) { optionIndex, pickerSelected ->
                    Text(
                        when (i) {
                            0 -> {
                                when (optionIndex) {
                                    0 -> "شمسی"
                                    1 -> "میلادی"
                                    else -> "قمری"
                                }
                            }

                            1 -> {
                                localeUtils.format(optionIndex + 1)
                            }

                            2 -> {
                                when (calendarIndex) {
                                    0 -> localeUtils.persianMonths
                                    1 -> localeUtils.gregorianMonths
                                    else -> localeUtils.islamicMonths
                                }[optionIndex]
                            }

                            else -> {
                                localeUtils.format(
                                    optionIndex + today[calendarIndex].year - yearsLimit / 2,
                                )
                            }
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.defaultMinSize(minWidth = 40.dp),
                        fontSize = MaterialTheme.typography.displayMedium.fontSize,
                        color =
                            if (pickerSelected)
                                DatePickerDefaults.datePickerColors().activePickerContentColor
                            else
                                DatePickerDefaults.datePickerColors().inactivePickerContentColor,
                    )
                }
            }
        }
        OtherCalendars(
            localeUtils = localeUtils,
            day = currentJdn,
            calendarIndex = calendarIndex,
        )
    }
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Composable
internal fun ConverterScreenPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AppScaffold { ConverterScreen(remember { Jdn.today() }) }
    }
}
