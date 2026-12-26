package com.byagowi.persiancalendar.ui.converter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.ui.theme.animateColor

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
    if (landscape) Row {
        Column(Modifier.weight(1f)) {
            controls()
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            AnimatedVisibility(
                visible = !distance,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraLarge)
                    .clickable { toggleExpanded() }
                    .padding(bottom = 12.dp),
            ) { overview(Modifier) }
            AnimatedVisibility(visible = distance) {
                distancePicker()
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
                colors = cardColors.copy(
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
