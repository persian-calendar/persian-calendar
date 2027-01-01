package com.byagowi.persiancalendar

import io.github.persiancalendar.equinox.Equinox
import kotlin.test.Test
import kotlin.test.assertEquals

class EquinoxTests {
    @Test
    fun doesNotThrowAcrossExtendedRange() {
        (-2000..10000).forEach {
            Equinox.NorthwardEquinox of it
            Equinox.NorthernSolstice of it
            Equinox.SouthwardEquinox of it
            Equinox.SouthernSolstice of it
        }
    }

    @Test
    fun test_other_equinoxes() {
        assertEquals(1584676176971, Equinox.NorthwardEquinox of 2020)
        assertEquals(1592689420448, Equinox.NorthernSolstice of 2020)
        assertEquals(1600781439124, Equinox.SouthwardEquinox of 2020)
        assertEquals(1608544940426, Equinox.SouthernSolstice of 2020)
    }
}
