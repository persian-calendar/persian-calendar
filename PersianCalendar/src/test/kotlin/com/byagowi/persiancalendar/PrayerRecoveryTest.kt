package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.utils.shouldRecoverPrayer
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class PrayerRecoveryTest {
    @Test
    fun `wake up recovers only a previously scheduled occurrence within the grace period`() {
        val trigger = 123456789L
        val deadline = trigger + 15.minutes.inWholeMilliseconds
        assertTrue(shouldRecoverPrayer(trigger, trigger, trigger))
        assertTrue(shouldRecoverPrayer(trigger, trigger, deadline))
        assertFalse(shouldRecoverPrayer(trigger, trigger, deadline + 1))
        assertFalse(shouldRecoverPrayer(trigger, trigger, trigger - 1))
        assertFalse(shouldRecoverPrayer(trigger, null, deadline))
        assertFalse(shouldRecoverPrayer(trigger, trigger + 1, deadline))
    }
}
