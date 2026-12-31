package com.byagowi.persiancalendar.ui.level

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.centimeter
import com.byagowi.persiancalendar.shared.generated.resources.compass
import com.byagowi.persiancalendar.shared.generated.resources.full_screen
import com.byagowi.persiancalendar.shared.generated.resources.inch
import com.byagowi.persiancalendar.ui.common.AppBottomAppBar
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.icons.material.filled.exploreIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.fullscreenIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.syncAltIcon
import org.jetbrains.compose.resources.stringResource

@Composable
fun LevelActions(flipped: Boolean, onFlip: () -> Unit, onFullscreen: () -> Unit) {
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    )
    AppIconButton(
        icon = syncAltIcon,
        title = stringResource(Res.string.centimeter) + " / " + stringResource(Res.string.inch),
        modifier = Modifier.rotate(rotation),
        onClick = onFlip,
    )
    AppIconButton(fullscreenIcon, stringResource(Res.string.full_screen), onClick = onFullscreen)
}

@Composable
fun LevelContent(
    flipped: Boolean,
    fullscreen: Boolean,
    dpi: Float,
    numeral: Numeral,
    topPadding: Dp,
    openCompass: () -> Unit,
    angles: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    compassModifier: Modifier = Modifier,
    stop: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        Crossfade(flipped) { swapped ->
            RulerView(
                dpi, numeral, swapped, fullscreen,
                Modifier.fillMaxSize().then(
                    if (fullscreen) Modifier.safeDrawingPadding() else Modifier.padding(top = topPadding),
                ),
            )
        }
        AppBottomAppBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            hideContainer = fullscreen,
            overlay = angles,
        ) {
            Crossfade(fullscreen) {
                if (!it) AppIconButton(
                    icon = exploreIcon,
                    title = stringResource(Res.string.compass),
                    modifier = compassModifier,
                    onClick = openCompass,
                )
            }
            Spacer(Modifier.weight(1f))
            stop()
        }
    }
}
