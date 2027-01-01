package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.utils.PrayerSchedule
import io.github.persiancalendar.praytimes.AsrMethod
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PrayerScheduleTest {
    private val schedule =
        PrayerSchedule(
            Jdn(2460000L), "UTC", 0, Coordinates(43.0, -80.0, 0.0),
            setOf(PrayTime.FAJR), 0L, CalculationMethod.MWL, AsrMethod.Standard,
            HighLatitudesMethod.NightMiddle, CalculationMethod.MWL.defaultMidnight, true,
        )

    @Test
    fun `same day wake reuses alarms but cold start and clock changes replace them`() {
        assertTrue(schedule.needsRefresh(null, 100L))
        assertFalse(schedule.copy().needsRefresh(schedule, 100L))
        assertTrue(schedule.needsRefresh(schedule, 100L, force = true))
    }

    @Test
    fun `same day refresh replaces a consumed alarm even when inputs match`() {
        val installed = schedule.copy().apply { nextTriggerMillis = 100L }
        assertFalse(schedule.needsRefresh(installed, 99L))
        assertTrue(schedule.needsRefresh(installed, 100L))
        assertTrue(schedule.needsRefresh(installed, 101L))
    }

    @Test
    fun `changes to alarm inputs invalidate the schedule`() {
        listOf(
            schedule.copy(day = schedule.day + 1),
            schedule.copy(zone = "Europe/London"),
            schedule.copy(offset = 3600000),
            schedule.copy(location = null),
            schedule.copy(prayers = emptySet()),
            schedule.copy(gapMillis = 60000L),
            schedule.copy(method = CalculationMethod.ISNA),
            schedule.copy(exactAccess = false),
        ).forEach { assertTrue(it.needsRefresh(schedule, 100L)) }
    }
}
