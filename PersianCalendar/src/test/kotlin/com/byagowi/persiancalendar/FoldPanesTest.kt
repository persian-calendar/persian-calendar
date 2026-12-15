package com.byagowi.persiancalendar

import androidx.compose.ui.geometry.Rect
import com.byagowi.persiancalendar.ui.utils.FoldSplit
import com.byagowi.persiancalendar.ui.utils.foldSplit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FoldPanesTest {
    private val content = Rect(24f, 90f, 1024f, 800f)

    @Test
    fun bookPostureRespectsTheStartEdgeAndHingeWidth() {
        val hinge = Rect(424f, 0f, 444f, 800f)
        assertEquals(FoldSplit(400f, 20f), foldSplit(content, hinge, vertical = true, rtl = false))
        assertEquals(FoldSplit(580f, 20f), foldSplit(content, hinge, vertical = true, rtl = true))
    }

    @Test
    fun tabletopAccountsForTheToolbarAndSupportsZeroWidthFolds() {
        val crease = Rect(0f, 400f, 1024f, 400f)
        assertEquals(FoldSplit(310f, 0f), foldSplit(content, crease, vertical = false, rtl = true))
    }

    @Test
    fun ignoresStaleBoundsDuringRotation() {
        assertNull(foldSplit(content, Rect(0f, 30f, 1024f, 50f), vertical = false, rtl = false))
    }
}
