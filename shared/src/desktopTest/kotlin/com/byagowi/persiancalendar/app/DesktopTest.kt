package com.byagowi.persiancalendar.app

import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.days
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopTest {
    @Test
    fun localeAliasesResolveSharedStringsAndPlurals() = runBlocking {
        val original = Locale.getDefault()
        try {
            for (code in listOf("in", "id", "kmr", "ku")) {
                Locale.setDefault(Locale.forLanguageTag(code))
                val indonesian = code == "in" || code == "id"
                assertEquals(if (indonesian) "Kalender" else "Rojhejmêr", getString(Res.string.calendar))
                assertEquals(if (indonesian) "2 hari" else "2 roj", getPluralString(Res.plurals.days, 2, "2"))
            }
        } finally {
            Locale.setDefault(original)
        }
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
