package com.byagowi.persiancalendar.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.use
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CalendarLayoutTest {
    @Test
    fun scheduleDayReturnsToCalendar() = checkDaySelection(CalendarView.Schedule)

    @Test
    fun monthDayReturnsToCalendar() = checkDaySelection(CalendarView.MonthView)

    @OptIn(ExperimentalComposeUiApi::class)
    private fun checkDaySelection(view: CalendarView) {
        val state = CalendarState()
        state.selected -= (state.selected on state.mainCalendar).dayOfMonth - 1
        val day = state.selected + 1
        state.showDeviceEvents = true
        state.deviceEvents = mapOf(day to listOf(DeviceEvent("Meeting", null) {}))
        state.openCalendarView(view)
        ImageComposeScene(540, 600) { CalendarApp(state) }.use { scene ->
            repeat(20) { scene.render(it * 16_000_000L).close() }
            assertTrue(state.visibleEventsDay != null)
            val target = scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = false) }
                .first { day.label(state.mainCalendar) in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
            val point = target.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = 320L, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = 336L, type = PointerType.Touch)
            repeat(20) { scene.render((it + 22) * 16_000_000L).close() }
            assertEquals(day, state.selected)
            assertEquals(null, state.visibleEventsDay)
            assertEquals(null, state.calendarPage)
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun shortCalendarScrollsWithoutTriggeringTheGridShortcut() {
        val state = CalendarState()
        val day = state.selected
        ImageComposeScene(540, 390) { CalendarApp(state) }.use { scene ->
            var time = 0L
            fun frame() {
                time += 16
                scene.render(time * 1_000_000).close()
            }
            fun tabTop() = scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }
                .first { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
                .positionInRoot.y
            repeat(20) { frame() }
            val initial = tabTop()
            fun touch(type: PointerEventType, y: Float) {
                scene.sendPointerEvent(type, Offset(200f, y), timeMillis = time, type = PointerType.Touch)
                frame()
            }
            touch(PointerEventType.Press, 220f)
            repeat(8) { touch(PointerEventType.Move, 200f - it * 20f) }
            touch(PointerEventType.Release, 60f)
            repeat(30) { frame() }
            val afterDrag = tabTop()
            assertTrue(afterDrag < initial - 80f)
            scene.sendPointerEvent(
                PointerEventType.Scroll,
                position = Offset(200f, 110f),
                scrollDelta = Offset(0f, -6f),
                timeMillis = time,
            )
            repeat(30) { frame() }
            assertTrue(tabTop() > afterDrag + 40f)
            assertEquals(day, state.selected)
            assertEquals(null, state.calendarPage)
        }
    }
}
