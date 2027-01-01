package com.byagowi.persiancalendar.ui.settings.common

import androidx.compose.animation.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.appColorAnimationSpec
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.ui.utils.isLight
import com.byagowi.persiancalendar.utils.logException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ColorPickerDialog(
    title: String,
    isBackgroundPick: Boolean,
    initialColor: Color,
    persistColor: (Color) -> Unit,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val color =
        rememberSaveable(
            saver =
                Saver(
                    save = { it.value.toArgb() },
                    restore = { Animatable(Color(it)) },
                ),
        ) { Animatable(initialColor) }
    val isLandscape = isLandscape()
    AppDialog(
        title = { if (!isLandscape) Text(title) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismissRequest()
                    persistColor(color.value)
                },
            ) { Text(stringResource(Res.string.accept)) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        val appColorAnimationSpec = appColorAnimationSpec
        var showEditor by rememberSaveable { mutableStateOf(false) }
        val background = with(LocalDensity.current) { createCheckerBoard(4.dp.toPx()) }
        val coroutineScope = rememberCoroutineScope()
        ColorBox(
            modifier =
                Modifier
                    .padding(vertical = if (isLandscape) 0.dp else 16.dp)
                    .align(Alignment.CenterHorizontally)
                    .shadow(if (isLandscape) 0.dp else 16.dp),
            color = color.value,
            size = if (isLandscape) 64.dp else 120.dp,
            shape = MaterialTheme.shapes.large,
            background = background,
            outlineWidth = 2.dp,
            onClick = { showEditor = !showEditor },
        ) {
            if (showEditor)
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Ltr,
                ) {
                    val textFieldState =
                        remember {
                            TextFieldState(
                                initialText = "#%08X".format(Locale.ENGLISH, color.value.toArgb()),
                            )
                        }
                    LaunchedEffect(textFieldState.text) {
                        runCatching {
                            val newColor = Color(textFieldState.text.toString().toColorInt())
                            coroutineScope.launch {
                                color.animateTo(newColor, appColorAnimationSpec)
                            }
                        }.onFailure(logException)
                    }
                    BasicTextField(
                        state = textFieldState,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        textStyle =
                            TextStyle.Default.copy(
                                textAlign = TextAlign.Center,
                                color =
                                    animateColor(
                                        if (color.value.compositeOver(Color.White).isLight)
                                            Color.Black
                                        else
                                            Color.White,
                                    ).value,
                                fontSize =
                                    if (isLandscape)
                                        MaterialTheme.typography.labelSmall.fontSize
                                    else
                                        TextStyle.Default.fontSize,
                            ),
                    )
                }
        }
        val states =
            (0..4).map {
                remember {
                    SliderState(
                        value =
                            when (it) {
                                0 -> color.value.red
                                1 -> color.value.green
                                2 -> color.value.blue
                                else -> color.value.alpha
                            },
                    )
                }
            }
        states.take(if (isBackgroundPick) 4 else 3).forEachIndexed { index, state ->
            Slider(
                state = state,
                onValueChange = { value ->
                    state.value = value
                    val newColor =
                        when (index) {
                            0 -> color.value.copy(red = value)
                            1 -> color.value.copy(green = value)
                            2 -> color.value.copy(blue = value)
                            else -> color.value.copy(alpha = value)
                        }
                    coroutineScope.launch {
                        // TODO: Probably better to move away from Animatable object here
                        color.snapTo(newColor)
                    }
                },
                colors =
                    when (index) {
                        0 -> Color(0xFFFF1744)
                        1 -> Color(0xFF00C853)
                        2 -> Color(0xFF448AFF)
                        else -> Color(0xFFA0A0A0)
                    }.let { tint ->
                        SliderDefaults.colors().copy(
                            activeTrackColor = tint, thumbColor = tint,
                            inactiveTrackColor = tint.copy(alpha = .2f),
                        )
                    },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                        .then(if (isLandscape) Modifier.height(36.dp) else Modifier),
            )
        }
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            (if (isBackgroundPick) backgroundColors else foregroundColors).forEach { entry ->
                ColorBox(
                    modifier =
                        Modifier
                            .padding(vertical = if (isLandscape) 0.dp else 16.dp, horizontal = 4.dp)
                            .shadow(if (isLandscape) 0.dp else 4.dp),
                    color = entry,
                    size = if (isLandscape) 32.dp else 40.dp,
                    shape = MaterialTheme.shapes.small,
                    background = background,
                    outlineWidth = 1.dp,
                    onClick = {
                        coroutineScope.launch {
                            color.animateTo(entry, appColorAnimationSpec)
                        }
                        listOf(
                            entry.red, entry.green, entry.blue, entry.alpha,
                        ).forEachIndexed { i, channel ->
                            coroutineScope.launch {
                                animate(states[i].value, channel) { value, _ ->
                                    states[i].value = value
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
fun ColorBox(
    color: Color,
    size: Dp,
    shape: Shape,
    outlineWidth: Dp,
    modifier: Modifier = Modifier,
    background: Brush = with(LocalDensity.current) { createCheckerBoard(4.dp.toPx()) },
    outlineColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = .5f),
    onClick: (() -> Unit)? = null,
    content: (@Composable BoxScope.() -> Unit)? = null,
) {
    Box(
        modifier
            .then(
                Modifier
                    .clip(shape)
                    .border(BorderStroke(outlineWidth, outlineColor), shape)
                    .background(Color.White)
                    .background(background)
                    .background(color)
                    .size(size),
            ).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) { if (content != null) content() }
}

private val backgroundColors =
    listOf(
        Color.Transparent,
        Color(0x20000000),
        Color(0x50000000),
        Color.Black,
    )

private val foregroundColors =
    listOf(
        Color.White,
        Color(0xFFE65100),
        Color(0xFF00796B),
        Color(0xFFFEF200),
        Color(0xFF202020),
    )

// https://stackoverflow.com/a/58471997
private fun createCheckerBoard(tileSize: Float): ShaderBrush {
    val image = ImageBitmap(tileSize.roundToInt() * 2, tileSize.roundToInt() * 2)
    val canvas = Canvas(image)
    val fill = Paint().also { it.color = Color(0x22000000) }
    canvas.drawRect(0f, 0f, tileSize, tileSize, fill)
    canvas.drawRect(tileSize, tileSize, tileSize * 2, tileSize * 2, fill)
    return ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated))
}
