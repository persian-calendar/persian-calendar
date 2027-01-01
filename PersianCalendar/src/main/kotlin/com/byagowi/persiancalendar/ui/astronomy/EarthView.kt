package com.byagowi.persiancalendar.ui.astronomy

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.content.res.ResourcesCompat
import com.byagowi.persiancalendar.global.isBoldFont
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.ui.common.SolarDraw
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.theme.resolveAndroidCustomTypeface
import com.byagowi.persiancalendar.utils.symbol
import com.byagowi.persiancalendar.utils.titleStringRes
import org.jetbrains.compose.resources.stringResource

@Composable
fun EarthView(
    isTropical: Boolean,
    state: AstronomyState,
    isScaled: Boolean,
    timeInMillis: MutableLongState,
    modifier: Modifier = Modifier,
) {
    val moonRenderer = rememberMoonRenderer()
    val surfaceColor by animateColor(MaterialTheme.colorScheme.surface)
    val contentColor = LocalContentColor.current
    val typeface = resolveAndroidCustomTypeface()
    val textPath = remember { Path() }
    val geocentricPlanetsTitles = geocentricPlanetsList.map {
        stringResource(it.titleStringRes) + " " + it.symbol
    }
    val trianglePath = remember { Path() }
    val colorTextPaint = remember(typeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).also {
            it.textAlign = Paint.Align.CENTER
            it.typeface = typeface
        }
    }
    colorTextPaint.color = contentColor.toArgb()
    val zodiacPaint = remember(typeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).also {
            it.color = 0xFF808080.toInt()
            it.textAlign = Paint.Align.CENTER
            it.typeface = typeface
        }
    }
    val context = LocalContext.current
    val zodiacSymbolPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).also {
            it.color = 0x38808080
            it.textAlign = Paint.Align.CENTER
            it.typeface = ResourcesCompat.getFont(
                context,
                R.font.notosanssymbolsregularzodiacsubset,
            )
            if (isBoldFont) it.isFakeBoldText = true
        }
    }
    val [zodiacRanges, tropicalFraction] = zodiacRanges(isTropical)
    val resources = LocalResources.current
    val solarDraw = remember(resources) { SolarDraw(resources) }
    val labels = Zodiac.entries.map { it.shortTitle }
    val symbols = remember { Zodiac.entries.map { it.symbol } }
    Canvas(modifier = modifier.zodiacDrag(timeInMillis, isScaled)) {
        val radius = this.center.x
        val unit = radius / 140
        run {
            val rectSize = radius * .88f
            textPath.rewind()
            textPath.asAndroidPath().addArc(
                radius - rectSize, radius - rectSize, radius + rectSize, radius + rectSize,
                180f, 180f,
            )
        }
        zodiacPaint.strokeWidth = unit
        zodiacPaint.textSize = unit * 10
        zodiacSymbolPaint.strokeWidth = unit
        zodiacSymbolPaint.textSize = unit * 20
        val nativeCanvas = this.drawContext.canvas.nativeCanvas
        drawZodiac(zodiacRanges, tropicalFraction, surfaceColor, trianglePath) { index ->
            nativeCanvas.drawTextOnPath(
                labels[index], textPath.asAndroidPath(), 0f, 0f, zodiacPaint,
            )
            nativeCanvas.drawText(symbols[index], radius, radius * .25f, zodiacSymbolPaint)
        }
        val cr = radius / 8f
        solarDraw.earth(nativeCanvas, radius, radius, cr / 1.5f, state.sun)
        drawZodiacBodies(state, trianglePath, moonRenderer) { y, sunRadius ->
            solarDraw.sun(nativeCanvas, radius, y, sunRadius)
        }
        colorTextPaint.textSize = radius / 15
        colorTextPaint.alpha = 120
        drawGeocentricLabels(state) { i ->
            val r = when (i) {
                0 -> 2.5f
                1 -> 3.25f
                2 -> 5.25f
                3 -> 6f
                4 -> 6.75f
                else -> 0f
            }
            val rectSize = radius / 9 * (1 + r) * .95f
            textPath.rewind()
            textPath.asAndroidPath().addArc(
                radius - rectSize, radius - rectSize,
                radius + rectSize, radius + rectSize,
                0f, 180f,
            )
            nativeCanvas.drawTextOnPath(
                geocentricPlanetsTitles[i],
                textPath.asAndroidPath(), 0f, 0f, colorTextPaint,
            )
        }
    }
}
