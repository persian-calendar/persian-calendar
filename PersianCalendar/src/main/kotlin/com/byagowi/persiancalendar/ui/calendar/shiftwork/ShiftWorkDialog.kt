package com.byagowi.persiancalendar.ui.calendar.shiftwork

import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_RECURS
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_SETTING
import com.byagowi.persiancalendar.PREF_SHIFT_WORK_STARTING_JDN
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.shiftWorkSettings
import com.byagowi.persiancalendar.global.shiftWorkTitles
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.add
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.more_options
import com.byagowi.persiancalendar.shared.generated.resources.recurs
import com.byagowi.persiancalendar.shared.generated.resources.remove
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_days_head
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_record_title
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_reset_button
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_starting_date
import com.byagowi.persiancalendar.shared.generated.resources.shift_work_starting_date_edit
import com.byagowi.persiancalendar.ui.common.AppDropdownMenu
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.DialogSurface
import com.byagowi.persiancalendar.ui.common.ExpandArrow
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.icons.material.filled.removeCircleOutlineIcon
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.theme.appDialogProperties
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import com.byagowi.persiancalendar.ui.utils.SettingsItemHeight
import com.byagowi.persiancalendar.utils.formatDate
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.putJdn
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ShiftWorkDialog(
    selectedJdn: Jdn,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    BasicAlertDialog(
        properties = appDialogProperties(),
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        DialogSurface {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.bodyMedium,
            ) {
                ShiftWorkDialogContent(
                    selectedJdn = selectedJdn,
                    onDismissRequest = onDismissRequest,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
@VisibleForTesting
fun ShiftWorkDialogContent(
    selectedJdn: Jdn,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val shiftWorks = rememberSaveable {
        val items = shiftWorkSettings.records.takeIf { it.isNotEmpty() } ?: listOf(
            ShiftWorkRecord(shiftWorkKeyToString("d"), 1),
        )
        mutableStateListOf<ShiftWorkRecord>().apply { addAll(items) }
    }
    var isFirstSetup by rememberSaveable { mutableStateOf(shiftWorkSettings.startingJdn == null) }
    var startingDate by rememberSaveable {
        mutableStateOf(shiftWorkSettings.startingJdn ?: selectedJdn)
    }
    var recurs by rememberSaveable { mutableStateOf(shiftWorkSettings.recurs) }

    val context = LocalContext.current
    Column(modifier) {
        Text(
            stringResource(
                if (isFirstSetup) Res.string.shift_work_starting_date
                else Res.string.shift_work_starting_date_edit,
                formatDate(startingDate on mainCalendar),
            ),
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(recurs, role = Role.Checkbox) { recurs = it }
                .padding(horizontal = SettingsHorizontalPaddingItem.dp)
                .defaultMinSize(minHeight = SettingsItemHeight.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = recurs, onCheckedChange = null)
            Spacer(Modifier.width(SettingsHorizontalPaddingItem.dp))
            Text(stringResource(Res.string.recurs))
        }
        TextButton(
            onClick = {
                startingDate = selectedJdn
                isFirstSetup = true
                shiftWorks.clear()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) { Text(stringResource(Res.string.shift_work_reset_button)) }

        val lazyListState = rememberLazyListState()
        var selectedTypeDropdownIndex by remember { mutableIntStateOf(-1) }
        var selectedLengthDropdownIndex by remember { mutableIntStateOf(-1) }
        val focusRequester = remember { FocusRequester() }
        val focusManager = LocalFocusManager.current
        Box(
            Modifier
                .weight(weight = 1f, fill = false)
                .fillMaxWidth(),
        ) {
            LazyColumn(state = lazyListState) {
                item {
                    @Suppress("SimplifiableCallChain") val summary =
                        shiftWorks.filter { it.length != 0 }.map {
                            pluralStringResource(
                                Res.plurals.shift_work_record_title,
                                it.length,
                                numeral.format(it.length),
                                shiftWorkKeyToString(it.type),
                            )
                        }.joinToString(spacedComma)
                    Column {
                        AnimatedVisibility(summary.isNotEmpty()) {
                            AnimatedContent(summary, transitionSpec = appCrossfadeSpec) { state ->
                                Text(
                                    state,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                )
                            }
                        }
                    }
                }
                itemsIndexed(shiftWorks) { position, [type, length] ->
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.width(16.dp))
                        Text(text = numeral.format(position + 1) + spacedColon)
                        Box(Modifier.weight(70f)) {
                            TextField(
                                value = shiftWorkKeyToString(type),
                                isError = shiftWorks[position].needsTitle,
                                onValueChange = { value ->
                                    selectedTypeDropdownIndex = -1
                                    // Don't allow inserting '=' or ',' as they have special meaning
                                    val type = value.replace(Regex("[=,]"), "")
                                    shiftWorks[position] = shiftWorks[position].copy(type = type)
                                },
                                trailingIcon = {
                                    IconButton(onClick = { selectedTypeDropdownIndex = position }) {
                                        ExpandArrow(
                                            isExpanded = selectedTypeDropdownIndex == position,
                                            contentDescription = stringResource(Res.string.more_options),
                                        )
                                    }
                                },
                            )
                            val durationString = stringResource(Res.string.shift_work_days_head)
                            AppDropdownMenu(
                                expanded = selectedTypeDropdownIndex == position,
                                onDismissRequest = { selectedTypeDropdownIndex = -1 },
                                minWidth = 40.dp,
                                modifier = Modifier.semantics {
                                    this.contentDescription = durationString
                                },
                            ) {
                                (shiftWorkTitles.values + language.additionalShiftWorkTitles).forEach { label ->
                                    AppDropdownMenuItem({ Text(label) }) {
                                        selectedTypeDropdownIndex = -1
                                        shiftWorks[position] =
                                            shiftWorks[position].copy(type = label)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.weight(30f)) {
                            TextField(
                                value = numeral.format(length),
                                readOnly = true,
                                onValueChange = { text ->
                                    selectedTypeDropdownIndex = -1
                                    val length = text.toIntOrNull() ?: 0
                                    shiftWorks[position] =
                                        shiftWorks[position].copy(length = length)
                                },
                                modifier = Modifier
                                    .onFocusChanged {
                                        if (it.hasFocus) selectedLengthDropdownIndex = position
                                        else if (selectedLengthDropdownIndex == position) {
                                            selectedLengthDropdownIndex = -1
                                        }
                                    }
                                    .focusRequester(focusRequester),
                            )
                            AppDropdownMenu(
                                expanded = selectedLengthDropdownIndex == position,
                                onDismissRequest = {
                                    focusManager.clearFocus()
                                    selectedLengthDropdownIndex = -1
                                },
                                minWidth = 40.dp,
                            ) {
                                repeat(14 + 1) { length ->
                                    AppDropdownMenuItem({ Text(numeral.format(length)) }) {
                                        focusManager.clearFocus()
                                        selectedLengthDropdownIndex = -1
                                        shiftWorks[position] =
                                            shiftWorks[position].copy(length = length)
                                    }
                                }
                            }
                        }
                        IconButton(onClick = { shiftWorks.removeAt(position) }) {
                            Icon(
                                imageVector = removeCircleOutlineIcon,
                                contentDescription = stringResource(Res.string.remove),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                }
            }
            ScrollShadow(lazyListState)
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.padding(bottom = 16.dp, start = 24.dp, end = 24.dp)) {
            TextButton(
                onClick = { shiftWorks += ShiftWorkRecord(shiftWorkKeyToString("r"), 1) },
            ) { Text(stringResource(Res.string.add)) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(Res.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
                enabled = shiftWorks.none { it.needsTitle },
                onClick = {
                    context.preferences.edit {
                        val result = shiftWorks.filter { it.length != 0 }.joinToString(",") {
                            "${it.type.replace("=", "").replace(",", "")}=${it.length}"
                        }
                        if (result.isEmpty()) remove(PREF_SHIFT_WORK_STARTING_JDN)
                        else putJdn(PREF_SHIFT_WORK_STARTING_JDN, startingDate)
                        putString(PREF_SHIFT_WORK_SETTING, result)
                        putBoolean(PREF_SHIFT_WORK_RECURS, recurs)
                    }
                    onDismissRequest()
                },
            ) { Text(stringResource(Res.string.accept)) }
        }
    }
}

internal val ShiftWorkRecord.needsTitle: Boolean get() = length != 0 && type.isBlank()

// Don't inline it, utils.shiftWorkTitles is a titles dictionary hold for legacy reasons
fun shiftWorkKeyToString(type: String): String = shiftWorkTitles[type] ?: type

// Returns whether any change has occurred which is used only in testing, the logic isn't used but
// was once supposed to by removal the remove button
@VisibleForTesting
fun trimEmptyRows(state: MutableList<ShiftWorkRecord>): Boolean {
    if (state.isNotEmpty() && state.filterIndexed { index, it ->
            (it.length == 0 && it.type.isBlank()) xor (index + 1 == state.size)
        }.isEmpty()) return false
    val newState = state.filterNot { it.length == 0 && it.type.isBlank() } + ShiftWorkRecord("", 0)
    state.clear()
    state.addAll(newState)
    return true
}
