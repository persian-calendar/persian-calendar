package com.byagowi.persiancalendar.ui.converter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.return_to_today
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.AppModesDropDown
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.backspaceIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.doneIcon
import com.byagowi.persiancalendar.ui.theme.animateColor
import org.jetbrains.compose.resources.stringResource

@Composable
fun ConverterModePicker(
    mode: ConverterScreenMode,
    onModeChange: (ConverterScreenMode) -> Unit,
    onHapticFeedback: () -> Unit = {},
) {
    AppModesDropDown(
        value = mode,
        onValueChange = onModeChange,
        onHapticFeedback = onHapticFeedback,
        items = ConverterScreenMode.entries.associateWith { stringResource(it.titleRes) },
    )
}

@Composable
fun RowScope.ConverterActions(
    mode: ConverterScreenMode,
    resetVisible: Boolean,
    onReset: () -> Unit,
    pendingConfirms: List<() -> Unit>,
    canShare: Boolean,
    content: @Composable () -> Unit,
) {
    val editing = pendingConfirms.isNotEmpty()
    if (mode.backspaceReset)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            AnimatedVisibility(resetVisible) {
                AppIconButton(backspaceIcon, stringResource(Res.string.return_to_today), onClick = onReset)
            }
        }
    else
        TodayActionButton(visible = resetVisible && !editing, onClick = onReset)
    AnimatedVisibility(editing) {
        AppIconButton(doneIcon, stringResource(Res.string.accept)) {
            // Losing focus removes the handler from the live list.
            pendingConfirms.toList().forEach { it() }
        }
    }
    AnimatedVisibility(!editing && canShare) { content() }
}

@Composable
fun ConverterContent(
    mode: ConverterScreenMode,
    landscape: Boolean,
    loadInput: () -> String,
    saveInput: (String) -> Unit,
    onShareActionChange: ((ShareFacilitator) -> Unit) -> Unit,
    onResetActionChange: (() -> Unit) -> Unit,
    onResetButtonVisibilityChange: (Boolean) -> Unit,
    onCapacityChange: (Boolean) -> Unit,
    timeZones: @Composable (active: Boolean) -> Unit,
    dates: @Composable (active: Boolean) -> Unit,
    bottomInset: Dp = 0.dp,
) {
    val scroll = rememberScrollState()
    BoxWithConstraints {
        val top = 24.dp
        val bottom = bottomInset.coerceAtLeast(24.dp)
        val availableHeight = maxHeight - top - bottom
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scroll)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            Spacer(Modifier.height(top))
            val zones = mode == ConverterScreenMode.TIME_ZONES
            AnimatedVisibility(zones) { timeZones(zones) }
            val calendar = mode == ConverterScreenMode.CONVERTER || mode == ConverterScreenMode.DISTANCE
            AnimatedVisibility(calendar) { dates(calendar) }
            val calculator = mode == ConverterScreenMode.CALCULATOR
            AnimatedVisibility(calculator) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Calculator(
                        landscape = landscape,
                        initialInput = remember { loadInput() },
                        saveInput = saveInput,
                        onShareActionChange = { if (calculator) onShareActionChange(it) },
                        onResetActionChange = { if (calculator) onResetActionChange(it) },
                        onResetButtonVisibilityChange = { if (calculator) onResetButtonVisibilityChange(it) },
                    )
                }
            }
            val qr = mode == ConverterScreenMode.QR_CODE
            AnimatedVisibility(qr) {
                val direction = LocalLayoutDirection.current
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    QrCode(
                        landscape = landscape,
                        originalLayoutDirection = direction,
                        maxHorizontalHeight = availableHeight.coerceAtLeast(96.dp),
                        onCapacityChange = { if (qr) onCapacityChange(it) },
                        onShareActionChange = { if (qr) onShareActionChange(it) },
                        onResetActionChange = { if (qr) onResetActionChange(it) },
                        onResetButtonVisibilityChange = { if (qr) onResetButtonVisibilityChange(it) },
                    )
                }
            }
            Spacer(Modifier.height(bottom))
        }
        ScrollShadow(scroll)
    }
}

@Composable
fun ConverterPanes(
    landscape: Boolean,
    distance: Boolean,
    isGradient: Boolean,
    toggleExpanded: () -> Unit,
    controls: @Composable () -> Unit,
    overview: @Composable (Modifier) -> Unit,
    distancePicker: @Composable () -> Unit,
) {
    if (landscape) {
        Row {
            Column(Modifier.weight(1f)) {
                controls()
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                AnimatedVisibility(
                    visible = !distance,
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.extraLarge)
                            .clickable { toggleExpanded() }
                            .padding(bottom = 12.dp),
                ) { overview(Modifier) }
                AnimatedVisibility(visible = distance) {
                    distancePicker()
                }
            }
        }
    } else {
        controls()
        AnimatedVisibility(visible = !distance) {
            val cardColors = CardDefaults.cardColors()
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                elevation = CardDefaults.cardElevation(if (isGradient) 8.dp else 0.dp),
                onClick = { toggleExpanded() },
                modifier = Modifier.padding(top = 16.dp),
                colors =
                    cardColors.copy(
                        containerColor = animateColor(cardColors.containerColor).value,
                        contentColor = animateColor(cardColors.contentColor).value,
                        disabledContainerColor = animateColor(cardColors.disabledContainerColor).value,
                        disabledContentColor = animateColor(cardColors.disabledContentColor).value,
                    ),
            ) { overview(Modifier.padding(top = 8.dp, bottom = 12.dp)) }
        }
        AnimatedVisibility(visible = distance) {
            distancePicker()
        }
    }
}
