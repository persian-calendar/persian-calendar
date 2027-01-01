package com.byagowi.persiancalendar.ui.level

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_COMPASS
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_LEVEL
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_STOP
import com.byagowi.persiancalendar.global.isGradient
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.ui.common.AngleDisplay
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.utils.appBoundsTransform
import com.byagowi.persiancalendar.ui.utils.isLandscape
import kotlin.math.roundToInt

@Composable
fun SharedTransitionScope.LevelScreen(
    navigateUp: () -> Unit,
    navigateToCompass: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isStopped by rememberSaveable { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    val activity = LocalActivity.current

    if (isFullscreen) DisposableEffect(Unit) {
        val window = activity?.window ?: return@DisposableEffect onDispose {}
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { windowInsetsController.show(WindowInsetsCompat.Type.systemBars()) }
    }

    val angleToShow1 = remember { mutableFloatStateOf(0f) }
    val angleToShow2 = remember { mutableFloatStateOf(0f) }
    var showTwoAngles by remember { mutableStateOf(false) }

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
        showTwoAngles = showTwoAngles,
        angles = { Angles(it, angleToShow1, angleToShow2) },
        modifier = modifier.then(if (isFullscreen) Modifier.keepScreenOn() else Modifier),
        isGradient = isGradient,
        compassModifier = Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = SHARED_CONTENT_KEY_COMPASS),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            boundsTransform = appBoundsTransform,
        ),
        stopModifier = Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(key = SHARED_CONTENT_KEY_STOP),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            boundsTransform = appBoundsTransform,
        ),
        bubbleModifier = Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = SHARED_CONTENT_KEY_LEVEL),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            boundsTransform = appBoundsTransform,
        ),
        surface = { shape, content ->
            ScreenSurface(shape = shape, disableSharedContent = everWentFullscreen) { content() }
        },
    ) { Level(isStopped, angleToShow1, angleToShow2) { showTwoAngles = it } }
}

@Composable
private fun Angles(
    showTwoAngles: Boolean,
    angleToShow1: MutableFloatState,
    angleToShow2: MutableFloatState,
) {
    val context = LocalContext.current
    val angleDisplay = remember { AngleDisplay(context) }
    Canvas(Modifier.fillMaxSize()) {
        val canvas = this.drawContext.canvas.nativeCanvas
        angleDisplay.updatePlacement(center.x.roundToInt(), center.y.roundToInt())
        if (!showTwoAngles) angleDisplay.draw(canvas, angleToShow1.floatValue)
        else angleDisplay.draw(canvas, angleToShow1.floatValue, angleToShow2.floatValue)
    }
}
