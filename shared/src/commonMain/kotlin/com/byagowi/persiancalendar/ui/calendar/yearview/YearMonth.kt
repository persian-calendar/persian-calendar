package com.byagowi.persiancalendar.ui.calendar.yearview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.ui.calendar.calendarpager.MonthColors
import com.byagowi.persiancalendar.ui.calendar.calendarpager.dayNumberScale
import io.github.persiancalendar.calendar.AbstractDate

data class YearDay(
    val holiday: Boolean,
    val event: Boolean,
    val appointment: Boolean,
    val header: String,
)

@Composable
fun YearMonth(
    calendar: Calendar,
    date: AbstractDate,
    today: Jdn,
    selected: Jdn,
    weekStart: WeekDay,
    weekends: Set<WeekDay>,
    weekNumbers: Boolean,
    numeral: Numeral,
    colors: MonthColors,
    weekday: (WeekDay) -> String,
    useLargeDigits: Boolean = true,
    dayInfo: (Jdn) -> YearDay,
) {
    val start = Jdn(date)
    val offset = start.weekDay - weekStart
    val length = calendar.getMonthLength(date.year, date.month)
    val firstWeek = start.getWeekOfYear(Jdn(calendar, date.year, 1, 1), weekStart)
    val dayScale = numeral.dayNumberScale(useLargeDigits)
    val style = LocalTextStyle.current
    val surface = MaterialTheme.colorScheme.surface
    val measurer = rememberTextMeasurer(cacheSize = 96)
    val days = List(length) { dayInfo(start + it) }
    Canvas(Modifier.fillMaxSize()) {
        val width = size.width / if (weekNumbers) 8 else 7
        val height = size.height / 7
        val diameter = minOf(width, height)
        if (diameter <= 0f) return@Canvas
        val rtl = layoutDirection == LayoutDirection.Rtl

        fun centerOf(column: Int, row: Int): Offset {
            val x = width * (column + if (weekNumbers) 1.5f else .5f)
            return Offset(if (rtl) size.width - x else x, height * (row + .5f))
        }
        // Compose centers the line box. Arabic-Indic digits sit above its midpoint.
        val digitOffset = if (numeral.isArabicIndicVariants && useLargeDigits) diameter * 3 / 40 else 0f

        fun dayLabelCenter(center: Offset) = center.copy(y = center.y + digitOffset)

        fun label(text: String, center: Offset, color: Color, ratio: Float) {
            val font = (diameter * ratio).toSp()
            val layout = measurer.measure(text, style.copy(fontSize = font, lineHeight = font), maxLines = 1)
            drawText(layout, color, center - Offset(layout.size.width / 2f, layout.size.height / 2f))
        }
        repeat(7) { label(weekday(weekStart + it), centerOf(it, 0), colors.colorTextDayName, .5f) }
        if (weekNumbers)
            repeat((offset + length + 6) / 7) {
                label(numeral.format(firstWeek + it), dayLabelCenter(centerOf(-1, it + 1)), colors.colorTextDayName, dayScale)
            }
        days.forEachIndexed { index, info ->
            val day = start + index
            val position = index + offset
            val center = centerOf(position % 7, position / 7 + 1)
            val radius = (diameter / 2 - .5.dp.toPx()).coerceAtLeast(0f)
            val holiday = info.holiday || day.weekDay in weekends
            val ink = if (holiday) colors.holidays else colors.contentColor
            if (holiday) drawCircle(colors.holidaysFill, radius, center)
            if (day == selected) drawCircle(if (holiday) colors.holidays else colors.indicatorFill, radius, center)
            if (day == today) drawCircle(colors.todayOutline, radius, center, style = Stroke(1.5.dp.toPx()))
            val text = if (day == selected) surface else ink
            label(numeral.format(index + 1), dayLabelCenter(center), text, dayScale)
            if (info.header.isNotEmpty()) label(info.header, center.copy(y = center.y - diameter * .33f), text, .24f)
            val dot = diameter / 20
            val dx = if (info.event && info.appointment) dot * (if (rtl) 1.5f else -1.5f) else 0f
            val y = center.y + diameter * .3f
            if (info.appointment) drawCircle(if (day == selected) surface else colors.appointments, dot, Offset(center.x + dx, y))
            if (info.event) drawCircle(if (day == selected) surface else colors.contentColor, dot, Offset(center.x - dx, y))
        }
    }
}
