package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.ui.compass.compassDegrees
import com.byagowi.persiancalendar.ui.compass.isNearToDegree
import com.byagowi.persiancalendar.ui.compass.smoothAzimuth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CompassTests {
    @Test
    fun invalidHeadingsAreIgnored() {
        for (invalid in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertNull(compassDegrees(invalid))
            assertEquals(42f, smoothAzimuth(invalid, 42f))
        }
        assertEquals(0, compassDegrees(359.6f))
        assertEquals(359, compassDegrees(-1f))
    }

    @Test
    fun headingCrossesNorthInBothDirections() {
        assertEquals(359.85f, smoothAzimuth(359f, 0f), .001f)
        assertEquals(359.3f, smoothAzimuth(1f, 359f), .001f)
        assertEquals(.7f, smoothAzimuth(359f, 1f), .001f)
    }

    @Test
    fun rotatedSensorReadingsConverge() {
        var heading = 0f
        repeat(1000) { heading = smoothAzimuth(350f + 270f, heading) }
        assertEquals(260f, heading, .001f)
    }

    @Test
    fun announcementsUseTheShortestArcAfterDisplayRotation() {
        for (rotation in 0..270 step 90) {
            for (reading in 0..<360) {
                val angle = reading + rotation
                for (target in listOf(0, 90, 180, 270, 317)) {
                    val distance = (angle - target).mod(360)
                    assertEquals(distance < 3 || distance > 357, isNearToDegree(target.toFloat(), angle.toFloat()))
                }
            }
        }
        assertTrue(isNearToDegree(0f, -721f))
        assertFalse(isNearToDegree(0f, Float.POSITIVE_INFINITY))
    }

    @Test
    fun `isNearToDegree correctness`() {
        assertTrue(isNearToDegree(360f, 1f))
        assertTrue(isNearToDegree(1f, 360f))

        assertTrue(isNearToDegree(2f, 360f))
        assertFalse(isNearToDegree(3f, 360f))

        assertTrue(isNearToDegree(360f, 2f))
        assertFalse(isNearToDegree(360f, 3f))

        assertTrue(isNearToDegree(180f, 181f))
        assertTrue(isNearToDegree(180f, 182f))
        assertFalse(isNearToDegree(180f, 183f))
        assertFalse(isNearToDegree(180f, 184f))

        assertTrue(isNearToDegree(181f, 180f))
        assertTrue(isNearToDegree(182f, 180f))
        assertFalse(isNearToDegree(183f, 180f))
        assertFalse(isNearToDegree(184f, 180f))
    }
}
