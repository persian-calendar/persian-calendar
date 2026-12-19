package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.service.brownNoiseSamples
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BrownNoiseTest {
    @Test
    fun tenSecondsOfContinuousMonoSamples() {
        val samples = brownNoiseSamples(Random(42))
        assertEquals(220_500, samples.size)
        assertTrue(samples.any { it > 0 } && samples.any { it < 0 })
        // The filter changes by at most 0.04 of full scale per step.
        for (i in 1..<samples.size) {
            assertTrue(abs(samples[i] - samples[i - 1]) <= 1311)
        }
    }
}
