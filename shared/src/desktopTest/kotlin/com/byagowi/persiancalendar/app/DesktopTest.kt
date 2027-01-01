package com.byagowi.persiancalendar.app

import androidx.compose.ui.geometry.Offset
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Jdn.Companion.dayMillis
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.entities.ShiftPlan
import com.byagowi.persiancalendar.entities.ShiftWorkRecord
import com.byagowi.persiancalendar.entities.isHolidayFor
import com.byagowi.persiancalendar.entities.orderedOtherCalendars
import com.byagowi.persiancalendar.entities.yearForAnnualEvent
import com.byagowi.persiancalendar.generated.CalendarRecord
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.generated.citiesStore
import com.byagowi.persiancalendar.ui.astronomy.zodiacAngleDelta
import com.byagowi.persiancalendar.ui.calendar.daylightProgress
import com.byagowi.persiancalendar.ui.calendar.reports.MonthlyPrayerReport
import com.byagowi.persiancalendar.ui.converter.timeZoneLabel
import com.byagowi.persiancalendar.ui.converter.timeZonesNeedReset
import com.byagowi.persiancalendar.ui.level.LevelFeedback
import com.byagowi.persiancalendar.ui.level.LevelTilt
import com.byagowi.persiancalendar.ui.map.drawWrappedBody
import com.byagowi.persiancalendar.ui.map.forEachNightPixel
import com.byagowi.persiancalendar.ui.map.globePitch
import com.byagowi.persiancalendar.ui.map.worldMapWidth
import com.byagowi.persiancalendar.utils.nextPrayerToday
import com.byagowi.persiancalendar.utils.prayerHourLabel
import com.byagowi.persiancalendar.utils.upcomingEclipses
import io.github.cosinekitty.astronomy.EclipseKind
import io.github.cosinekitty.astronomy.Time
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopTest {
    @Test
    fun secondaryCalendarFollowsVisibilityAndAvailableCalendars() {
        val state = CalendarState()
        state.calendarOrder = listOf(Calendar.SHAMSI, Calendar.ISLAMIC)
        state.calendarOptions.secondary = false
        assertEquals(null, state.secondaryCalendar)
        state.calendarOptions.secondary = true
        assertEquals(Calendar.ISLAMIC, state.secondaryCalendar)
        state.calendarOrder = listOf(Calendar.SHAMSI)
        assertEquals(null, state.secondaryCalendar)
    }

    @Test
    fun changingSecondaryCalendarKeepsTheRemainingOrder() {
        val calendars = listOf(Calendar.SHAMSI, Calendar.GREGORIAN, Calendar.ISLAMIC, Calendar.NEPALI)
        val others = calendars.orderedOtherCalendars(Calendar.ISLAMIC)
        assertEquals(listOf(Calendar.ISLAMIC, Calendar.GREGORIAN, Calendar.NEPALI), others)
    }

    @Test
    fun annualEventsRollOverOnlyAfterTheirMonth() {
        val selected = Calendar.SHAMSI.createDate(1403, 6, 20)
        assertEquals(1404, selected.yearForAnnualEvent(5))
        assertEquals(1403, selected.yearForAnnualEvent(6))
        assertEquals(1403, selected.yearForAnnualEvent(7))
    }

    @Test
    fun holidaySelectionsAreIndependent() {
        fun holiday(source: EventSource, isHoliday: Boolean = true) =
            CalendarRecord("", source, isHoliday, 1, 1, emptyMap())

        assertTrue(holiday(EventSource.Iran).isHolidayFor(true, false))
        assertFalse(holiday(EventSource.Afghanistan).isHolidayFor(true, false))
        assertFalse(holiday(EventSource.Iran).isHolidayFor(false, true))
        assertTrue(holiday(EventSource.Afghanistan).isHolidayFor(false, true))
        assertTrue(holiday(EventSource.Nepal).isHolidayFor(false, false))
        assertFalse(holiday(EventSource.Iran, false).isHolidayFor(true, true))
    }

    @Test
    fun monthlyReportUsesTheSameDateForTheLabelAndCalculation() {
        val state = CalendarState()
        val calendar = state.mainCalendar
        val date = state.selected on calendar
        val queried = mutableListOf<Jdn>()
        for (jafari in listOf(false, true)) {
            val report = MonthlyPrayerReport(calendar, date, jafari, numeral, {
                queried.add(it)
                state.timesAt(it)
            }, ::hourLabel)
            assertEquals(PrayTime.IMSAK, report.columns.first())
            assertEquals(jafari, PrayTime.SUNSET in report.columns)
            val last = calendar.getMonthLength(date.year, date.month)
            assertEquals(1.num(), report.row(0).first())
            assertEquals(last.num(), report.row(last - 1).first())
            assertEquals(listOf(1, last), queried.map { (it on calendar).dayOfMonth })
            queried.clear()
        }
    }

    @Test
    fun calendarEditorOnlyReceivesNewEventsWhenEnabled() {
        val state = CalendarState()
        val day = state.selected + 2
        val drafts = mutableListOf<Pair<Jdn, Int?>>()
        state.createDeviceEvent = { date, hour -> drafts.add(date to hour) }
        state.addEvent(day)
        assertEquals(day, state.selected)
        assertEquals(9, state.noteHour)
        assertTrue(drafts.isEmpty())
        state.noteHour = null
        state.showDeviceEvents = true
        assertTrue(state.shortcut("n", command = false, modified = false))
        state.addEvent(day + 1, 0)
        assertEquals(listOf(day to null, (day + 1) to 0), drafts)
        assertEquals(null, state.noteHour)
    }

    @Test
    fun timeZoneResetAllowsOneMinuteOfClockDrift() {
        assertFalse(timeZonesNeedReset(0, 60000, false))
        assertTrue(timeZonesNeedReset(0, 60001, false))
        assertTrue(timeZonesNeedReset(60001, 0, false))
        assertTrue(timeZonesNeedReset(0, 0, true))
    }

    @Test
    fun levelFeedbackRequiresANewEntryAfterTwoQuietSeconds() {
        val feedback = LevelFeedback()
        assertTrue(feedback.shouldVibrate(true, 0))
        assertFalse(feedback.shouldVibrate(true, 3000))
        assertFalse(feedback.shouldVibrate(false, 3001))
        assertTrue(feedback.shouldVibrate(true, 3002))
        assertFalse(feedback.shouldVibrate(false, 3003))
        assertFalse(feedback.shouldVibrate(true, 5002))
        assertFalse(feedback.shouldVibrate(false, 5003))
        assertFalse(feedback.shouldVibrate(true, 5004))
    }

    @Test
    fun deviceEventsEndExclusivelyAndRespectLocalMidnight() {
        val day = Jdn.fromUtcMillis(0)
        val events = mutableMapOf<Jdn, MutableList<DeviceEvent>>()
        val hour = 3_600_000L
        events.addOccurrence(day, day + 3, 21 * hour, 23 * hour, false, "Evening", { it + hour }) {}
        events.addOccurrence(day, day + 3, 23 * hour, 23 * hour, false, "Point", { it + hour }) {}
        events.addOccurrence(day, day + 3, dayMillis, 3 * dayMillis, true, "Two days", { it }) {}
        val evening = events.getValue(day).single()
        assertEquals(22 * 60, evening.minutes)
        assertEquals(22f, evening.segment?.startHour)
        assertEquals(24f, evening.segment?.endHour)
        assertEquals(null, events.getValue(day + 2).single().segment)
        assertEquals(listOf(0, null), events.getValue(day + 1).map { it.minutes })
        assertEquals("Two days", events.getValue(day + 2).single().title)
        assertFalse(day + 3 in events)
        events.clear()
        events.addOccurrence(day, day + 3, 0, 23 * hour, true, "DST", { if (it < 2 * hour) it else it + hour }) {}
        assertEquals(setOf(day), events.keys)
    }

    @Test
    fun daylightTracksTheHorizonAndHandlesMissingSunrise() {
        assertEquals(.17f, daylightProgress(6.0, 6.0, 18.0))
        assertEquals(.5f, daylightProgress(12.0, 6.0, 18.0))
        assertEquals(.83f, daylightProgress(18.0, 6.0, 18.0))
        assertEquals(0f, daylightProgress(12.0, Double.NaN, 18.0))
        assertEquals(0f, daylightProgress(12.0, 12.0, 12.0))
    }

    @Test
    fun nextPrayerUsesOnlyVisibleTimesAndStopsAtTheLastOne() {
        val state = CalendarState()
        state.savedLocation = defaultLocation
        val times = state.timesAt(Jdn(Calendar.GREGORIAN, 2027, 1, 1))
        val compact = PrayTime.allTimes(true).filter { it.isAlwaysShown(true) }
        assertEquals(PrayTime.DHUHR, times.nextPrayerToday(compact, times.fajr))
        assertEquals(PrayTime.SUNRISE, times.nextPrayerToday(PrayTime.allTimes(true), times.fajr))
        assertEquals(null, times.nextPrayerToday(compact, times.maghrib))
        assertFalse(PrayTime.SUNSET in PrayTime.allTimes(false))
    }

    @Test
    fun bubbleStaysInsideTheCircleAndReversesOnOppositeEdges() {
        val diagonal = LevelTilt(44.0, 44.0, 0.0)
        assertTrue(kotlin.math.hypot(diagonal.x, diagonal.y) <= 1.0)
        assertEquals(-LevelTilt(10.0, 80.0, 0.0).x, LevelTilt(10.0, -80.0, 0.0).x)
        assertEquals(-LevelTilt(80.0, 0.0, 10.0).x, LevelTilt(-80.0, 0.0, 10.0).x)
        assertTrue(LevelTilt(0.0, .8, 0.0).isLevel)
        assertFalse(LevelTilt(0.0, .9, 0.0).isLevel)
    }

    @Test
    fun portraitGravityMatchesTheLevelAxes() {
        fun tilt(x: Double, y: Double, z: Double): LevelTilt {
            var result: LevelTilt? = null
            reportGravity(x, y, z, 90.0) { beta, gamma, heading, rotation ->
                result = DeviceOrientation(beta, gamma, heading, rotation).levelTilt()
            }
            return checkNotNull(result)
        }
        assertEquals(0.0, tilt(0.0, 0.0, -1.0).first, 1e-6)
        assertEquals(-30.0, tilt(.5, 0.0, -kotlin.math.sqrt(.75)).second!!, 1e-6)
        assertEquals(-30.0, tilt(0.0, -.5, -kotlin.math.sqrt(.75)).first, 1e-6)
        assertEquals(180f, tilt(0.0, 1.0, 0.0).rotation)
    }

    @Test
    fun timeZoneLabelsIncludeSignedFractionalOffsets() {
        assertEquals("St Johns (-03:30)", timeZoneLabel("America/St_Johns", -210))
        assertEquals("Kathmandu (+05:45)", timeZoneLabel("Asia/Kathmandu", 345))
        assertEquals("UTC (+00:00)", timeZoneLabel("UTC", 0))
    }

    @Test
    fun solarEclipseDependsOnTheSavedObserver() {
        val state = CalendarState()
        val start = Time(2027, 1, 1, 1, 30, 0.0)
        fun solar() = upcomingEclipses(start, state.astronomyObserver()).single { it.first }
        state.savedLocation = null
        val global = solar()
        assertEquals(EclipseKind.Annular, global.second)
        assertEquals(Jdn(Calendar.GREGORIAN, 2027, 2, 6), Jdn.fromUtcMillis(global.third.toMillisecondsSince1970()))
        val tehran = citiesStore.getValue("TEHRAN").coordinates
        state.savedLocation = listOf(tehran.latitude, tehran.longitude, 3.5)
        val local = solar()
        assertEquals(EclipseKind.Partial, local.second)
        assertEquals(Jdn(Calendar.GREGORIAN, 2027, 8, 2), Jdn.fromUtcMillis(local.third.toMillisecondsSince1970()))
        assertEquals(tehran.elevation, state.astronomyObserver()?.height)
    }

    @Test
    fun chineseCycleFollowsLunarNewYear() {
        assertEquals(43, Jdn(Calendar.GREGORIAN, 2027, 1, 1).chineseCycleYear())
        assertEquals(43, Jdn(Calendar.GREGORIAN, 2027, 2, 6).chineseCycleYear())
        assertEquals(44, Jdn(Calendar.GREGORIAN, 2027, 2, 7).chineseCycleYear())
        assertEquals(60, Jdn(Calendar.GREGORIAN, 1984, 2, 1).chineseCycleYear())
        assertEquals(1, Jdn(Calendar.GREGORIAN, 1984, 2, 2).chineseCycleYear())
        assertEquals(50, Jdn(Calendar.GREGORIAN, 2034, 2, 18).chineseCycleYear())
        assertEquals(51, Jdn(Calendar.GREGORIAN, 2034, 2, 19).chineseCycleYear())
    }

    @Test
    fun dateSelectionPreservesWallTimeAcrossDaylightSaving() {
        val state = CalendarState()
        val day = Jdn(Calendar.GREGORIAN, 2026, 3, 7)
        state.selected = day
        val noon = day.utcStart() + 17 * 3_600_000L
        val time = AstronomyTime(state, "America/New_York", noon)
        assertEquals(noon + 23 * 3_600_000L, time.onDay(day + 1))
        assertEquals(day, state.selected)
        state.selected += 1
        assertEquals(noon + 23 * 3_600_000L, time.longValue)
    }

    @Test
    fun utcDaysStartAtMidnightOnBothSidesOfTheEpoch() {
        val epoch = Jdn(Calendar.GREGORIAN, 1970, 1, 1)
        assertEquals(epoch - 1, Jdn.fromUtcMillis(-1L))
        assertEquals(epoch, Jdn.fromUtcMillis(0L))
        assertEquals(-86_400_000L, (epoch - 1).utcStart())
        assertEquals(86_400_000L, (epoch + 1).utcStart())
    }

    @Test
    fun prayerHoursRoundAndWrapAtMidnight() {
        assertEquals("—", prayerHourLabel(Double.NaN))
        assertEquals("0:00", prayerHourLabel(23.999))
        assertEquals("23:45", prayerHourLabel(-0.25))
        assertEquals("5:03", prayerHourLabel(5.05))
    }

    @Test
    fun shiftsKeepTheirAbbreviationsAndStopAfterTheLastDay() {
        val start = Jdn(Calendar.SHAMSI, 1405, 1, 1)
        val plan = ShiftPlan(start, false, listOf(ShiftWorkRecord("Morning / Night", 2), ShiftWorkRecord("AB", 1)))
        assertEquals(null, plan.title(start - 1))
        assertEquals("M/N", plan.title(start + 1, abbreviated = true))
        assertEquals("AB", plan.title(start + 2, abbreviated = true))
        assertEquals(null, plan.title(start + 3))
        assertEquals("Morning / Night", plan.copy(recurs = true).title(start + 3))
    }

    @Test
    fun monthNavigationClampsLeapDaysAndPreservesElapsedDaysAtTheCutover() {
        val calendar = Calendar.GREGORIAN
        assertEquals(Jdn(calendar, 2025, 2, 28), calendar.shiftMonth(Jdn(calendar, 2024, 2, 29), 12))
        assertEquals(Jdn(calendar, 1582, 10, 15), calendar.shiftMonth(Jdn(calendar, 1582, 9, 5), 1))
    }

    @Test
    fun globeIconsWrapOnlyWhenTheyCrossTheMapSeam() {
        fun centers(x: Float) = buildList {
            drawWrappedBody(Offset(x, 100f), 36f) { add(it) }
        }
        val width = worldMapWidth.toFloat()
        assertEquals(listOf(Offset(10f, 100f), Offset(width + 10f, 100f)), centers(10f))
        assertEquals(listOf(Offset(width - 10f, 100f), Offset(-10f, 100f)), centers(width - 10f))
        assertEquals(listOf(Offset(36f, 100f)), centers(36f))
    }

    @Test
    fun globeFollowsVerticalDragAndLimitsPitch() {
        val limit = PI.toFloat() / 3
        assertEquals(-.25f, globePitch(0f, .25f))
        assertEquals(0f, globePitch(-.25f, -.25f))
        assertEquals(limit, globePitch(0f, -2f))
        assertEquals(-limit, globePitch(0f, 2f))
    }

    @Test
    fun nightMaskAtMidnightUtc() {
        val pixels = Array(60) { IntArray(120) }
        forEachNightPixel(0L, 3) { x, y, alpha -> pixels[y][x] = alpha }
        assertEquals(120, pixels[30][60]) // Greenwich meridian
        assertEquals(0, pixels[30][0]) // opposite meridian
        assertEquals(120, pixels[0][60]) // northern winter
        assertEquals(0, pixels[59][60])
    }

    @Test
    fun astronomyFollowsElapsedTimeAfterDraggingAndAcrossMidnight() {
        val state = CalendarState()
        val day = Jdn(Calendar.GREGORIAN, 2027, 1, 1)
        state.selected = day
        val now = day.utcStart() - 12_600_000L
        val time = AstronomyTime(state, "Asia/Tehran", now)
        time.tick(now + 21 * 60_000L)
        assertEquals(now + 21 * 60_000L, time.longValue)
        time.longValue = now + dayMillis - 1000L
        time.tick(now + 21 * 60_000L + 2000L)
        assertEquals(day + 1, state.selected)
        assertEquals(now + dayMillis + 1000L, time.longValue)
    }

    @Test
    fun zodiacDragAndDatePickerShareOneDay() {
        val state = CalendarState()
        val offset = 12_600_000L
        val time = AstronomyTime(state, "Asia/Tehran")
        val midnight = state.selected.utcStart() - offset
        for (delta in listOf(-1L, 0L, 20 * dayMillis, -35 * dayMillis + 1234)) {
            time.longValue = midnight + delta
            assertEquals(Jdn.fromUtcMillis(midnight + delta + offset), state.selected)
            assertEquals(midnight + delta, time.longValue)
        }
        state.selected += 2
        assertEquals(midnight - 33 * dayMillis + 1234, time.longValue)
    }

    @Test
    fun zodiacDragKeepsDirectionAcrossTheLeftEdge() {
        val turn = 2 * PI.toFloat()
        assertEquals(.1f, zodiacAngleDelta(.1f - turn), .00001f)
        assertEquals(-.1f, zodiacAngleDelta(turn - .1f), .00001f)
        assertEquals(-.1f, zodiacAngleDelta(-.1f))
    }

    @Test
    fun desktopFollowsSystemUnlessOverridden() {
        val state = CalendarState()
        assertEquals(getItem("theme") ?: "system", state.theme)
        state.theme = "system"
        state.systemDark = true
        assertTrue(state.dark)
        state.systemDark = false
        assertFalse(state.dark)
        state.theme = "dark"
        assertTrue(state.dark)
        state.theme = "light"
        state.systemDark = true
        assertFalse(state.dark)
    }

    @Test
    fun shortcutsRespectSearchAndCalendarDirection() {
        val state = CalendarState()
        val day = state.selected
        fun press(key: String, command: Boolean = false) = state.shortcut(key, command, modified = false)
        assertTrue(press("f", command = true))
        assertTrue(state.searching)
        assertFalse(press("ArrowLeft"))
        assertEquals(day, state.selected)
        assertTrue(press("Escape"))
        assertFalse(state.searching)
        assertTrue(press("ArrowLeft"))
        assertEquals(day + if (state.rtl) 1 else -1, state.selected)
        assertTrue(press("y"))
        assertEquals(CalendarView.YearView, state.calendarPage)
        assertTrue(press("Escape"))
        assertEquals(null, state.calendarPage)
    }
}
