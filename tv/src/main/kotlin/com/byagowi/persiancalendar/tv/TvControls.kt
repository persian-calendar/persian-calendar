package com.byagowi.persiancalendar.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.currentCompositeKeyHashCode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.byagowi.persiancalendar.shared.R as SharedR

// A screen leaves composition when the user selects another rail destination.
internal val LocalTvFocus = staticCompositionLocalOf<MutableState<Long?>?> { null }

@Composable
internal fun Modifier.saveTvFocus(): Modifier {
    val last = LocalTvFocus.current ?: return this
    val key = currentCompositeKeyHashCode
    val target = remember { if (last.value == key) FocusRequester() else null }
    if (target != null) LaunchedEffect(target) { target.requestFocus() }
    val tracked = onFocusChanged { if (it.isFocused) last.value = key }
    return if (target == null) tracked else tracked.focusRequester(target)
}

@Composable
internal fun TvTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun TvText(text: String, modifier: Modifier = Modifier, muted: Boolean = false) {
    Text(
        text, modifier, fontSize = 16.sp, lineHeight = 23.sp,
        color = if (muted) LocalContentColor.current.copy(alpha = .76f) else LocalContentColor.current,
    )
}

@Composable
internal fun TvAction(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        modifier = modifier.saveTvFocus().heightIn(min = 40.dp).semantics { this.selected = selected },
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border =
            ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(2.dp, colors.onSurface), shape = shape),
            ),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = if (selected) colors.primaryContainer else colors.onSurface.copy(alpha = .09f),
                contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
                focusedContainerColor = colors.primary,
                focusedContentColor = colors.onPrimary,
            ),
    ) {
        if (icon != null)
            Icon(
                icon, contentDescription = text, modifier = Modifier.align(Alignment.Center).padding(8.dp),
            )
        else
            Text(
                text,
                Modifier.align(Alignment.Center).padding(horizontal = 12.dp, vertical = 7.dp),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
    }
}

@Composable
internal fun TvHeader(title: String, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TvTitle(title, Modifier.weight(1f))
        actions()
    }
}

@Composable
internal fun TvListItem(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    checked: Boolean? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier =
            modifier.fillMaxWidth().saveTvFocus().semantics {
                if (checked != null) toggleableState = ToggleableState(checked)
            },
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent, contentColor = colors.onSurface,
                focusedContainerColor = colors.primary, focusedContentColor = colors.onPrimary,
            ),
    ) {
        Row(
            Modifier.heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                TvText(title)
                if (summary != null) TvText(summary, muted = true)
            }
            if (checked != null)
                Switch(
                    checked, onCheckedChange = null,
                    colors =
                        SwitchDefaults.colors(
                            checkedTrackColor = colors.primaryContainer, checkedThumbColor = colors.onPrimaryContainer,
                        ),
                )
        }
    }
}

@Composable
internal fun TvPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
internal fun TvInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf(false) }
    val button = remember { FocusRequester() }
    val field = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun finish() {
        keyboard?.hide()
        editing = false
        button.requestFocus()
    }
    BackHandler(enabled = editing) { finish() }
    Surface(
        onClick = { editing = true },
        modifier = modifier.saveTvFocus().focusRequester(button).onFocusChanged { if (!it.hasFocus) editing = false },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .12f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                focusedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                focusedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.01f),
        border =
            ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary)),
            ),
    ) {
        if (editing) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                label = { androidx.compose.material3.Text(label) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { finish() }),
                modifier =
                    Modifier.fillMaxWidth().focusRequester(field).onPreviewKeyEvent {
                        if (it.key != Key.Back && it.key != Key.Escape) return@onPreviewKeyEvent false
                        if (it.type == KeyEventType.KeyUp) finish()
                        true
                    },
            )
            LaunchedEffect(Unit) {
                field.requestFocus()
                keyboard?.show()
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp)) {
                TvText(label, muted = value.isNotBlank())
                if (value.isNotBlank()) Text(value, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun TvDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        val focus = remember { FocusRequester() }
        TvPanel(Modifier.padding(24.dp).widthIn(max = 600.dp).fillMaxWidth()) {
            TvTitle(title)
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .focusGroup()
                    .verticalScroll(rememberScrollState())
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CompositionLocalProvider(LocalTvFocus provides null) {
                    content()
                    TvAction(stringResource(SharedR.string.close), onClick = onDismiss)
                }
            }
        }
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}
