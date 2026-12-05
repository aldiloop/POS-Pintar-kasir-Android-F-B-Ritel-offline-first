package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Simulasi Hitung HPP: target porsi, kebutuhan belanja, simulasi promo. */
class HitungHppSimulasiTest {

    @Test
    fun `target laba 100 ribu dengan laba 10500 per porsi butuh 10 porsi`() {
        // 100000 / 10500 = 9,52… → dibulatkan ke atas jadi 10.
        assertEquals(10L, porsiUntukTargetLaba(100_000, 10_500))
    }

    @Test
    fun `target laba pas habis dibagi tidak dibulatkan ke atas`() {
        assertEquals(1L, porsiUntukTargetLaba(10_500, 10_500))
        assertEquals(2L, porsiUntukTargetLaba(21_000, 10_500))
    }

    @Test
    fun `target laba tidak tercapai bila laba per porsi nol atau rugi`() {
        assertEquals(0L, porsiUntukTargetLaba(100_000, 0))
        assertEquals(0L, porsiUntukTargetLaba(100_000, -500))
        assertEquals(0L, porsiUntukTargetLaba(0, 10_500))
    }

    @Test
    fun `kebutuhan belanja ayam 100 porsi jadi 12 kg seharga 720 ribu`() {
        // Ayam: 120 gram/porsi, 1 kg = 1000 gram, Rp60/gram → 12 kg × Rp60.000.
        val baris = kebutuhanBelanja(
            listOf(BahanBelanjaInput("Ayam", 120.0, 1000.0, "kg", 60)),
            100.0,
        )
        assertEquals(1, baris.size)
        assertEquals(12.0, baris[0].jumlahBeli, 0.001)
        assertEquals("kg", baris[0].satuanBeli)
        assertEquals(720_000L, baris[0].biaya)
    }

    @Test
    fun `kebutuhan belanja beberapa bahan dijumlah totalnya`() {
        // Minyak: 15 ml/porsi, 1 liter = 1000 ml, Rp20/ml → 1,5 liter × Rp20.000.
        val baris = kebutuhanBelanja(
            listOf(
                BahanBelanjaInput("Ayam", 120.0, 1000.0, "kg", 60),
                BahanBelanjaInput("Minyak Goreng", 15.0, 1000.0, "liter", 20),
            ),
            100.0,
        )
        assertEquals(1.5, baris[1].jumlahBeli, 0.001)
        assertEquals(30_000L, baris[1].biaya)
        assertEquals(750_000L, totalBiayaBelanja(baris))
    }

    @Test
    fun `kebutuhan belanja kosong bila porsi nol`() {
        assertTrue(
            kebutuhanBelanja(
                listOf(BahanBelanjaInput("Ayam", 120.0, 1000.0, "kg", 60)),
                0.0,
            ).isEmpty()
        )
    }

    @Test
    fun `diskon 10 persen dari 20000 jadi 18000 laba 8500`() {
        assertEquals(18_000L, hargaSetelahDiskon(20_000, 10.0))
        assertEquals(8_500L, labaSetelahDiskon(18_000, 9_500))
    }

    @Test
    fun `diskon besar bisa rugi dan ditampilkan negatif`() {
        // Diskon 60% → harga 8000, HPP 9500 → rugi 1500 per porsi.
        assertEquals(8_000L, hargaSetelahDiskon(20_000, 60.0))
        assertEquals(-1_500L, labaSetelahDiskon(8_000, 9_500))
    }

    @Test
    fun `diskon dijepit ke 0 sampai 100 persen`() {
        assertEquals(20_000L, hargaSetelahDiskon(20_000, -5.0))
        assertEquals(0L, hargaSetelahDiskon(20_000, 150.0))
    }
}
