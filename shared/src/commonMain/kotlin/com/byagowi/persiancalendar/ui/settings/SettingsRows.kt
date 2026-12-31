package com.byagowi.persiancalendar.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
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
        supportingContent = summary?.let {
            {
                AnimatedContent(it, transitionSpec = appCrossfadeSpec) { state ->
                    Text(state, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.alpha(AppBlendAlpha))
                }
            }
        },
        trailingContent = if (extraWidget == null) widget else {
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
