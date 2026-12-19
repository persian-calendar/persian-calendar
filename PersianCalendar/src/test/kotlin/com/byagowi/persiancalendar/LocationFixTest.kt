package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.ui.settings.locationathan.location.LocationFix
import io.github.persiancalendar.praytimes.Coordinates
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class LocationFixTest {
    @Test
    fun `ignore stale or less accurate fixes until the current fix expires`() {
        val gps = LocationFix(Coordinates(35.0, 51.0, 0.0), 5f, 10.seconds.inWholeNanoseconds)
        val network = LocationFix(Coordinates(35.1, 51.1, 0.0), 500f, 15.seconds.inWholeNanoseconds)
        assertTrue(gps.improves(null))
        assertFalse(network.improves(gps))
        assertFalse(gps.improves(network))
        assertFalse(gps.copy(elapsedNanos = network.elapsedNanos).improves(gps))
        assertTrue(network.copy(accuracy = 3f).improves(gps))
        assertTrue(network.copy(elapsedNanos = 130.seconds.inWholeNanoseconds).improves(gps))
    }
}
