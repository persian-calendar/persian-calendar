package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import kotlin.math.max

@Composable
fun AstronomyLayout(
    landscape: Boolean,
    bottomPadding: Dp,
    details: @Composable (Modifier) -> Unit,
    chart: @Composable (Modifier) -> Unit,
    slider: @Composable () -> Unit,
) {
    if (landscape)
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            val maxHeight = this.maxHeight
            val maxWidth = this.maxWidth
            Row(Modifier.fillMaxWidth()) {
                Column(
                    Modifier
                        .width((maxWidth / 2).coerceAtMost(480.dp))
                        .fillMaxHeight()
                        .padding(
                            top = 24.dp,
                            start = 24.dp,
                            bottom = bottomPadding + 16.dp,
                        ),
                ) {
                    Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) { details(Modifier) }
                    slider()
                }
                chart(
                    Modifier
                        .weight(1f)
                        .padding(top = 16.dp, bottom = bottomPadding + 16.dp)
                        .height(maxHeight - bottomPadding),
                )
            }
        }
    else
        Column(Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                val maxHeight = this.maxHeight
                val maxWidth = this.maxWidth
                var needsScroll by remember { mutableStateOf(false) }
                // Puts content in middle of available space after the measured header
                Layout(
                    modifier = if (needsScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier,
                    content = {
                        details(
                            Modifier.padding(
                                start = 24.dp,
                                end = 24.dp,
                                top = 24.dp,
                            ),
                        )
                        chart(
                            Modifier
                                .fillMaxWidth()
                                .height((maxWidth - 120.dp).coerceAtLeast(168.dp)),
                        )
                    },
                ) { [header, content], constraints ->
                    val placeableHeader = header.measure(constraints)
                    val placeableContent = content.measure(constraints)
                    layout(
                        width = constraints.maxWidth,
                        height =
                            max(
                                placeableHeader.height + placeableContent.height,
                                maxHeight.roundToPx(),
                            ),
                    ) {
                        // Put the header at top
                        placeableHeader.placeRelative(0, 0)

                        val availableHeight = maxHeight.roundToPx() - placeableHeader.height
                        val space = availableHeight / 2 - placeableContent.height / 2
                        needsScroll = space <= 0
                        placeableContent.placeRelative(
                            0, placeableHeader.height + space.coerceAtLeast(0),
                        )
                    }
                }
            }
            slider()
            Spacer(Modifier.height(16.dp + bottomPadding))
        }
}
