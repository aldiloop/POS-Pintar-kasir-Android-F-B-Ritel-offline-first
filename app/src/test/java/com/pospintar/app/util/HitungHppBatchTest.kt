package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** Rumus batch: HPP per porsi = total biaya 1x masak ÷ jumlah porsi. */
class HitungHppBatchTest {

    @Test
    fun `soto 1 panci 150 ribu jadi 20 porsi`() {
        assertEquals(7_500L, hitungHppPerPorsiBatch(150_000, 20))
    }

    @Test
    fun `pembagian tidak bulat dibulatkan setengah ke genap`() {
        // 10.000 / 3 = 3333,33 → 3333.
        assertEquals(3_333L, hitungHppPerPorsiBatch(10_000, 3))
        // 10.001 / 2 = 5000,5 → 5000 (setengah ke genap).
        assertEquals(5_000L, hitungHppPerPorsiBatch(10_001, 2))
    }

    @Test
    fun `porsi nol atau negatif aman nol`() {
        assertEquals(0L, hitungHppPerPorsiBatch(150_000, 0))
        assertEquals(0L, hitungHppPerPorsiBatch(150_000, -5))
    }

    @Test
    fun `total nol atau negatif aman nol`() {
        assertEquals(0L, hitungHppPerPorsiBatch(0, 20))
        assertEquals(0L, hitungHppPerPorsiBatch(-1_000, 20))
    }
}
