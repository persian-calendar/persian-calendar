package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.settings
import com.byagowi.persiancalendar.shared.generated.resources.view_source
import com.byagowi.persiancalendar.ui.icons.material.filled.openInBrowserIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.openInNewIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.settingsIcon
import com.byagowi.persiancalendar.ui.icons.wikipediaIcon
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun EventSourcePopup(
    source: EventSource?,
    holiday: Boolean,
    personal: Boolean,
    shape: Shape,
    tooltipState: TooltipState,
    originalLayoutDirection: LayoutDirection,
    title: String,
    text: String,
    openSource: (() -> Unit)?,
    wikipedia: String? = null,
    openSettings: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        state = tooltipState,
        enableUserInput = false,
        tooltip = {
            val uri = LocalUriHandler.current
            RichTooltip(
                modifier =
                    Modifier.clickable(
                        onClickLabel = stringResource(Res.string.close),
                        indication = null,
                        interactionSource = null,
                    ) { tooltipState.dismiss() },
                maxWidth = 240.dp,
                tonalElevation = 12.dp,
                action =
                    if (openSource == null && wikipedia == null)
                        null
                    else
                        ({
                            CompositionLocalProvider(LocalLayoutDirection provides originalLayoutDirection) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Row {
                                        val count = if (openSource != null && wikipedia != null) 2 else 1
                                        if (openSource != null)
                                            FilledTonalButton(
                                                onClick = openSource,
                                                shape = SegmentedButtonDefaults.itemShape(0, count),
                                            ) {
                                                Text(stringResource(Res.string.view_source))
                                                Icon(
                                                    if (personal) openInNewIcon else openInBrowserIcon,
                                                    contentDescription = null,
                                                    modifier = Modifier.padding(start = 8.dp),
                                                )
                                            }
                                        if (count == 2) Spacer(Modifier.width(2.dp))
                                        if (wikipedia != null)
                                            FilledTonalButton(
                                                onClick = { uri.openUri(wikipedia) },
                                                shape = SegmentedButtonDefaults.itemShape(count - 1, count),
                                            ) {
                                                Icon(wikipediaIcon, "Wikipedia", Modifier.requiredSize(24.dp))
                                            }
                                    }
                                }
                            }
                        }),
                title = {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides
                            if (source == EventSource.AncientIran) {
                                LocalLayoutDirection.current
                            } else {
                                originalLayoutDirection
                            },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(title, modifier = Modifier.padding(start = 4.dp).weight(1f))
                            FilledIconButton(
                                modifier = Modifier.padding(top = 8.dp, start = 4.dp, bottom = 8.dp),
                                onClick = {
                                    tooltipState.dismiss()
                                    openSettings()
                                },
                            ) { Icon(settingsIcon, stringResource(Res.string.settings)) }
                        }
                    }
                },
                caretShape = TooltipDefaults.caretShape(),
            ) {
                Text(text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        },
    ) {
        CalendarEventSource(
            source, holiday, personal, shape,
            Modifier.clickable(onClickLabel = stringResource(Res.string.view_source)) {
                scope.launch { if (tooltipState.isVisible) tooltipState.dismiss() else tooltipState.show() }
            },
        )
    }
}
