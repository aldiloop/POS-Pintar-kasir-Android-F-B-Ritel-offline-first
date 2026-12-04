package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RupiahFormatterTest {
    @Test fun formatDasar() {
        assertEquals("Rp0", RupiahFormatter.format(0))
        assertEquals("Rp500", RupiahFormatter.format(500))
        assertEquals("Rp1.000", RupiahFormatter.format(1_000))
        assertEquals("Rp12.500", RupiahFormatter.format(12_500))
        assertEquals("Rp125.000", RupiahFormatter.format(125_000))
        assertEquals("Rp1.250.000", RupiahFormatter.format(1_250_000))
        assertEquals("-Rp5.000", RupiahFormatter.format(-5_000))
    }

    @Test fun formatEkstrem() {
        assertEquals("Rp9.223.372.036.854.775.807", RupiahFormatter.format(Long.MAX_VALUE))
        assertEquals("-Rp9.223.372.036.854.775.808", RupiahFormatter.format(Long.MIN_VALUE))
    }

    @Test fun ringkas() {
        assertEquals("0", RupiahFormatter.ringkas(0))
        assertEquals("999", RupiahFormatter.ringkas(999))
        assertEquals("1 rb", RupiahFormatter.ringkas(1_000))
        assertEquals("12,5 rb", RupiahFormatter.ringkas(12_500))
        assertEquals("1,2 jt", RupiahFormatter.ringkas(1_200_000))
        assertEquals("1,3 jt", RupiahFormatter.ringkas(1_250_000))
        assertEquals("1 jt", RupiahFormatter.ringkas(999_950))
        assertEquals("25 jt", RupiahFormatter.ringkas(25_000_000))
        assertEquals("1,5 M", RupiahFormatter.ringkas(1_500_000_000))
        assertEquals("-2 jt", RupiahFormatter.ringkas(-2_000_000))
    }

    @Test fun parse() {
        assertEquals(12_500L, RupiahFormatter.parse("Rp12.500"))
        assertEquals(12_500L, RupiahFormatter.parse("12500"))
        assertEquals(12_500L, RupiahFormatter.parse("Rp 12.500"))
        assertNull(RupiahFormatter.parse(""))
        assertNull(RupiahFormatter.parse("abc"))
    }
}
