package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Kalkulator Harga Jual: markup, margin kotor/bersih, harga saran. */
class HargaJualTest {

    @Test
    fun `markup 100 persen dari hpp 9500 jadi 19000`() {
        assertEquals(19000L, hargaDariMarkup(9500, 100.0))
    }

    @Test
    fun `margin bersih 50 persen dari hpp 9500 jadi 19000`() {
        assertEquals(19000L, hargaDariMarginBersih(9500, 0, 50.0))
    }

    @Test
    fun `margin bersih memperhitungkan biaya lain`() {
        // Modal 9500 + 500 = 10000; margin 50% → 10000 / 0,5 = 20000.
        assertEquals(20000L, hargaDariMarginBersih(9500, 500, 50.0))
    }

    @Test
    fun `harga saran dibulatkan ke atas ke 500`() {
        // 9500 + markup 10% = 10450 → 10500.
        assertEquals(10500L, hargaDariMarkup(9500, 10.0))
        // Sudah kelipatan 500 tidak berubah.
        assertEquals(19000L, hargaDariMarkup(9500, 100.0))
        assertEquals(0L, bulatkanKe500Naik(0))
        assertEquals(500L, bulatkanKe500Naik(1))
        assertEquals(500L, bulatkanKe500Naik(500))
        assertEquals(1000L, bulatkanKe500Naik(501))
    }

    @Test
    fun `margin dan markup dari harga`() {
        // Harga 20000, HPP 9500: margin kotor 52,5%; markup 110,5% (10500/9500).
        assertEquals(52.5, marginKotorDariHarga(9500, 20000)!!, 0.001)
        assertEquals(110.526, markupDariHarga(9500, 20000)!!, 0.001)
        // Margin bersih dengan biaya lain 500: (20000 − 9500 − 500) / 20000 = 50%.
        assertEquals(50.0, marginBersihDariHarga(9500, 20000, 500)!!, 0.001)
        // Laba per pcs 20000 − 9500 − 500 = 10000.
        assertEquals(10000L, labaPerPcs(9500, 20000, 500))
    }

    @Test
    fun `masukan tidak valid menghasilkan nol atau null`() {
        assertEquals(0L, hargaDariMarkup(0, 100.0))
        assertEquals(0L, hargaDariMarkup(9500, -10.0))
        assertEquals(0L, hargaDariMarginBersih(9500, 0, 100.0))
        assertEquals(0L, hargaDariMarginBersih(9500, 0, 120.0))
        assertEquals(0L, hargaDariMarginBersih(0, 0, 50.0))
        assertNull(markupDariHarga(0, 20000))
        assertNull(markupDariHarga(9500, 0))
        assertNull(marginKotorDariHarga(9500, 0))
        assertNull(marginBersihDariHarga(9500, 0, 500))
    }
}
