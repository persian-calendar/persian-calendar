package com.byagowi.persiancalendar.ui.settings.interfacecalendar.calendarsorder

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.calendars_priority
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.move_down
import com.byagowi.persiancalendar.shared.generated.resources.move_up
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.icons.material.rounded.dragHandleRoundedIcon
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import com.byagowi.persiancalendar.ui.utils.SettingsItemHeight
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalendarOrderDialog(
    initial: List<Calendar>,
    available: List<Calendar>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    onTick: () -> Unit = {},
    onStart: () -> Unit = {},
    onStop: () -> Unit = {},
    rotate: ((Float) -> Unit)? = null,
    save: (List<Calendar>) -> Unit,
) {
    val moveUp = stringResource(Res.string.move_up)
    val moveDown = stringResource(Res.string.move_down)
    val enabledCalendars = rememberSaveable { initial.toMutableStateList() }
    val calendars =
        rememberSaveable {
            (initial.filter { it in available } + (available - initial.toSet())).toMutableStateList()
        }
    val coroutineScope = rememberCoroutineScope()
    var isInRotation by rememberSaveable { mutableStateOf(false) }
    if (isInRotation) return
    AppDialog(
        title = { Text(stringResource(Res.string.calendars_priority)) },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
        confirmButton = {
            TextButton(
                enabled = rotate != null || calendars.any { it in enabledCalendars },
                onClick = {
                    val result = calendars.filter { it in enabledCalendars }
                    if (result.isEmpty() && rotate != null) {
                        coroutineScope.launch {
                            isInRotation = true
                            val [from, to] = listOf(0f to 360f, 360f to 0f).random()
                            val animation =
                                runCatching {
                                    animate(from, to, animationSpec = tween(3_000)) { value, _ -> rotate(value) }
                                }
                            rotate(0f)
                            animation.getOrThrow()
                            onDismissRequest()
                        }
                    } else if (result.isNotEmpty()) {
                        save(result)
                        onDismissRequest()
                    }
                },
            ) { Text(stringResource(Res.string.accept)) }
        },
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        var dragStarted by remember { mutableStateOf(false) }

        fun onSettle(fromIndex: Int, toIndex: Int): Unit =
            calendars.add(toIndex, element = calendars.removeAt(fromIndex))
        ReorderableColumn(
            modifier = Modifier.fillMaxSize(),
            items = calendars,
            onSettle = ::onSettle,
            onMove = {
                onTick()
            },
        ) { i, calendar, isDragging ->
            key(calendar) {
                val blur by animateDpAsState(targetValue = if (dragStarted) 2.dp else 0.dp)
                val interactionSource = remember(key1 = calendar) { MutableInteractionSource() }
                val checked = calendar in enabledCalendars
                Row(
                    modifier =
                        Modifier
                            .blur(if (dragStarted && !isDragging) blur else 0.dp)
                            .toggleable(
                                value = checked,
                                interactionSource = interactionSource,
                                indication = ripple(),
                                role = Role.Checkbox,
                            ) { if (it) enabledCalendars += calendar else enabledCalendars -= calendar }
                            .semantics {
                                customActions =
                                    listOfNotNull(
                                        CustomAccessibilityAction(moveUp) {
                                            onSettle(i, i - 1)
                                            true
                                        }.takeIf { i > 0 },
                                        CustomAccessibilityAction(moveDown) {
                                            onSettle(i, i + 1)
                                            true
                                        }.takeIf { i < calendars.size - 1 },
                                    )
                            }.draggableHandle(
                                interactionSource = interactionSource,
                                onDragStarted = {
                                    dragStarted = true
                                    onStart()
                                },
                                onDragStopped = {
                                    dragStarted = false
                                    onStop()
                                },
                            ).defaultMinSize(minHeight = SettingsItemHeight.dp)
                            .padding(horizontal = SettingsHorizontalPaddingItem.dp)
                            .fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Spacer(Modifier.width(SettingsHorizontalPaddingItem.dp))
                    Text(stringResource(calendar.title))
                    Spacer(Modifier.weight(1f))
                    Icon(dragHandleRoundedIcon, contentDescription = null)
                }
            }
        }
    }
}
