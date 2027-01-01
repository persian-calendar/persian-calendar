package com.byagowi.persiancalendar.ui.map

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_TIME_BAR
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.today
import com.byagowi.persiancalendar.ui.common.screenElement
import com.byagowi.persiancalendar.ui.map.MapType
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import org.jetbrains.compose.resources.stringResource

@Composable
fun MapLayerOptions(selected: MapType? = null, select: (MapType) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        val options = if (selected == null) MapType.entries.drop(1) else MapType.entries
        options.forEach { type ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { select(type) }
                    .padding(vertical = 16.dp, horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selected != null) RadioButton(type == selected, null, Modifier.padding(end = 12.dp))
                Text(stringResource(type.title))
            }
        }
    }
}

@Composable
fun MapTimeBar(
    formattedTime: String,
    onPickDate: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    arrow: @Composable (Boolean) -> Unit,
) {
    AnimatedVisibility(
        visible = formattedTime.isNotEmpty(),
        modifier = modifier,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .padding(vertical = 16.dp, horizontal = 4.dp)
                    .height(46.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(.75f), CircleShape)
                    .fillMaxWidth(),
        ) {
            arrow(true)
            AnimatedContent(
                modifier = Modifier.weight(1f, fill = false),
                targetState = formattedTime,
                transitionSpec = appCrossfadeSpec,
            ) { state ->
                Text(
                    text = state,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = onPickDate,
                                onClickLabel = stringResource(Res.string.select_date),
                                onLongClick = onReset,
                                onLongClickLabel = stringResource(Res.string.today),
                            ).screenElement(SHARED_CONTENT_KEY_TIME_BAR),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            arrow(false)
        }
    }
}
