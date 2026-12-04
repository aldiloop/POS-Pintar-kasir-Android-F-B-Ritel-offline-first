package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** HPP menu dari resep bahan baku (hitungHppMenu, parse/format jumlah desimal). */
class HitungHppTest {

    @Test
    fun `resep kosong menghasilkan HPP 0`() {
        assertEquals(0L, hitungHppMenu(emptyList()))
    }

    @Test
    fun `HPP Ayam Geprek demo sama dengan 9500`() {
        // 120 gram Ayam @60 + 15 ml Minyak @20 + 150 gram Beras @12 + 10 gram Sambal @20.
        val baris = listOf(
            BarisResep(120.0, 60),
            BarisResep(15.0, 20),
            BarisResep(150.0, 12),
            BarisResep(10.0, 20),
        )
        assertEquals(9_500L, hitungHppMenu(baris))
    }

    @Test
    fun `qty pecahan dikalikan dengan benar`() {
        // 0,15 kg Ayam @55.000 = 8.250.
        assertEquals(8_250L, hitungHppMenu(listOf(BarisResep(0.15, 55_000))))
    }

    @Test
    fun `baris tidak valid diabaikan`() {
        val baris = listOf(
            BarisResep(100.0, 50), // 5.000
            BarisResep(0.0, 999), // qty 0 → abaikan
            BarisResep(10.0, -5), // harga negatif → abaikan
            BarisResep(-2.0, 100), // qty negatif → abaikan
        )
        assertEquals(5_000L, hitungHppMenu(baris))
    }

    @Test
    fun `hasil dibulatkan ke Rupiah terdekat`() {
        // 0,333 × 100 = 33,3 → 33.
        assertEquals(33L, hitungHppMenu(listOf(BarisResep(0.333, 100))))
        // 0,335 × 100 = 33,5 → 34 (setengah ke atas untuk positif).
        assertEquals(34L, hitungHppMenu(listOf(BarisResep(0.335, 100))))
    }

    @Test
    fun `parse jumlah menerima koma desimal`() {
        assertEquals(0.15, parseJumlahDesimal("0,15")!!, 0.0)
        assertEquals(120.0, parseJumlahDesimal("120")!!, 0.0)
        assertEquals(2.5, parseJumlahDesimal("2.5")!!, 0.0)
        assertNull(parseJumlahDesimal(""))
        assertNull(parseJumlahDesimal("abc"))
        assertNull(parseJumlahDesimal("0"))
        assertNull(parseJumlahDesimal("-3"))
    }

    @Test
    fun `format jumlah membuang nol belakang dan memakai koma`() {
        assertEquals("120", formatJumlah(120.0))
        assertEquals("0,15", formatJumlah(0.15))
        assertEquals("2,5", formatJumlah(2.5))
        assertEquals("0", formatJumlah(0.0))
    }
}
