package com.byagowi.persiancalendar.app

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.athan
import com.byagowi.persiancalendar.shared.generated.resources.day_view
import com.byagowi.persiancalendar.shared.generated.resources.location
import com.byagowi.persiancalendar.shared.generated.resources.spaced_and
import com.byagowi.persiancalendar.shared.generated.resources.week_view
import com.byagowi.persiancalendar.ui.calendar.CalendarDetails
import com.byagowi.persiancalendar.ui.calendar.DetailsTab
import com.byagowi.persiancalendar.ui.calendar.PrayerTimeGrid
import com.byagowi.persiancalendar.ui.common.CalendarProgress
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CalendarLayoutTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun detailTabsStayCenteredInBothLayoutDirections() {
        val width = 504
        for (direction in LayoutDirection.entries) {
            ImageComposeScene(width, 160) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Column { CalendarDetails(DetailsTab.entries, DetailsTab.Calendar, {}) {} }
                }
            }.use { scene ->
                scene.render().close()
                val tabs =
                    scene.semanticsOwners
                        .flatMap { it.getAllSemanticsNodes(true) }
                        .filter { SemanticsProperties.Selected in it.config }
                assertEquals(3, tabs.size)
                val left = tabs.minOf { it.boundsInRoot.left }
                val right = tabs.maxOf { it.boundsInRoot.right }
                assertEquals(left, width - right, 1f, direction.name)
            }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun historicalDateFollowsExpansionAndAncientEvents() {
        val state =
            CalendarState().apply {
                selected = Jdn(Calendar.SHAMSI, 1405, 10, 11)
                eventGroups = emptySet()
                zodiac = true
            }
        ImageComposeScene(530, 970) { CalendarApp(state) }.use { scene ->
            var frame = 0L

            fun showsHistoricalDate(): Boolean {
                repeat(40) { scene.render(frame++ * 16_000_000L).close() }
                return scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(false) }.any { node ->
                    node.config
                        .getOrNull(SemanticsProperties.Text)
                        .orEmpty()
                        .any { "سروش و دی ماه" in it.text }
                }
            }
            assertTrue(!showsHistoricalDate())
            state.expanded = true
            assertTrue(showsHistoricalDate())
            state.expanded = false
            state.eventGroups = setOf(EventGroup.Ancient)
            assertTrue(showsHistoricalDate())
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun singleCalendarCanOpenMonthAndWeekViews() {
        val state = CalendarState().apply { calendarOrder = listOf(mainCalendar) }
        ImageComposeScene(540, 800) { CalendarApp(state) }.use { scene ->
            var frame = 0L
            repeat(3) { step ->
                if (step == 1) state.openCalendarView(CalendarView.MonthView)
                if (step == 2) state.openCalendarView(CalendarView.WeekView)
                repeat(40) { scene.render(frame++ * 16_000_000L).close() }
            }
            assertEquals(listOf(state.mainCalendar), state.calendarOrder)
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun yearViewOpensTheChosenMonth() {
        val state = CalendarState()
        val calendar = state.mainCalendar
        val selected = state.selected on calendar
        val month = if (selected.month == 1) 2 else 1
        val target = Jdn(calendar, selected.year, month, 1)
        state.openCalendarView(CalendarView.YearView)
        ImageComposeScene(540, 800) { CalendarApp(state) }.use { scene ->
            var frame = 0L

            fun settle() = repeat(40) { scene.render(frame++ * 16_000_000L).close() }
            settle()
            val title = (target on calendar).monthName() + " " + selected.year.num()
            val point =
                scene.semanticsOwners
                    .flatMap { it.getAllSemanticsNodes(false) }
                    .first { node ->
                        node.config
                            .getOrNull(SemanticsProperties.Text)
                            .orEmpty()
                            .any { it.text == title }
                    }.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = frame * 16, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = ++frame * 16, type = PointerType.Touch)
            settle()
            assertEquals(target, state.selected)
            assertEquals(null, state.calendarPage)
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun calendarProgressExpandsAndCollapsesVertically() {
        val state = CalendarState()
        val expanded = mutableStateOf(false)
        ImageComposeScene(500, 300) {
            Column {
                CalendarProgress(state.selected, state.mainCalendar, state.weekStart, numeral, ": ", expanded.value)
            }
        }.use { scene ->
            var frame = 0L

            fun render() =
                List(50) {
                    scene.render(frame++ * 16_000_000L).close()
                    scene.semanticsOwners
                        .flatMap { it.getAllSemanticsNodes(false) }
                        .firstOrNull { node ->
                            node.config
                                .getOrNull(SemanticsProperties.ContentDescription)
                                .orEmpty()
                                .any { it.endsWith(" / 7") }
                        }?.boundsInRoot
                }.filterNotNull()
            render()
            expanded.value = true
            val opening = render()
            val full = opening.last()
            expanded.value = false
            for (frames in listOf(opening, render())) {
                val partial = frames.filter { it.height > 0 && it.height < full.height }
                assertTrue(partial.isNotEmpty())
                partial.forEach {
                    assertEquals(full.left, it.left)
                    assertEquals(full.right, it.right)
                }
            }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun settingsSlidesHorizontallyOnCompactScreensAndVerticallyInSplitView() {
        for (width in listOf(500, 1000)) {
            val state = CalendarState()
            state.updateRoute("settings")
            var title = ""
            var incoming = ""
            ImageComposeScene(width, 700) {
                incoming = stringResource(Res.string.location)
                title = incoming + stringResource(Res.string.spaced_and) +
                    stringResource(Res.string.athan)
                CalendarApp(state)
            }.use { scene ->
                var frame = 0L

                fun render(count: Int) = repeat(count) { scene.render(frame++ * 16_000_000L).close() }
                render(25)

                fun label(text: String) =
                    scene.semanticsOwners
                        .flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }
                        .first { node ->
                            node.config
                                .getOrNull(SemanticsProperties.Text)
                                .orEmpty()
                                .any { it.text == text }
                        }
                val point = label(title).boundsInRoot.center
                scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = frame * 16, type = PointerType.Touch)
                scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = ++frame * 16, type = PointerType.Touch)
                render(5)
                assertEquals(width == 1000, state.locationSettings)
                val entering = label(incoming).boundsInRoot
                render(60)
                assertTrue(state.locationSettings)
                val settled = label(incoming).boundsInRoot
                if (width == 1000) {
                    assertEquals(settled.left, entering.left)
                    assertTrue(entering.top > settled.top)
                }
            }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun weekAndDaySwitchInPlaceWithoutChangingSelection() {
        val state = CalendarState()
        val day = state.selected
        state.openCalendarView(CalendarView.WeekView)
        var week = ""
        var single = ""
        ImageComposeScene(540, 540) {
            single = stringResource(Res.string.day_view)
            week = stringResource(Res.string.week_view)
            CalendarApp(state)
        }.use { scene ->
            var frame = 0L

            fun settle() = repeat(50) { scene.render(frame++ * 16_000_000L).close() }

            fun button(title: String) =
                scene.semanticsOwners
                    .flatMap { it.getAllSemanticsNodes(true) }
                    .first { title in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
            settle()
            for (title in listOf(single, week)) {
                val point = button(title).boundsInRoot.center
                scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = frame * 16, type = PointerType.Touch)
                scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = ++frame * 16, type = PointerType.Touch)
                settle()
            }
            assertTrue(button(single).boundsInRoot.width > 0)
            assertEquals(day, state.selected)
            assertEquals(CalendarView.WeekView, state.calendarPage)
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun navigationKeepsTheOutgoingScreenOnlyDuringTheTransition() {
        val state = CalendarState()
        ImageComposeScene(500, 720) { CalendarApp(state) }.use { scene ->
            var frame = 0L

            fun render(count: Int) {
                repeat(count) { scene.render(frame++ * 16_000_000L).close() }
            }

            fun hasCalendarTabs() =
                scene.semanticsOwners.any { owner ->
                    owner.getAllSemanticsNodes(mergingEnabled = false).any {
                        it.config.getOrNull(SemanticsProperties.Role) == Role.Tab
                    }
                }
            render(30)
            assertTrue(hasCalendarTabs())
            state.updateRoute("compass")
            render(3)
            assertTrue(hasCalendarTabs())
            render(60)
            assertTrue(!hasCalendarTabs())
            for (path in listOf("compass/level", "compass", "compass/map", "astronomy", "astronomy/map", "astronomy", "calendar")) {
                state.updateRoute(path)
                render(45)
            }
            assertTrue(hasCalendarTabs())
            // Let the spring on the returning calendar surface settle before disposing the scene.
            render(90)
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun prayerMovesBetweenRowsDuringExpansionAndCollapse() {
        val state = CalendarState()
        val times = state.timesAt(state.selected)
        val expanded = mutableStateOf(false)
        ImageComposeScene(490, 400) {
            PrayerTimeGrid(
                expanded.value, times, isJafari = true, currentHour = null, landscape = false,
                showAthan = false, nextColor = Color.Blue, format = { if (it == times.dhuhr) "Noon" else "-" },
            )
        }.use { scene ->
            var frame = 0L

            fun positions() =
                List(60) {
                    scene.render(frame++ * 16_000_000L).close()
                    scene.semanticsOwners
                        .flatMap { it.getAllSemanticsNodes(mergingEnabled = false) }
                        .filter {
                            it.config
                                .getOrNull(SemanticsProperties.Text)
                                ?.singleOrNull()
                                ?.text == "Noon"
                        }.map { it.positionInRoot.y }
                }
            val top = positions().last().single()
            expanded.value = true
            val opening = positions()
            val bottom = opening.last().single()
            assertTrue(bottom > top)
            assertTrue(opening.flatten().any { it > top + 1 && it < bottom - 1 })
            expanded.value = false
            val closing = positions()
            assertTrue(closing.flatten().any { it > top + 1 && it < bottom - 1 })
            assertEquals(top, closing.last().single())
        }
    }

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
            val target =
                scene.semanticsOwners
                    .flatMap { it.getAllSemanticsNodes(mergingEnabled = false) }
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

            fun tabTop() =
                scene.semanticsOwners
                    .flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }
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
