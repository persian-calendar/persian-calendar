package com.byagowi.persiancalendar.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
fun SettingsLayout(
    title: String,
    summary: String?,
    modifier: Modifier = Modifier,
    extraWidget: (@Composable () -> Unit)? = null,
    widget: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        val endPadding =
            16 + (if (widget != null) widgetSize + 16f else 0f) + (if (extraWidget != null) widgetSize + 8f else 0f)
        Column(
            Modifier
                .align(alignment = Alignment.CenterStart)
                .padding(top = 16.dp, bottom = 16.dp, start = 16.dp, end = endPadding.dp),
        ) {
            AnimatedContent(title, transitionSpec = appCrossfadeSpec) { state ->
                Text(state, style = MaterialTheme.typography.bodyLarge)
            }
            if (summary != null) {
                AnimatedContent(summary, transitionSpec = appCrossfadeSpec) { state ->
                    Text(
                        state,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.alpha(AppBlendAlpha),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(alignment = Alignment.CenterEnd)
                .padding(end = 16.dp)
                .size(widgetSize.dp),
            contentAlignment = Alignment.Center,
        ) { if (widget != null) widget() }
        if (extraWidget != null) Box(
            Modifier
                .align(alignment = Alignment.CenterEnd)
                .padding(end = (widgetSize + 16 + 8f).dp)
                .size(widgetSize.dp),
            contentAlignment = Alignment.Center,
        ) { extraWidget() }
    }
}
