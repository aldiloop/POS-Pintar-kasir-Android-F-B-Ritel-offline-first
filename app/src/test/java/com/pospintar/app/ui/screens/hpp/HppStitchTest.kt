package com.pospintar.app.ui.screens.hpp

import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok I HPP Stitch terbaru: baris laba kotor di bilah bawah. */
class HppStitchTest {

    @Test fun labaKotorDenganPersen() {
        val teks = teksLabaKotorHpp(hppPorsi = 9_500, hargaJual = 18_000)!!
        assertTrue(teks, teks.contains("8.500"))
        assertTrue(teks, teks.endsWith("(47,2%)"))
    }

    @Test fun hargaJualKosongTanpaBaris() {
        assertNull(teksLabaKotorHpp(hppPorsi = 9_500, hargaJual = 0))
    }

    @Test fun rugiTetapTampil() {
        val teks = teksLabaKotorHpp(hppPorsi = 10_000, hargaJual = 8_000)!!
        assertTrue(teks, teks.contains("2.000"))
    }
}
