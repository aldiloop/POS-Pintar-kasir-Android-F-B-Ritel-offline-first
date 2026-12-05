package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** HPP total 1 porsi = biaya bahan + tenaga kerja + overhead (hitungHppTotal). */
class HitungHppTotalTest {

    @Test
    fun `HPP total Ayam Geprek demo sama dengan 11500`() {
        // Bahan 9.500 (lihat HitungHppTest) + tenaga kerja 1.000 + overhead 1.000.
        assertEquals(11_500L, hitungHppTotal(9_500, 1_000, 1_000))
    }

    @Test
    fun `komponen nol tetap dihitung`() {
        assertEquals(9_500L, hitungHppTotal(9_500, 0, 0))
        assertEquals(1_000L, hitungHppTotal(0, 1_000, 0))
        assertEquals(0L, hitungHppTotal(0, 0, 0))
    }

    @Test
    fun `komponen negatif dijepit ke nol`() {
        assertEquals(9_500L, hitungHppTotal(9_500, -500, -200))
        assertEquals(0L, hitungHppTotal(-100, -100, -100))
    }
}
