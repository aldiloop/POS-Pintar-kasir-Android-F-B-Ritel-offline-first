package com.pospintar.app.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * F4: saran nominal cepat di checkout tunai = pecahan tetap + pembulatan sisa ke atas
 * (kelipatan 5.000/10.000/50.000/100.000), urut naik, tanpa duplikat, tanpa nilai = sisa.
 */
class NominalCepatTest {

    @Test
    fun contohSisa37500() {
        assertEquals(listOf(10_000L, 20_000L, 40_000L, 50_000L, 100_000L), saranNominalCepat(37_500))
    }

    @Test
    fun sisaKelipatanPas50000TidakMemuatSisa() {
        assertEquals(listOf(10_000L, 20_000L, 55_000L, 60_000L, 100_000L), saranNominalCepat(50_000))
    }

    @Test
    fun sisaKelipatanPas100000() {
        assertEquals(listOf(10_000L, 20_000L, 50_000L, 105_000L, 110_000L, 150_000L, 200_000L), saranNominalCepat(100_000))
    }

    @Test
    fun sisaKecil3000MemuatPembulatan5000() {
        val hasil = saranNominalCepat(3_000)
        assertEquals(listOf(5_000L, 10_000L, 20_000L, 50_000L, 100_000L), hasil)
    }

    @Test
    fun sisaNolHanyaPecahanTetap() {
        assertEquals(listOf(10_000L, 20_000L, 50_000L, 100_000L), saranNominalCepat(0))
    }

    @Test
    fun urutNaikTanpaDuplikatDanTidakMemuatSisa() {
        for (sisa in listOf(1L, 4_999L, 5_000L, 12_345L, 37_500L, 99_999L, 100_000L, 123_456L, 1_250_000L)) {
            val hasil = saranNominalCepat(sisa)
            assertEquals("urut naik untuk $sisa", hasil.sorted(), hasil)
            assertEquals("tanpa duplikat untuk $sisa", hasil.distinct(), hasil)
            assertFalse("tidak memuat sisa $sisa", sisa in hasil)
            assertTrue("semua > 0 untuk $sisa", hasil.all { it > 0 })
            val pembulatan = hasil - CheckoutViewModel.NOMINAL_CEPAT.toSet()
            assertTrue("pembulatan > sisa untuk $sisa", pembulatan.all { it > sisa })
            assertTrue("pecahan tetap tetap ada untuk $sisa", hasil.containsAll(CheckoutViewModel.NOMINAL_CEPAT - sisa))
        }
    }

    @Test
    fun sisaSangatBesarTidakOverflow() {
        for (sisa in listOf(Long.MAX_VALUE, Long.MAX_VALUE - 1, Long.MAX_VALUE - 100_000L, Long.MAX_VALUE - 5_000L)) {
            val hasil = saranNominalCepat(sisa)
            assertTrue("semua > 0 untuk $sisa", hasil.all { it > 0 })
            val pembulatan = hasil - CheckoutViewModel.NOMINAL_CEPAT.toSet()
            assertTrue("pembulatan > sisa untuk $sisa", pembulatan.all { it > sisa })
        }
    }
}
