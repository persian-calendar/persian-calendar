package com.byagowi.persiancalendar.ui.level

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_COMPASS
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_LEVEL
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_STOP
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.centimeter
import com.byagowi.persiancalendar.shared.generated.resources.compass
import com.byagowi.persiancalendar.shared.generated.resources.exit_full_screen
import com.byagowi.persiancalendar.shared.generated.resources.full_screen
import com.byagowi.persiancalendar.shared.generated.resources.inch
import com.byagowi.persiancalendar.shared.generated.resources.level
import com.byagowi.persiancalendar.ui.common.AppBottomAppBar
import com.byagowi.persiancalendar.ui.common.AppFloatingActionButton
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.StopButton
import com.byagowi.persiancalendar.ui.common.screenBounds
import com.byagowi.persiancalendar.ui.common.screenElement
import com.byagowi.persiancalendar.ui.icons.material.filled.exploreIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.fullscreenExitIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.fullscreenIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.syncAltIcon
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

@Composable
fun LevelScreenContent(
    fullscreen: Boolean,
    onFullscreenChange: (Boolean) -> Unit,
    stopped: Boolean,
    onStoppedChange: (Boolean) -> Unit,
    dpi: Float,
    numeral: Numeral,
    openCompass: () -> Unit,
    navigationIcon: @Composable () -> Unit,
    tilt: LevelTilt,
    angleFont: FontFamily,
    modifier: Modifier = Modifier,
    isGradient: Boolean = true,
    surface: @Composable (CornerBasedShape, @Composable () -> Unit) -> Unit = { shape, content ->
        Surface(shape = shape, content = content)
    },
    sensorStatus: (@Composable () -> Unit)? = null,
) {
    var flipped by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        AnimatedVisibility(visible = !fullscreen) {
            AppTopBar(
                title = { Text(stringResource(Res.string.level)) },
                navigationIcon = navigationIcon,
                actions = { LevelActions(flipped, { flipped = !flipped }, { onFullscreenChange(true) }) },
            )
        }
        val top by animateDpAsState(
            targetValue = if (fullscreen) 0.dp else 28.dp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        )
        val shape =
            MaterialTheme.shapes.large.copy(
                topStart = CornerSize(top), topEnd = CornerSize(top),
                bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize,
            )
        surface(shape) {
            LevelContent(
                flipped, fullscreen, dpi, numeral, top, openCompass,
                angles = {
                    if (sensorStatus != null)
                        sensorStatus()
                    else
                        Crossfade(tilt.second != null) { two ->
                            if (two == (tilt.second != null)) LevelAngles(tilt, angleFont)
                        }
                },
            ) {
                Box(Modifier.screenElement(SHARED_CONTENT_KEY_STOP)) { StopButton(stopped, isGradient = isGradient, onIsStoppedChange = onStoppedChange) }
            }
        }
    }
    Box(Modifier.padding(horizontal = 52.dp, vertical = 58.dp).screenBounds(SHARED_CONTENT_KEY_LEVEL)) { LevelBubble(tilt) }
    Box(Modifier.fillMaxSize()) {
        ShrinkingFloatingActionButton(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 72.dp),
            isVisible = fullscreen,
            action = { onFullscreenChange(false) },
            isGradient = isGradient,
        )
    }
}

@Composable
private fun LevelActions(flipped: Boolean, onFlip: () -> Unit, onFullscreen: () -> Unit) {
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
private fun LevelContent(
    flipped: Boolean,
    fullscreen: Boolean,
    dpi: Float,
    numeral: Numeral,
    topPadding: Dp,
    openCompass: () -> Unit,
    angles: @Composable () -> Unit,
    modifier: Modifier = Modifier,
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
                if (!it)
                    AppIconButton(
                        icon = exploreIcon,
                        title = stringResource(Res.string.compass),
                        modifier = Modifier.screenBounds(SHARED_CONTENT_KEY_COMPASS),
                        onClick = openCompass,
                    )
            }
            Spacer(Modifier.weight(1f))
            stop()
        }
    }
}

@Composable
private fun ShrinkingFloatingActionButton(
    isVisible: Boolean,
    action: () -> Unit,
    isGradient: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier,
        enter = scaleIn(),
        exit = scaleOut(),
    ) {
        AppFloatingActionButton(onClick = action, isGradient = isGradient) {
            var showLabel by rememberSaveable { mutableStateOf(true) }
            Row(
                Modifier.padding(horizontal = if (showLabel) 16.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val title = stringResource(Res.string.exit_full_screen)
                Icon(fullscreenExitIcon, contentDescription = title)
                LaunchedEffect(Unit) {
                    // Matches https://github.com/aosp-mirror/platform_frameworks_base/blob/1dcde70/services/core/java/com/android/server/notification/NotificationManagerService.java#L382
                    delay(3.5.seconds)
                    showLabel = false
                }
                AnimatedVisibility(showLabel) { Text(title) }
            }
        }
    }
}
