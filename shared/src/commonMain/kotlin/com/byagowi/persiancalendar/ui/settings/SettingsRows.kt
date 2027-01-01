package com.byagowi.persiancalendar.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import com.byagowi.persiancalendar.ui.utils.SettingsItemHeight
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

const val widgetSize = 52f

@Composable
fun SettingsSectionLayout(
    title: StringResource,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val dividerColor by animateColor(MaterialTheme.colorScheme.outlineVariant)
            HorizontalDivider(color = dividerColor, modifier = Modifier.weight(1f))
            AnimatedContent(
                targetState = stringResource(title),
                contentAlignment = Alignment.Center,
                transitionSpec = appCrossfadeSpec,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) { state ->
                Text(
                    state,
                    style = MaterialTheme.typography.bodyMedium,
                    color = animateColor(MaterialTheme.colorScheme.primary).value,
                )
            }
            HorizontalDivider(color = dividerColor, modifier = Modifier.weight(1f))
        }
        AnimatedVisibility(visible = subtitle != null) {
            Text(
                subtitle.orEmpty(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.alpha(AppBlendAlpha),
            )
        }
    }
}

@Composable
fun SettingsGroup(content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 12.dp).clip(MaterialTheme.shapes.large)) { content() }
}

@Composable
fun SettingsLayout(
    title: String,
    summary: String?,
    modifier: Modifier = Modifier,
    extraWidget: (@Composable () -> Unit)? = null,
    widget: (@Composable () -> Unit)? = null,
) {
    SegmentedListItem(
        modifier = Modifier.padding(vertical = 1.dp).then(modifier),
        shapes = ListItemDefaults.shapes(shape = MaterialTheme.shapes.extraSmall),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        supportingContent =
            summary?.let {
                {
                    AnimatedContent(it, transitionSpec = appCrossfadeSpec) { state ->
                        Text(state, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.alpha(AppBlendAlpha))
                    }
                }
            },
        trailingContent =
            if (extraWidget == null) {
                widget
            } else {
                {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        extraWidget()
                        widget?.invoke()
                    }
                }
            },
    ) {
        AnimatedContent(title, transitionSpec = appCrossfadeSpec) { state ->
            Text(state, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun SettingsChoiceRow(
    title: String,
    checked: Boolean,
    multiple: Boolean,
    onSelect: () -> Unit,
) {
    val action =
        if (multiple)
            Modifier.toggleable(checked, role = Role.Checkbox) { onSelect() }
        else
            Modifier.selectable(checked, role = Role.RadioButton, onClick = onSelect)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = SettingsItemHeight.dp)
                .then(action)
                .padding(horizontal = SettingsHorizontalPaddingItem.dp),
    ) {
        if (multiple)
            Checkbox(checked, onCheckedChange = null)
        else
            RadioButton(checked, onClick = null)
        Spacer(Modifier.width(SettingsHorizontalPaddingItem.dp))
        Text(title)
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    summary: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    colors: SwitchColors = SwitchDefaults.colors(),
    content: (@Composable () -> Unit)? = null,
) {
    SettingsLayout(
        title, summary, modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange),
        extraWidget = content,
    ) { Switch(checked, onCheckedChange = null, colors = colors) }
}
