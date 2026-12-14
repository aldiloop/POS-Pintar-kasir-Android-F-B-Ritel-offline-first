package com.pospintar.app.ui.screens.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Syarat desain Stitch terbaru: layar PIN (Login, Ganti PIN, Layar terkunci, PIN Manager) muat
 * SATU layar tanpa gulir di 360×800 dan 360×640, termasuk huruf 1,3×. Tinggi bagian di luar
 * keypad diperkirakan dari tinggi baris tipografi Material 3 (dp, dikali skala huruf) dan
 * tinggi minimum komponen (tombol 56 dp, tombol teks/chip 48 dp).
 */
class TataLetakPinTest {

    // Bilah status 24 dp + bilah navigasi 3 tombol 48 dp.
    private fun tinggiKonten(tinggiLayar: Float, topBar: Float = 0f, paddingVertikal: Float = 24f) =
        tinggiLayar - 24f - 48f - topBar - paddingVertikal

    private fun teks(tinggiBaris: Float, skala: Float, baris: Int = 1) = tinggiBaris * skala * baris
    private fun titikDanPesan(skala: Float, adaPesan: Boolean) = 16f + if (adaPesan) 8f + teks(20f, skala) else 0f

    /** Login: kepala (2 baris teks), chip pengguna, judul, titik+pesan, Masuk, Lupa PIN; petunjuk opsional. */
    private fun login(tinggiLayar: Float, skala: Float, multiPengguna: Boolean = true, adaPesan: Boolean = true) =
        TataLetakPin.hitung(
            tinggiTersedia = tinggiKonten(tinggiLayar),
            tetap = listOfNotNull(
                maxOf(40f, teks(24f, skala) + teks(16f, skala)),
                if (multiPengguna) 48f else null,
                teks(28f, skala),
                titikDanPesan(skala, adaPesan),
                56f,
                48f,
            ),
            opsional = listOf(teks(20f, skala)),
        )

    private fun gantiPin(tinggiLayar: Float, skala: Float) = TataLetakPin.hitung(
        tinggiTersedia = tinggiKonten(tinggiLayar, topBar = 64f),
        tetap = listOf(teks(28f, skala), titikDanPesan(skala, adaPesan = true), 56f),
        opsional = listOf(teks(20f, skala, baris = 2)),
    )

    private fun terkunci(tinggiLayar: Float, skala: Float) = TataLetakPin.hitung(
        tinggiTersedia = tinggiKonten(tinggiLayar),
        tetap = listOf(teks(28f, skala), teks(20f, skala, baris = 3), titikDanPesan(skala, adaPesan = true), 56f, 48f),
        opsional = listOf(56f),
    )

    /** PIN Manager layar penuh: baris judul 56 dp, kotak alasan 2 baris, chip penyetuju, titik, OK. */
    private fun pinManager(tinggiLayar: Float, skala: Float) = TataLetakPin.hitung(
        tinggiTersedia = tinggiKonten(tinggiLayar, topBar = 56f),
        tetap = listOf(24f + teks(20f, skala, baris = 2), 48f, titikDanPesan(skala, adaPesan = true), 56f),
    )

    private fun assertMuat(nama: String, h: TataLetakPin.Hasil) {
        assertTrue("$nama harus muat: $h", h.muat)
        assertTrue("$nama tombol ≥ 48 dp: $h", h.tinggiTombol >= TataLetakPin.TOMBOL_MIN_DP)
        assertTrue("$nama tombol ≤ 64 dp: $h", h.tinggiTombol <= TataLetakPin.TOMBOL_MAKS_DP)
    }

    @Test fun semuaLayarPinMuatDi360x800DanHuruf13() {
        for (skala in listOf(1f, 1.3f)) {
            assertMuat("Login 800 ×$skala", login(800f, skala))
            assertMuat("Ganti PIN 800 ×$skala", gantiPin(800f, skala))
            assertMuat("Terkunci 800 ×$skala", terkunci(800f, skala))
            assertMuat("PIN Manager 800 ×$skala", pinManager(800f, skala))
        }
    }

    @Test fun semuaLayarPinMuatDi360x640DanHuruf13() {
        for (skala in listOf(1f, 1.3f)) {
            assertMuat("Login 640 ×$skala", login(640f, skala))
            assertMuat("Ganti PIN 640 ×$skala", gantiPin(640f, skala))
            assertMuat("Terkunci 640 ×$skala", terkunci(640f, skala))
            assertMuat("PIN Manager 640 ×$skala", pinManager(640f, skala))
        }
    }

    @Test fun layarTinggiKeypadMaksimalDanPetunjukTampil() {
        val h = login(800f, 1f, multiPengguna = false, adaPesan = false)
        assertTrue(h.tampilOpsional)
        assertEquals(TataLetakPin.TOMBOL_MAKS_DP, h.tinggiTombol, 0.01f)
        assertTrue("sisa ruang dibagi ke celah, bukan dibiarkan kosong di bawah", h.sisa > 0f)
    }

    @Test fun keypadMengisiSisaTinggiDiAntara48dan64() {
        // Sisa ruang untuk keypad 250 dp → tombol (250 - 24) / 4 = 56,5 dp.
        val h = TataLetakPin.hitung(tinggiTersedia = 250f + 100f + 12f, tetap = listOf(100f))
        assertTrue(h.muat)
        assertEquals(56.5f, h.tinggiTombol, 0.01f)
        assertEquals(250f, h.tinggiKeypad, 0.01f)
    }

    @Test fun opsionalDisembunyikanSebelumJarakDirapatkan() {
        // Muat tanpa petunjuk dengan jarak normal, tapi tidak muat bila petunjuk ikut tampil.
        val tinggi = TataLetakPin.tinggiKeypadMin + 200f + 12f * 2
        val h = TataLetakPin.hitung(tinggi, tetap = listOf(100f, 100f), opsional = listOf(30f))
        assertTrue(h.muat)
        assertFalse(h.tampilOpsional)
        assertEquals(12f, h.jarak, 0.01f)
    }

    @Test fun jarakDirapatkanBilaTanpaOpsionalPunMasihKurang() {
        val tinggi = TataLetakPin.tinggiKeypadMin + 200f + TataLetakPin.JARAK_RAPAT_DP * 2
        val h = TataLetakPin.hitung(tinggi, tetap = listOf(100f, 100f), opsional = listOf(30f))
        assertTrue(h.muat)
        assertEquals(TataLetakPin.JARAK_RAPAT_DP, h.jarak, 0.01f)
        assertEquals(TataLetakPin.TOMBOL_MIN_DP, h.tinggiTombol, 0.01f)
    }

    @Test fun layarSangatPendekTetapTombolMinimal48() {
        val h = TataLetakPin.hitung(300f, tetap = listOf(100f, 100f), opsional = listOf(30f))
        assertFalse(h.muat)
        assertEquals(TataLetakPin.TOMBOL_MIN_DP, h.tinggiTombol, 0.01f)
        assertFalse(h.tampilOpsional)
    }
}
