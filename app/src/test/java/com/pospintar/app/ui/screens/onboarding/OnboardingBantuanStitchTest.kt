package com.pospintar.app.ui.screens.onboarding

import com.pospintar.app.ui.screens.bantuan.daftarVideoTutorial
import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok Onboarding & Bantuan Stitch terbaru: progres 3 segmen dan daftar video tutorial. */
class OnboardingBantuanStitchTest {

    @Test fun segmenAktifSampaiLangkahSaatIni() {
        assertEquals(listOf(true, false, false), segmenLangkah(1, 3))
        assertEquals(listOf(true, true, false), segmenLangkah(2, 3))
        assertEquals(listOf(true, true, true), segmenLangkah(3, 3))
    }

    @Test fun langkahDiLuarRentangDijepit() {
        assertEquals(listOf(true, false, false), segmenLangkah(0, 3))
        assertEquals(listOf(true, true, true), segmenLangkah(9, 3))
    }

    @Test fun videoHanyaJudulTerisiDanHttps() {
        val hasil = daftarVideoTutorial(
            judul = listOf("Printer", "", "QRIS", "Backup"),
            url = listOf("https://a", "https://b", "http://c", "https://d"),
        )
        assertEquals(listOf("Printer" to "https://a", "Backup" to "https://d"), hasil)
    }

    @Test fun pasanganTakLengkapDiabaikan() {
        assertEquals(listOf("A" to "https://a"), daftarVideoTutorial(listOf("A", "B"), listOf("https://a")))
    }
}
