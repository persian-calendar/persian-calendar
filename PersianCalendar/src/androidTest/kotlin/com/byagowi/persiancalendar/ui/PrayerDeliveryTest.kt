package com.byagowi.persiancalendar.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.utils.claimPrayer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

class PrayerDeliveryTest {
    @Test
    fun concurrentDeliveriesClaimOneOccurrence() {
        val context = checkNotNull(ApplicationProvider.getApplicationContext<Context>())
        val name = checkNotNull(UUID.randomUUID()).toString()
        val state = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        val pool = checkNotNull(Executors.newFixedThreadPool(2))
        val start = CountDownLatch(1)
        val outcome =
            runCatching {
                val results =
                    List(2) {
                        pool.submit<Boolean> {
                            start.await()
                            claimPrayer(state, state, PrayTime.FAJR, Jdn(2460000L))
                        }
                    }
                start.countDown()
                assertEquals(1, results.count { it.get() == true })
            }
        pool.shutdownNow()
        context.deleteSharedPreferences(name)
        outcome.getOrThrow()
    }
}
