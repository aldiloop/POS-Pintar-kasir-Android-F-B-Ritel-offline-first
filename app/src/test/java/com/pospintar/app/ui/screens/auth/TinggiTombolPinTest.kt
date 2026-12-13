package com.pospintar.app.ui.screens.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keypad PIN muat satu layar: tinggi tombol ikut ruang tersisa, 48–64 dp. */
class TinggiTombolPinTest {
    @Test
    fun a_hp_kecil_tombol_mengecil_tetapi_tidak_di_bawah_48() {
        // Sisa ~230 dp untuk keypad di HP 360×640 → 4 baris + 3 jarak 8 dp.
        val t = tinggiTombolPin(230f)
        assertEquals(51.5f, t, 0.01f)
        assertTrue(4 * t + 3 * JARAK_PIN_DP <= 230f)
        assertEquals(TOMBOL_PIN_MIN_DP, tinggiTombolPin(100f), 0f)
    }

    @Test
    fun b_layar_tinggi_dibatasi_64() {
        assertEquals(TOMBOL_PIN_MAKS_DP, tinggiTombolPin(600f), 0f)
    }
}
