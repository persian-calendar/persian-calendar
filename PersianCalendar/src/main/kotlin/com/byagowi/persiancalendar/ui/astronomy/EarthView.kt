package com.byagowi.persiancalendar.ui.astronomy

import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.ui.common.SolarDraw
import com.byagowi.persiancalendar.ui.theme.resolveAndroidCustomTypeface

@Composable
internal fun AndroidOrbit(
    state: AstronomyState,
    time: MutableLongState,
    mode: AstronomyMode,
    tropical: Boolean,
    scaled: Boolean,
    modifier: Modifier = Modifier,
) {
    val typeface = resolveAndroidCustomTypeface()
    val path = remember { Path().asAndroidPath() }
    val paint =
        remember(typeface) {
            Paint(Paint.ANTI_ALIAS_FLAG).also {
                it.textAlign = Paint.Align.CENTER
                it.typeface = typeface
            }
        }
    val resources = LocalResources.current
    val solar = remember(resources) { SolarDraw(resources) }
    OrbitChart(
        state, time, mode, tropical, scaled,
        FontFamily(Font(R.font.notosanssymbolsregularzodiacsubset)), modifier,
        drawArcText = { text, radius, size, color, below ->
            val r = center.x
            paint.color = color.toArgb()
            paint.textSize = size
            path.rewind()
            path.addArc(r - radius, r - radius, r + radius, r + radius, if (below) 0f else 180f, 180f)
            drawContext.canvas.nativeCanvas.drawTextOnPath(text, path, 0f, 0f, paint)
        },
        drawSolarBody = { sun, y, radius ->
            val canvas = drawContext.canvas.nativeCanvas
            if (sun)
                solar.sun(canvas, center.x, y, radius)
            else
                solar.earth(canvas, center.x, y, radius, state.sun)
        },
    )
}
