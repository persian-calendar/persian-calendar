package com.byagowi.persiancalendar.ui.level

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.level
import com.byagowi.persiancalendar.ui.utils.SensorEventAnnouncer
import com.byagowi.persiancalendar.ui.utils.performHapticFeedbackVirtualKey
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun rememberLevelTilt(isStopped: Boolean): LevelTilt {
    val context = LocalContext.current
    var tilt by remember { mutableStateOf(LevelTilt(0.0, 0.0, 0.0)) }
    val levelString by rememberUpdatedState(stringResource(Res.string.level))
    val announcer =
        remember {
            object : SensorEventAnnouncer() {
                override val text: String get() = levelString
            }
        }
    val view = LocalView.current
    val feedback = remember(isStopped) { LevelFeedback() }
    val orientationProvider =
        remember(context, feedback, view) {
            OrientationProvider(context) { reading ->
                tilt = reading
                if (feedback.shouldVibrate(reading.isLevel, android.os.SystemClock.elapsedRealtime())) {
                    view.performHapticFeedbackVirtualKey()
                }
                announcer.check(context, reading.isLevel)
            }
        }
    LevelSensorEffect(
        isStopped = isStopped,
        start = orientationProvider::startListening,
        stop = { if (orientationProvider.isListening) orientationProvider.stopListening() },
    )
    return tilt
}

@Composable
internal fun LevelSensorEffect(isStopped: Boolean, start: () -> Unit, stop: () -> Unit) {
    if (isStopped) return
    LifecycleResumeEffect(Unit) {
        start()
        onPauseOrDispose { stop() }
    }
}
