package com.byagowi.persiancalendar.ui.level

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.level
import com.byagowi.persiancalendar.ui.utils.SensorEventAnnouncer
import com.byagowi.persiancalendar.ui.utils.performHapticFeedbackVirtualKey
import org.jetbrains.compose.resources.stringResource

@Composable
fun Level(
    isStopped: Boolean,
    angleToShow1: MutableFloatState,
    angleToShow2: MutableFloatState,
    modifier: Modifier = Modifier,
    setShowTwoAngles: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var updateToken by remember { mutableLongStateOf(0) }
    val resources = LocalResources.current
    val levelView = remember {
        LevelView(resources, angleToShow1, angleToShow2, setShowTwoAngles) { ++updateToken }
    }
    val orientationProvider = remember {
        OrientationProvider(
            context,
            invalidate = { ++updateToken },
        ) { newOrientation, newPitch, newRoll, newBalance ->
            levelView.setOrientation(newOrientation, newPitch, newRoll, newBalance)
        }
    }
    val density = LocalDensity.current
    val levelString by rememberUpdatedState(stringResource(Res.string.level))
    val announcer = remember {
        object : SensorEventAnnouncer() {
            override val text: String get() = levelString
        }
    }
    val view = LocalView.current
    LevelSensorEffect(
        isStopped = isStopped,
        start = {
            var lastFeedback = -1L
            var previouslyIsLevel = false
            levelView.onIsLevel = { isLevel ->
                if (isLevel && !previouslyIsLevel) {
                    val now = System.currentTimeMillis()
                    if (now - lastFeedback > 2000L) { // 2 seconds
                        view.performHapticFeedbackVirtualKey()
                    }
                    lastFeedback = now
                    previouslyIsLevel = true
                }
                if (!isLevel) previouslyIsLevel = false
                announcer.check(context, isLevel)
            }
            orientationProvider.startListening()
        },
        stop = {
            levelView.onIsLevel = {}
            if (orientationProvider.isListening) orientationProvider.stopListening()
        },
    )
    BoxWithConstraints(modifier = modifier) {
        val width = this.maxWidth
        val height = this.maxHeight
        LaunchedEffect(width, height) {
            with(density) { levelView.updateSize(width.roundToPx(), height.roundToPx()) }
        }
        Canvas(Modifier.fillMaxSize()) {
            updateToken.let {}
            levelView.draw(this.drawContext.canvas.nativeCanvas)
        }
    }
}

@Composable
internal fun LevelSensorEffect(isStopped: Boolean, start: () -> Unit, stop: () -> Unit) {
    if (isStopped) return
    LifecycleResumeEffect(Unit) {
        start()
        onPauseOrDispose { stop() }
    }
}
