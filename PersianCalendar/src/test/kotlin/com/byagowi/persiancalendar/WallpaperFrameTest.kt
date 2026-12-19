package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.service.WallpaperFrames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WallpaperFrameTest {
    @Test
    fun `frames need a visible engine and a sized surface`() {
        val frames = WallpaperFrames()
        assertFalse(frames.active)
        frames.visible = true
        assertFalse(frames.active)
        frames.surfaceReady = true
        assertTrue(frames.active)
        frames.visible = false
        assertFalse(frames.active)
        frames.visible = true
        frames.surfaceReady = false
        assertFalse(frames.active)
        frames.surfaceReady = true
        assertTrue(frames.active)
        frames.destroyed = true
        assertFalse(frames.active)
    }

    @Test
    fun `fast frames last two seconds from the latest interaction`() {
        val frames = WallpaperFrames()
        assertEquals(100L, frames.delayMillis(0))
        frames.interact(100)
        assertEquals(50L, frames.delayMillis(150))
        assertEquals(50L, frames.delayMillis(2099))
        frames.interact(2099)
        assertEquals(50L, frames.delayMillis(4098))
        assertEquals(100L, frames.delayMillis(4099))
    }
}
