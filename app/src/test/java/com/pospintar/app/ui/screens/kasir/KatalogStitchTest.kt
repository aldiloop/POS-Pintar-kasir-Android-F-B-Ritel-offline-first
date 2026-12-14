package com.pospintar.app.ui.screens.kasir

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok E sisa Stitch terbaru: kartu Katalog kasir (inisial kotak tanpa foto, teks stok). */
class KatalogStitchTest {

    @Test fun inisialDuaHuruf() {
        assertEquals("EK", inisialProduk("Es Kopi Susu"))
        assertEquals("RO", inisialProduk("roti"))
        assertEquals("?", inisialProduk("   "))
    }

    @Test fun stokMerahHanyaSaatHabisAtauMenipis() {
        assertTrue(stokPerluPerhatian(true, 0, 0))
        assertTrue(stokPerluPerhatian(true, 5, 5))
        assertFalse(stokPerluPerhatian(true, 6, 5))
        assertFalse(stokPerluPerhatian(true, 3, 0))
    }

    @Test fun tidakDilacakTidakPernahMerah() {
        assertFalse(stokPerluPerhatian(false, 0, 5))
    }
}
