package com.byagowi.persiancalendar.ui.common

import android.content.res.ColorStateList
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.ui.astronomy.drawMoon
import com.byagowi.persiancalendar.ui.utils.getDrawableOrFallback
import io.github.cosinekitty.astronomy.Ecliptic
import io.github.cosinekitty.astronomy.Spherical
import kotlin.math.roundToInt

class SolarDraw(resources: Resources) {
    fun sunColor(progress: Float): Int {
        return lerp(
            start = Color(0xFFFFF9C4.toInt()),
            stop = Color(0xFFFF9100.toInt()),
            fraction = progress,
        ).toArgb()
    }

    fun sun(
        canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int? = null, small: Boolean = false,
        alpha: Int = 255,
    ) {
        val drawable = if (small) smallSunDrawable else sunDrawable
        drawable.alpha = alpha
        drawable.setTintList(color?.let(ColorStateList::valueOf))
        drawable.setBounds((cx - r).toInt(), (cy - r).toInt(), (cx + r).toInt(), (cy + r).toInt())
        drawable.draw(canvas)
    }

    private val sunDrawable = resources.getDrawableOrFallback(R.drawable.ic_sun)
    private val smallSunDrawable = resources.getDrawableOrFallback(R.drawable.ic_sun_small)

    // Widgets and Android Views still supply an android.graphics.Canvas.
    private val moonScope = CanvasDrawScope()
    private val density = Density(resources.displayMetrics.density)

    fun moon(
        canvas: Canvas, sun: Ecliptic, moon: Spherical, cx: Float, cy: Float, r: Float,
        angle: Float? = null, moonAltitude: Double? = null,
    ) {
        moonScope.draw(
            density, LayoutDirection.Ltr,
            androidx.compose.ui.graphics
                .Canvas(canvas),
            Size(canvas.width.toFloat(), canvas.height.toFloat()),
        ) {
            drawMoon(ovalPath, moon.lon - sun.elon, Offset(cx, cy), r, angle, moonAltitude) { alpha ->
                moonDrawable.alpha = (alpha * 255).roundToInt()
                moonDrawable.setBounds((cx - r).toInt(), (cy - r).toInt(), (cx + r).toInt(), (cy + r).toInt())
                moonDrawable.draw(canvas)
            }
        }
    }

    fun plainMoon(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        moonDrawable.alpha = 255
        moonDrawable.setBounds(
            (cx - r).toInt(), (cy - r).toInt(), (cx + r).toInt(), (cy + r).toInt(),
        )
        moonDrawable.draw(canvas)
    }

    private val moonDrawable = resources.getDrawableOrFallback(R.drawable.ic_moon)
    private val ovalPath = Path()

    private val earthDrawable = resources.getDrawableOrFallback(R.drawable.ic_earth)

    fun earth(canvas: Canvas, cx: Float, cy: Float, r: Float, sunEcliptic: Ecliptic) {
        earthDrawable.setBounds(
            (cx - r).toInt(), (cy - r).toInt(), (cx + r).toInt(), (cy + r).toInt(),
        )
        earthDrawable.draw(canvas)
        canvas.drawArc(
            cx - r + r / 18, cy - r + r / 18, cx + r - r / 18, cy + r - r / 18,
            -sunEcliptic.elon.toFloat() + 90f, 180f, true, earthShadowPaint,
        )
    }

    private val earthShadowPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).also {
            it.color = 0x40000000
        }
}
