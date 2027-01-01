package com.byagowi.persiancalendar.ui.level

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalResources
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.byagowi.persiancalendar.ui.LocalAppearance
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.angleFont
import com.byagowi.persiancalendar.ui.utils.isLandscape

@Composable
fun SharedTransitionScope.LevelScreen(
    navigateUp: () -> Unit,
    navigateToCompass: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val numeral = LocalCalendarText.current.numeral
    val isGradient = LocalAppearance.current.isGradient
    var isStopped by rememberSaveable { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    val activity = LocalActivity.current

    if (isFullscreen)
        DisposableEffect(Unit) {
            val window = activity?.window ?: return@DisposableEffect onDispose {}
            val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
            onDispose { windowInsetsController.show(WindowInsetsCompat.Type.systemBars()) }
        }

    var everWentFullscreen by remember { mutableStateOf(false) }
    if (isFullscreen) everWentFullscreen = true
    // Display metrics keep the physical axes when the device rotates.
    val metrics = LocalResources.current.displayMetrics
    LevelScreenContent(
        fullscreen = isFullscreen,
        onFullscreenChange = { isFullscreen = it },
        stopped = isStopped,
        onStoppedChange = { isStopped = it },
        dpi = if (isLandscape()) metrics.xdpi else metrics.ydpi,
        numeral = numeral,
        openCompass = navigateToCompass,
        navigationIcon = { NavigationNavigateUpIcon(navigateUp) },
        tilt = rememberLevelTilt(isStopped),
        angleFont = angleFont,
        modifier = modifier.then(if (isFullscreen) Modifier.keepScreenOn() else Modifier),
        isGradient = isGradient,
        surface = { shape, content ->
            ScreenSurface(shape = shape, disableSharedContent = everWentFullscreen) { content() }
        },
    )
}
