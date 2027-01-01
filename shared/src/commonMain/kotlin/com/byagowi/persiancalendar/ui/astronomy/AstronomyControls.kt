package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SplineBasedFloatDecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MOON
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.tropical
import com.byagowi.persiancalendar.ui.common.SwitchWithLabel
import com.byagowi.persiancalendar.ui.common.screenBounds
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sign

@Composable
fun BoxScope.AstronomyModes(
    mode: AstronomyMode,
    onModeChange: (AstronomyMode) -> Unit,
    phase: Double,
    modifier: Modifier = Modifier,
) {
    Column(Modifier.align(Alignment.CenterStart)) {
        AstronomyMode.entries.forEach {
            NavigationRailItem(
                modifier = Modifier.size(56.dp),
                selected = mode == it,
                onClick = { onModeChange(it) },
                icon = {
                    if (it == AstronomyMode.MOON) {
                        val renderer = rememberMoonRenderer()
                        val title = stringResource(it.title)
                        Canvas(modifier.screenBounds(SHARED_CONTENT_KEY_MOON).size(24.dp).semantics { contentDescription = title }) {
                            renderer.draw(this, phase)
                        }
                    } else {
                        Icon(
                            imageVector = vectorResource(it.icon),
                            modifier = Modifier.size(24.dp),
                            contentDescription = stringResource(it.title),
                            tint = Color.Unspecified,
                        )
                    }
                },
            )
        }
    }
}

private const val oneMinute = 60_000L

@Composable
fun RowScope.AstronomyTimeSlider(timeInMillis: MutableLongState) {
    val primary = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val onDelta: (Float) -> Unit = { velocity ->
        timeInMillis.longValue += (oneMinute * velocity).toInt()
    }
    Box(
        modifier =
            Modifier
                .padding(horizontal = 4.dp)
                .height(46.dp)
                .weight(weight = 1f)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState(onDelta),
                    onDragStopped = { velocity ->
                        animateDecay(
                            initialValue = 0f,
                            initialVelocity = velocity,
                            animationSpec = SplineBasedFloatDecayAnimationSpec(density),
                        ) { _, velocity -> if (velocity.isFinite()) onDelta(velocity / 20) }
                    },
                ).drawWithContent {
                    val space = 10.dp.toPx()
                    val linesCount = this.size.width.toInt() / space.roundToInt()
                    repeat(linesCount) {
                        val x = it * space + timeInMillis.longValue / oneMinute % space
                        val deviation = 2 * (it - linesCount / 2f) / linesCount
                        drawLine(
                            color = primary,
                            start = Offset(x = x, y = 0f),
                            end = Offset(x = x, y = this.size.height),
                            strokeWidth = 2.dp.toPx(),
                            alpha = cos(deviation * PI.toFloat() / 2),
                        )
                    }
                },
    )
}

internal fun zodiacAngleDelta(delta: Float): Float {
    val pi = PI.toFloat()
    return when {
        delta > pi -> delta - 2 * pi
        delta < -pi -> delta + 2 * pi
        else -> delta
    }
}

@Composable
fun Modifier.zodiacDrag(timeInMillis: MutableLongState, isScaled: Boolean = false): Modifier {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    return pointerInput(timeInMillis, isScaled) {
        var fling: Job? = null
        if (!isScaled)
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                fling?.cancel()
                val velocityTracker = VelocityTracker()
                val centerX = size.width / 2f
                val centerY = size.height / 2f
                var previousAngle = atan2(down.position.y - centerY, down.position.x - centerX)

                // Determine rotation speed based on touch position (outer = sun orbit, inner = moon orbit)
                val touchDistance = hypot(down.position.x - centerX, down.position.y - centerY)
                val isSunRotation = touchDistance > size.width / 4f
                val rotationSpeed =
                    if (isSunRotation) {
                        525949 // minutes in solar year
                    } else {
                        39341 // 27.32 days in minutes, https://en.wikipedia.org/wiki/Orbit_of_the_Moon
                    }

                var rotationDirection = 0

                do {
                    val event = awaitPointerEvent()
                    val change = event.changes.singleOrNull() ?: return@awaitEachGesture

                    if (change.pressed && change.position != change.previousPosition) {
                        change.consume()
                        val currentAngle =
                            atan2(change.position.y - centerY, change.position.x - centerX)
                        val angleChange = zodiacAngleDelta(currentAngle - previousAngle)
                        val minutesChange = -angleChange * rotationSpeed / PI.toFloat() / 2
                        rotationDirection = minutesChange.sign.toInt()

                        timeInMillis.longValue += (minutesChange * oneMinute).toLong()
                        velocityTracker.addPointerInputChange(change)

                        previousAngle = currentAngle
                    }
                } while (event.changes.any { it.pressed })

                val velocity = velocityTracker.calculateVelocity()
                val velocityMagnitude = hypot(velocity.x, velocity.y) * rotationSpeed

                if (velocityMagnitude > 0)
                    fling =
                        coroutineScope.launch {
                            animateDecay(
                                initialValue = 0f,
                                initialVelocity = rotationDirection * velocityMagnitude / if (isSunRotation) 1_500_000 else 600_000,
                                animationSpec = SplineBasedFloatDecayAnimationSpec(density),
                            ) { _, velocity ->
                                if (velocity.isFinite()) {
                                    timeInMillis.longValue += (velocity * 1.5f * oneMinute).toLong()
                                }
                            }
                        }
            }
    }
}

@Composable
fun TropicalSwitch(mode: AstronomyMode, checked: Boolean, onChange: (Boolean) -> Unit) {
    AnimatedVisibility(mode == AstronomyMode.EARTH) {
        SwitchWithLabel(
            label = stringResource(Res.string.tropical),
            checked = checked,
            labelBeforeSwitch = true,
            useUncheckedBorderColorForChecked = true,
            onValueChange = onChange,
        )
    }
}

@Composable
fun BoxScope.AstronomyModeContent(mode: AstronomyMode, content: @Composable (AstronomyMode) -> Unit) {
    Crossfade(mode, Modifier.padding(horizontal = 56.dp).align(Alignment.Center), content = content)
}

@Composable
fun rememberAstronomyEntrance(scale: MutableFloatState): Boolean {
    var running by remember { mutableStateOf(true) }
    LaunchedEffect(scale) {
        animate(
            initialValue = .25f,
            targetValue = 1f,
            animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
        ) { value, _ -> scale.floatValue = value }
        running = false
    }
    return running
}

suspend fun animateToTime(timeInMillis: MutableLongState, targetValue: Long) {
    val initialValue = timeInMillis.longValue
    animate(
        initialValue = 0f,
        targetValue = (targetValue - initialValue).toFloat(),
        animationSpec = spring(dampingRatio = .9f, stiffness = Spring.StiffnessLow),
    ) { value, _ -> timeInMillis.longValue = value.toLong() + initialValue }
    timeInMillis.longValue = targetValue
}
