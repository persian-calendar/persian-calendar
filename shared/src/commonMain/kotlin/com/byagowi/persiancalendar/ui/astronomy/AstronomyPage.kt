package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MAP
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.astronomy
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.today
import com.byagowi.persiancalendar.ui.common.AstronomyTimeArrow
import com.byagowi.persiancalendar.ui.common.OverflowMenu
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.common.appTransformable
import com.byagowi.persiancalendar.ui.common.screenBounds
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun AstronomyPage(
    timeInMillis: MutableLongState,
    jdn: Jdn,
    today: Jdn,
    astronomyState: AstronomyState,
    mode: AstronomyMode,
    selectMode: (AstronomyMode) -> Unit,
    isTropical: Boolean,
    setTropical: (Boolean) -> Unit,
    hasLocation: Boolean,
    spacedComma: String,
    numeral: Numeral,
    landscape: Boolean,
    navigationIcon: @Composable () -> Unit,
    action: (SkyAction) -> Unit,
    resetTime: () -> Long,
    shiftDays: (Int) -> Long,
    label: String,
    surface: @Composable (Modifier, @Composable () -> Unit) -> Unit,
    details: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    drawMode: @Composable (AstronomyMode, Modifier, Boolean) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    var movement by remember { mutableStateOf<Job?>(null) }

    fun moveTo(target: Long) {
        movement?.cancel()
        movement = coroutineScope.launch { animateToTime(timeInMillis, target) }
    }
    val scale = rememberSaveable { mutableFloatStateOf(.25f) }
    val offsetX = rememberSaveable { mutableFloatStateOf(0f) }
    val offsetY = rememberSaveable { mutableFloatStateOf(0f) }

    val scaledButNotOnCenter by remember {
        derivedStateOf { scale.floatValue == 1f && (offsetX.floatValue != 0f || offsetY.floatValue != 0f) }
    }
    LaunchedEffect(scaledButNotOnCenter) {
        if (scaledButNotOnCenter) {
            launch { animateToValue(offsetX, 0f) }
            launch { animateToValue(offsetY, 0f) }
        }
    }

    val initialAnimation = rememberAstronomyEntrance(scale)

    val resetButtonAction: () -> Unit = {
        coroutineScope.launch {
            animateToValue(
                state = scale,
                targetValue = 1f,
                animationSpec =
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
            )
        }
        coroutineScope.launch { animateToValue(offsetX, 0f) }
        coroutineScope.launch { animateToValue(offsetY, 0f) }
        moveTo(resetTime())
    }
    val isScaled by remember { derivedStateOf { scale.floatValue != 1f } }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                title = {
                    Text(
                        stringResource(Res.string.astronomy),
                        maxLines = 1,
                        autoSize =
                            TextAutoSize.StepBased(
                                maxFontSize = LocalTextStyle.current.fontSize,
                                minFontSize = 10.sp,
                            ),
                    )
                },
                navigationIcon = { navigationIcon() },
                actions = {
                    TodayActionButton(
                        visible =
                            jdn != today || (isScaled && !initialAnimation) ||
                                offsetX.floatValue != 0f || offsetY.floatValue != 0f,
                    ) { resetButtonAction() }
                    TropicalSwitch(mode, isTropical, setTropical)
                    OverflowMenu { close ->
                        AstronomyMenuItems(hasLocation, spacedComma) {
                            close()
                            action(it)
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        surface(
            Modifier
                .padding(top = paddingValues.calculateTopPadding())
                .appTransformable(
                    scale = scale,
                    offsetX = offsetX,
                    offsetY = offsetY,
                    disableHorizontalLimit = true,
                    disableVerticalLimit = true,
                    disablePan = !isScaled,
                ),
        ) {
            AstronomyLayout(
                landscape = landscape,
                bottomPadding = paddingValues.calculateBottomPadding(),
                details = details,
                chart = { chart ->
                    Box(chart) {
                        AstronomyModes(mode, selectMode, astronomyState.phase)
                        val map = stringResource(Res.string.map)
                        NavigationRailItem(
                            modifier =
                                Modifier
                                    .size(56.dp)
                                    .align(Alignment.CenterEnd)
                                    .screenBounds(SHARED_CONTENT_KEY_MAP),
                            selected = false,
                            onClick = { action(SkyAction.Map) },
                            icon = { Text("🗺", modifier = Modifier.semantics { this.contentDescription = map }) },
                        )
                        val canvasModifier =
                            Modifier
                                .aspectRatio(1f)
                                .graphicsLayer {
                                    this.scaleX = scale.floatValue
                                    this.scaleY = scale.floatValue
                                    this.translationX = offsetX.floatValue
                                    this.translationY = offsetY.floatValue
                                }
                        AstronomyModeContent(mode) { mode ->
                            if (mode == AstronomyMode.MOON)
                                MoonDisplay(astronomyState, numeral, canvasModifier)
                            else
                                drawMode(mode, canvasModifier, isScaled)
                        }
                    }
                },
                slider = {
                    AstronomyTimeBar(
                        time = timeInMillis,
                        label = label,
                        labelModifier =
                            Modifier.fillMaxWidth().combinedClickable(
                                onClick = { action(SkyAction.DatePicker) },
                                onClickLabel = stringResource(Res.string.select_date),
                                onLongClick = resetButtonAction,
                                onLongClickLabel = stringResource(Res.string.today),
                            ),
                    ) { previous -> AstronomyTimeArrow(previous) { moveTo(shiftDays(it)) } }
                },
            )
        }
    }
}

private suspend fun animateToValue(
    state: MutableFloatState,
    targetValue: Float,
    animationSpec: AnimationSpec<Float> = spring(),
) {
    animate(
        initialValue = state.floatValue,
        targetValue = targetValue,
        animationSpec = animationSpec,
    ) { value, _ -> state.floatValue = value }
}
