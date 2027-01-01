package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.days_distance
import com.byagowi.persiancalendar.shared.generated.resources.return_to_today
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.today
import com.byagowi.persiancalendar.ui.icons.material.filled.doneIcon
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalendarDateDialog(
    initialJdn: Jdn,
    onDismissRequest: () -> Unit,
    today: Jdn,
    mainCalendar: Calendar,
    calendars: List<Calendar>,
    numeral: Numeral,
    isGradient: Boolean,
    distance: @Composable (Jdn, Calendar) -> String,
    wheels: @Composable (Calendar, Jdn, SnapshotStateList<() -> Unit>, (Jdn) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    onCalendarChange: () -> Unit = {},
    onSuccess: (jdn: Jdn) -> Unit,
) {
    var jdn by rememberSaveable { mutableStateOf(initialJdn) }
    val pendingConfirms = remember { mutableStateListOf<() -> Unit>() }
    AppDialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        confirmButton = {
            Row {
                val title = stringResource(Res.string.accept)
                val anyPendingConfirm = pendingConfirms.isNotEmpty()
                AnimatedVisibility(anyPendingConfirm) {
                    AppIconButton(doneIcon, title) { pendingConfirms.forEach { it() } }
                }
                AnimatedVisibility(!anyPendingConfirm) {
                    TextButton(
                        onClick = {
                            onDismissRequest()
                            onSuccess(jdn)
                        },
                    ) {
                        val description = stringResource(Res.string.select_date)
                        Text(
                            title,
                            modifier =
                                Modifier.semantics {
                                    this.contentDescription = description
                                },
                        )
                    }
                }
            }
        },
        neutralButton = {
            AnimatedVisibility(visible = jdn != today, enter = fadeIn(), exit = fadeOut()) {
                TextButton(onClick = { jdn = today }) {
                    val description = stringResource(Res.string.return_to_today)
                    Text(
                        stringResource(Res.string.today),
                        modifier = Modifier.semantics { this.contentDescription = description },
                    )
                }
            }
        },
    ) {
        var calendar by rememberSaveable { mutableStateOf(mainCalendar) }
        CalendarPickerContent(
            isGradient = isGradient,
            modifier = Modifier.padding(top = 24.dp, bottom = 16.dp, start = 24.dp, end = 24.dp),
            items = calendars,
            backgroundColor = AlertDialogDefaults.containerColor,
            value = calendar,
            betterToUseShortCalendarName = true,
        ) {
            calendar = it
            onCalendarChange()
        }

        wheels(calendar, jdn, pendingConfirms) { jdn = it }
        var showNumberEdit by remember { mutableStateOf(false) }
        Crossfade(targetState = showNumberEdit) { isInNumberEdit ->
            if (isInNumberEdit)
                NumberEdit(
                    numeral = numeral,
                    dismissNumberEdit = { showNumberEdit = false },
                    initialValue = jdn - today,
                    isValid = { it in -99_999..99_999 },
                    modifier = Modifier.fillMaxWidth(),
                    pendingConfirms = pendingConfirms,
                ) { jdn = today + it }
            else
                AnimatedVisibility(jdn != today) {
                    AnimatedContent(
                        targetState = stringResource(Res.string.days_distance) + distance(jdn, calendar),
                        transitionSpec = {
                            slideIntoContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Up,
                                animationSpec = tween(500),
                            ) togetherWith
                                slideOutOfContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Up,
                                    animationSpec = tween(500),
                                )
                        },
                    ) { state ->
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        indication = null,
                                        interactionSource = null,
                                        onClickLabel = stringResource(Res.string.days_distance),
                                    ) { showNumberEdit = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            SelectionContainer {
                                Text(
                                    text = state,
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
        }
    }
}
