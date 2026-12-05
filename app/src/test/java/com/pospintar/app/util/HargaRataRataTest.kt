package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Harga rata-rata tertimbang pembelian bahan + food cost %. */
class HargaRataRataTest {

    @Test
    fun `stok kosong memakai harga beli baru`() {
        assertEquals(55L, hitungHargaRataRata(0.0, 60, 2000.0, 55.0))
    }

    @Test
    fun `rata-rata tertimbang stok lama dan beli baru`() {
        // (5000 gram × Rp60 + 2000 gram × Rp50) / 7000 gram = 57,14 → 57.
        assertEquals(57L, hitungHargaRataRata(5000.0, 60, 2000.0, 50.0))
    }

    @Test
    fun `qty beli nol harga tidak berubah`() {
        assertEquals(60L, hitungHargaRataRata(5000.0, 60, 0.0, 50.0))
    }

    @Test
    fun `harga beli pecahan dibulatkan ke Rupiah terdekat`() {
        // (100 × 100 + 100 × 101) / 200 = 100,5 → 100 (setengah ke genap).
        assertEquals(100L, hitungHargaRataRata(100.0, 100, 100.0, 101.0))
    }

    @Test
    fun `pembelian kedua memakai harga rata-rata sebelumnya sebagai dasar`() {
        // Stok 7000 gram @57 lalu beli 3000 gram @60:
        // (7000×57 + 3000×60) / 10000 = 57,9 → 58.
        assertEquals(58L, hitungHargaRataRata(7000.0, 57, 3000.0, 60.0))
    }

    @Test
    fun `food cost persen dari omzet dan hpp`() {
        assertEquals(30.0, hitungFoodCostPersen(100_000, 30_000)!!, 0.001)
        assertEquals(25.0, hitungFoodCostPersen(200_000, 50_000)!!, 0.001)
        assertNull(hitungFoodCostPersen(0, 10_000))
        assertNull(hitungFoodCostPersen(0, 0))
    }

    @Test
    fun `status food cost sesuai ambang 30 dan 35 persen`() {
        assertEquals(StatusFoodCost.AMAN, statusFoodCost(29.9))
        assertEquals(StatusFoodCost.AMAN, statusFoodCost(30.0))
        assertEquals(StatusFoodCost.WASPADA, statusFoodCost(30.1))
        assertEquals(StatusFoodCost.WASPADA, statusFoodCost(35.0))
        assertEquals(StatusFoodCost.TERLALU_TINGGI, statusFoodCost(35.1))
    }

    @Test
    fun `format persen memakai koma dan membuang nol belakang`() {
        assertEquals("27,5%", formatPersen(27.5))
        assertEquals("30%", formatPersen(30.0))
        assertEquals("0%", formatPersen(0.0))
        assertEquals("33,3%", formatPersen(33.333))
    }
}
