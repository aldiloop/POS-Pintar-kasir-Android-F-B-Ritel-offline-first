package com.pospintar.app.util

import com.pospintar.app.data.dao.OmzetHarian
import com.pospintar.app.data.dao.OmzetPerJam
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Agregasi data grafik Laporan (bagian 3): data 1 hari, 7 hari, 30 hari, dan kosong. */
class DataGrafikTest {
    // Minggu, 13 Desember 2026.
    private val hariIni = LocalDate.of(2026, 12, 13)

    @Test
    fun a_data_satu_hari_tetap_tujuh_batang_dengan_nol() {
        val titik = DataGrafik.harian(listOf(OmzetHarian("2026-12-13", 24_000)), hariIni, 7)
        assertEquals(7, titik.size)
        assertEquals(listOf(0L, 0L, 0L, 0L, 0L, 0L, 24_000L), titik.map { it.nilai })
        assertEquals("Min 13", titik.last().label)
        assertEquals("Sen 7", titik.first().label)
        assertEquals("Min, 13 Des 2026", titik.last().labelLengkap)
        assertTrue(titik.all { it.tampilLabel })
        assertEquals(6, DataGrafik.indeksTertinggi(titik))
    }

    @Test
    fun b_tujuh_hari_urut_dan_tanggal_luar_rentang_diabaikan() {
        val data = listOf(
            OmzetHarian("2026-12-05", 99_000), // di luar 7 hari terakhir
            OmzetHarian("2026-12-08", 10_000),
            OmzetHarian("2026-12-10", 30_000),
            OmzetHarian("2026-12-12", 20_000),
        )
        val titik = DataGrafik.harian(data, hariIni, 7)
        assertEquals(listOf(0L, 10_000L, 0L, 30_000L, 0L, 20_000L, 0L), titik.map { it.nilai })
        assertEquals(3, DataGrafik.indeksTertinggi(titik))
        assertEquals("Kam 10", titik[3].label)
    }

    @Test
    fun c_tanggal_sama_dari_beberapa_outlet_dijumlah() {
        val data = listOf(OmzetHarian("2026-12-13", 10_000), OmzetHarian("2026-12-13", 5_000))
        assertEquals(15_000L, DataGrafik.harian(data, hariIni, 7).last().nilai)
    }

    @Test
    fun d_tiga_puluh_hari_label_dijarangkan_hari_ini_berlabel() {
        val titik = DataGrafik.harian(emptyList(), hariIni, 30)
        assertEquals(30, titik.size)
        assertTrue(titik.last().tampilLabel)
        val berlabel = titik.count { it.tampilLabel }
        assertTrue("label $berlabel", berlabel in 5..7)
        assertEquals(LocalDate.of(2026, 11, 14).dayOfMonth.toString(), titik.first().label.substringAfter(' '))
    }

    @Test
    fun e_data_kosong_terdeteksi() {
        val titik = DataGrafik.harian(emptyList(), hariIni, 7)
        assertTrue(DataGrafik.kosong(titik))
        assertNull(DataGrafik.indeksTertinggi(titik))
        assertTrue(DataGrafik.kosong(DataGrafik.perJam(emptyList())))
    }

    @Test
    fun f_per_jam_jam_operasional_diisi_nol_label_tiap_tiga_jam() {
        val titik = DataGrafik.perJam(listOf(OmzetPerJam(9, 50_000), OmzetPerJam(12, 20_000)))
        assertEquals((6..22).count(), titik.size)
        assertEquals("06.00", titik.first().label)
        assertEquals("22.00", titik.last().label)
        assertEquals(50_000L, titik.first { it.label == "09.00" }.nilai)
        assertEquals(0L, titik.first { it.label == "10.00" }.nilai)
        assertEquals(listOf("06.00", "09.00", "12.00", "15.00", "18.00", "21.00"), titik.filter { it.tampilLabel }.map { it.label })
        assertEquals("09.00–09.59", titik[3].labelLengkap)
        assertFalse(DataGrafik.kosong(titik))
    }

    @Test
    fun g_per_jam_diperluas_bila_ada_transaksi_di_luar_jam_operasional() {
        val titik = DataGrafik.perJam(listOf(OmzetPerJam(2, 5_000), OmzetPerJam(23, 7_000)))
        assertEquals("02.00", titik.first().label)
        assertEquals("23.00", titik.last().label)
        assertEquals(22, titik.size)
    }

    @Test
    fun h_skala_y_bulat_dan_mencakup_maksimum() {
        assertEquals(listOf(0L, 10_000L, 20_000L, 30_000L), DataGrafik.skalaY(24_000))
        assertEquals(listOf(0L, 20_000L, 40_000L, 60_000L), DataGrafik.skalaY(50_000))
        assertEquals(listOf(0L, 500_000L, 1_000_000L, 1_500_000L), DataGrafik.skalaY(1_250_000))
        assertEquals(listOf(0L), DataGrafik.skalaY(0))
        for (maks in listOf(1L, 7L, 999L, 12_345L, 3_000_000L, 87_654_321L)) {
            val s = DataGrafik.skalaY(maks)
            assertTrue("atas >= maks untuk $maks", s.last() >= maks)
            assertTrue("3–4 garis di atas 0 untuk $maks: $s", s.size - 1 in 1..4)
        }
    }

    @Test
    fun i_data_kecil_tetap_proporsional_terhadap_skala() {
        // 1.000 dari skala atas 30.000 → tinggi 1/30, bukan satu balok penuh.
        val titik = DataGrafik.harian(
            listOf(OmzetHarian("2026-12-12", 1_000), OmzetHarian("2026-12-13", 24_000)), hariIni, 7,
        )
        val atas = DataGrafik.skalaY(titik.maxOf { it.nilai }).last()
        assertTrue(titik[5].nilai.toDouble() / atas < 0.05)
    }
}
