package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.ui.astronomy.Zodiac
import com.byagowi.persiancalendar.ui.astronomy.generateMoonInScorpioEntries
import com.byagowi.persiancalendar.utils.CalendarText
import com.byagowi.persiancalendar.utils.MoonInScorpioState
import com.byagowi.persiancalendar.utils.moonInScorpioState
import io.github.persiancalendar.calendar.PersianDate
import kotlin.test.Test
import kotlin.test.assertEquals

class MoonInScorpioTests {
    // Combination of:
    // * Borji: https://github.com/user-attachments/assets/6f236e58-a946-4235-8795-886d062868d0
    // * Falaki: https://github.com/user-attachments/assets/c90873ad-6e0b-4a7f-abeb-ec81a3f55f5f
    // Our Falaki ending angle is a bit higher than Iranian one (268 vs 271) that seems to match better
    // with sources elsewhere
    private val moonInScorpioDaysOf1404 =
        mapOf(
            Jdn(PersianDate(1403, 12, 27)) to MoonInScorpioState.Start(Clock(11.006065277777777)),
            Jdn(PersianDate(1403, 12, 28)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1403, 12, 29)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1403, 12, 30)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1403, 12, 31)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 1, 1)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 1, 2)) to MoonInScorpioState.End(Clock(13.399764166666667)),
            Jdn(PersianDate(1404, 1, 24)) to MoonInScorpioState.Start(Clock(17.399724444444445)),
            Jdn(PersianDate(1404, 1, 25)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 1, 26)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 1, 27)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 1, 28)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 1, 29)) to MoonInScorpioState.End(Clock(20.15809388888889)),
            Jdn(PersianDate(1404, 2, 20)) to MoonInScorpioState.Start(Clock(23.470331666666667)),
            Jdn(PersianDate(1404, 2, 21)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 2, 22)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 2, 23)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 2, 24)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 2, 25)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 2, 26)) to MoonInScorpioState.End(Clock(1.9176055555555556)),
            Jdn(PersianDate(1404, 3, 17)) to MoonInScorpioState.Start(Clock(5.877100555555556)),
            Jdn(PersianDate(1404, 3, 18)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 3, 19)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 3, 20)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 3, 21)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 3, 22)) to MoonInScorpioState.End(Clock(7.848876111111111)),
            Jdn(PersianDate(1404, 4, 13)) to MoonInScorpioState.Start(Clock(13.048908888888889)),
            Jdn(PersianDate(1404, 4, 14)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 4, 15)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 4, 16)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 4, 17)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 4, 18)) to MoonInScorpioState.End(Clock(14.829006388888889)),
            Jdn(PersianDate(1404, 5, 9)) to MoonInScorpioState.Start(Clock(20.91584472222222)),
            Jdn(PersianDate(1404, 5, 10)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 5, 11)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 5, 12)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 5, 13)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 5, 14)) to MoonInScorpioState.End(Clock(22.989675)),
            Jdn(PersianDate(1404, 6, 6)) to MoonInScorpioState.Start(Clock(4.952926111111111)),
            Jdn(PersianDate(1404, 6, 7)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 6, 8)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 6, 9)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 6, 10)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 6, 11)) to MoonInScorpioState.End(Clock(7.693960555555556)),
            Jdn(PersianDate(1404, 7, 2)) to MoonInScorpioState.Start(Clock(12.504638333333334)),
            Jdn(PersianDate(1404, 7, 3)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 7, 4)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 7, 5)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 7, 6)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 7, 7)) to MoonInScorpioState.End(Clock(15.90966)),
            Jdn(PersianDate(1404, 7, 29)) to MoonInScorpioState.Start(Clock(19.202582777777778)),
            Jdn(PersianDate(1404, 7, 30)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 8, 1)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 8, 2)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 8, 3)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 8, 4)) to MoonInScorpioState.End(Clock(22.90885972222222)),
            Jdn(PersianDate(1404, 8, 27)) to MoonInScorpioState.Start(Clock(1.2387016666666666)),
            Jdn(PersianDate(1404, 8, 28)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 8, 29)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 8, 30)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 9, 1)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 9, 2)) to MoonInScorpioState.End(Clock(4.898558055555555)),
            Jdn(PersianDate(1404, 9, 24)) to MoonInScorpioState.Start(Clock(7.352618611111111)),
            Jdn(PersianDate(1404, 9, 25)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 9, 26)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 9, 27)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 9, 28)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 9, 29)) to MoonInScorpioState.End(Clock(10.880463333333333)),
            Jdn(PersianDate(1404, 10, 21)) to MoonInScorpioState.Start(Clock(14.420575833333332)),
            Jdn(PersianDate(1404, 10, 22)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 10, 23)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 10, 24)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 10, 25)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 10, 26)) to MoonInScorpioState.End(Clock(17.780451111111113)),
            Jdn(PersianDate(1404, 11, 18)) to MoonInScorpioState.Start(Clock(22.71645138888889)),
            Jdn(PersianDate(1404, 11, 19)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 11, 20)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 11, 21)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 11, 22)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 11, 23)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 11, 24)) to MoonInScorpioState.End(Clock(1.7442277777777777)),
            Jdn(PersianDate(1404, 12, 16)) to MoonInScorpioState.Start(Clock(7.52313)),
            Jdn(PersianDate(1404, 12, 17)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 12, 18)) to MoonInScorpioState.Borji,
            Jdn(PersianDate(1404, 12, 19)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 12, 20)) to MoonInScorpioState.Falaki,
            Jdn(PersianDate(1404, 12, 21)) to MoonInScorpioState.End(Clock(10.143050555555556)),
        )

    @Test
    fun `moon in scorpio calculation correctness`() {
        run {
            val from = Jdn(PersianDate(1403, 12, 25))
            val to = Jdn(PersianDate(1405, 1, 1))
            (from..to)
        }.forEach { jdn ->
            assertEquals(
                moonInScorpioDaysOf1404[jdn],
                moonInScorpioState(jdn, setIranTime = true),
                "${jdn.toPersianDate()}",
            )
        }
    }

    @Test
    fun `Test generateMoonInScorpioEntries`() {
        // Should more or less match the links
        // https://github.com/user-attachments/assets/6f236e58-a946-4235-8795-886d062868d0
        run {
            val entries = generateMoonInScorpioEntries(
                1404, Zodiac.SCORPIO.tropicalRange, true, Calendar.SHAMSI, Jdn(2460000L), CalendarText(),
            )
            assertEquals(13, entries.size)
        }
        // https://github.com/user-attachments/assets/c90873ad-6e0b-4a7f-abeb-ec81a3f55f5f
        run {
            val entries = generateMoonInScorpioEntries(
                1404, Zodiac.SCORPIO.iauRange, true, Calendar.SHAMSI, Jdn(2460000L), CalendarText(),
            )
            assertEquals(14, entries.size)
        }
    }
}
