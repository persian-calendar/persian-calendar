package com.byagowi.persiancalendar.ui.calendar.times

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.withRotation
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.shared.R
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.calendar.DaylightGraph
import com.byagowi.persiancalendar.ui.calendar.daylightProgress
import com.byagowi.persiancalendar.ui.calendar.rememberDaylightAnimation
import com.byagowi.persiancalendar.ui.common.SolarDraw
import com.byagowi.persiancalendar.ui.theme.appSunViewColors
import com.byagowi.persiancalendar.ui.utils.dp
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.PrayerSettings
import com.byagowi.persiancalendar.utils.calculatePrayTimes
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.sunPosition
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.PrayTimes
import java.util.GregorianCalendar
import kotlin.math.sqrt

@Immutable
data class SunViewColors(
    val nightColor: Color,
    val dayColor: Color,
    val middayColor: Color,
    val sunriseTextColor: Color,
    val middayTextColor: Color,
    val sunsetTextColor: Color,
    val textColorSecondary: Color,
    val linesColor: Color,
)

/**
 * @author MEHDI DIMYADI
 * MEHDIMYADI
 */
class SunViewDraw(
    private val calendarText: CalendarText,
    resources: Resources,
    prayTimes: PrayTimes?,
    colors: SunViewColors,
    private val width: Int,
    private val height: Int,
    timeInMillis: Long,
    typeface: Typeface?,
    private val isRtl: Boolean,
) {
    private val sunset = prayTimes?.sunset
    private val sunrise = prayTimes?.sunrise
    private val now = Clock(GregorianCalendar().also { it.timeInMillis = timeInMillis }).value

    private val current = if (sunrise == null || sunset == null) 0f else daylightProgress(now, sunrise, sunset)

    private val dayLength = Clock(if (sunset == null || sunrise == null) .0 else sunset - sunrise)
    private val dayLengthString =
        if (sunset == null || sunrise == null) {
            ""
        } else {
            resources.getString(R.string.length_of_day) + calendarText.spacedColon +
                run {
                    dayLength.asRemainingTime(resources, calendarText, short = true)
                }
        }

    private val remaining =
        if (sunset == null || sunrise == null)
            null
        else if (now !in sunrise..sunset)
            null
        else
            Clock(sunset - now)
    private val remainingString =
        if (remaining == null) {
            ""
        } else {
            resources.getString(R.string.remaining_daylight) + calendarText.spacedColon +
                run {
                    remaining?.asRemainingTime(resources, calendarText, short = true)
                }
        }

    val contentDescription =
        if (sunset == null || sunrise == null) {
            ""
        } else {
            resources.getString(R.string.length_of_day) + calendarText.spacedColon +
                run {
                    dayLength.asRemainingTime(resources, calendarText)
                } +
                if (remaining == null) {
                    ""
                } else {
                    "\n\n" + resources.getString(R.string.remaining_daylight) + calendarText.spacedColon +
                        run {
                            remaining?.asRemainingTime(resources, calendarText)
                        }
                }
        }

    private val scope = CanvasDrawScope()
    private val density = Density(resources.displayMetrics.density)
    private val graph =
        DaylightGraph(
            width.toFloat(), height.toFloat(), colors.dayColor, colors.middayColor, colors.nightColor, colors.linesColor,
        )
    private val sunriseString = resources.getString(R.string.sunrise_sun_view)
    private val middayString = resources.getString(R.string.midday_sun_view)
    private val sunsetString = resources.getString(R.string.sunset_sun_view)

    private val time = Time.fromMillisecondsSince1970(timeInMillis)
    private var sun = sunPosition(time)
    private var moon = eclipticGeoMoon(time)
    private val dp = resources.dp
    private val fontSize =
        when {
            calendarText.language.isArabicScript -> 14f
            calendarText.language.isTamil -> 11f
            else -> 11.5f
        } * dp
    private val sunriseTextPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).also {
            it.typeface = typeface
            it.textAlign = Paint.Align.CENTER
            it.textSize = fontSize
            it.color = colors.sunriseTextColor.toArgb()
        }
    private val middayTextPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).also {
            it.typeface = typeface
            it.textAlign = Paint.Align.CENTER
            it.textSize = fontSize
            it.color = colors.middayTextColor.toArgb()
        }
    private val sunsetTextPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).also {
            it.typeface = typeface
            it.textAlign = Paint.Align.CENTER
            it.textSize = fontSize
            it.color = colors.sunsetTextColor.toArgb()
        }
    private val belowTextPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).also {
            it.typeface = typeface
            it.textAlign = Paint.Align.CENTER
            it.textSize = fontSize
            it.color = colors.textColorSecondary.toArgb()
        }

    private val solarDraw = SolarDraw(resources)

    fun draw(canvas: Canvas, fraction: Float) {
        val value = fraction * current
        scope.draw(
            density, if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            androidx.compose.ui.graphics
                .Canvas(canvas), Size(width.toFloat(), height.toFloat()),
        ) {
            val (cx, cy) = graph.draw(this, value)
            val radius = sqrt(width * height * .002f)
            if (value in .17f..0.83f)
                canvas.withRotation(fraction * if (isRtl) -900 else 900, cx, cy) {
                    solarDraw.sun(canvas, cx, cy, radius, solarDraw.sunColor(value))
                }
            else
                solarDraw.moon(canvas, sun, moon, cx, cy, radius)
        }

        // draw text
        canvas.drawText(
            sunriseString, width * if (isRtl) .83f else .17f, height * .2f, sunriseTextPaint,
        )
        canvas.drawText(middayString, width / 2f, height * .94f, middayTextPaint)
        canvas.drawText(
            sunsetString, width * if (isRtl) .17f else .83f, height * .2f, sunsetTextPaint,
        )

        // draw remaining time
        if (calendarText.language.isTamil) {
            val [a, b] =
                dayLengthString.split(calendarText.spacedColon).takeIf { it.size == 2 }
                    ?: listOf("", "")
            val [c, d] =
                remainingString.split(calendarText.spacedColon).takeIf { it.size == 2 }
                    ?: listOf("", "")
            val lineHeight = belowTextPaint.descent() - belowTextPaint.ascent()
            canvas.drawSideText(isRtl, width, height * .94f - lineHeight / 2, a, c)
            canvas.drawSideText(isRtl, width, height * .94f + lineHeight / 2, b, d)
        } else {
            canvas.drawSideText(isRtl, width, height * .94f, dayLengthString, remainingString)
        }
    }

    private fun Canvas.drawSideText(isRtl: Boolean, w: Int, y: Float, a: String, b: String) {
        drawText(a, w * if (isRtl) .70f else .30f, y, belowTextPaint)
        drawText(b, w * if (isRtl) .30f else .70f, y, belowTextPaint)
    }
}

@Composable
fun SunView(
    prayTimes: PrayTimes,
    sunViewColors: SunViewColors,
    now: Long,
    typeface: Typeface?,
    modifier: Modifier = Modifier,
) {
    val calendarText = LocalCalendarText.current
    BoxWithConstraints(modifier) {
        val resources = LocalResources.current
        val density = LocalDensity.current
        val width = this.maxWidth
        val height = this.maxHeight
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val sunView =
            remember(
                resources, calendarText, prayTimes, sunViewColors, density, now, typeface, isRtl, width, height,
            ) {
                SunViewDraw(
                    calendarText = calendarText,
                    resources = resources,
                    prayTimes = prayTimes,
                    colors = sunViewColors,
                    width = with(density) { width.roundToPx() },
                    height = with(density) { height.roundToPx() },
                    timeInMillis = now,
                    typeface = typeface,
                    isRtl = isRtl,
                )
            }
        val fraction = rememberDaylightAnimation()
        Canvas(
            Modifier
                .semantics { this.contentDescription = sunView.contentDescription }
                .fillMaxSize(),
        ) { sunView.draw(this.drawContext.canvas.nativeCanvas, fraction.value) }
    }
}

@Preview
@Composable
internal fun SunViewPreview() =
    SunView(
        prayTimes = Coordinates(35.0, 55.0, 0.0).calculatePrayTimes(PrayerSettings()),
        sunViewColors = appSunViewColors(),
        now = GregorianCalendar(2000, 1, 1, 15, 0).timeInMillis,
        typeface = null,
        modifier =
            Modifier
                .background(Color.White)
                .size(400.dp, 100.dp),
    )
