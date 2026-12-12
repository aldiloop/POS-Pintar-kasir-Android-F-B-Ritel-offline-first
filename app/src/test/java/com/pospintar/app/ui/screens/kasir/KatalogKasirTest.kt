package com.pospintar.app.ui.screens.kasir

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KatalogKasirTest {
    @Test
    fun produkTanpaPelacakanStokTetapBisaDitambahkan() {
        assertTrue(produkKasirDapatDitambahkan(lacakStok = false, stok = 0, izinkanStokMinus = false))
    }

    @Test
    fun stokHabisHanyaBisaDitambahkanSaatStokMinusDiizinkan() {
        assertFalse(produkKasirDapatDitambahkan(lacakStok = true, stok = 0, izinkanStokMinus = false))
        assertFalse(produkKasirDapatDitambahkan(lacakStok = true, stok = -1, izinkanStokMinus = false))
        assertTrue(produkKasirDapatDitambahkan(lacakStok = true, stok = 0, izinkanStokMinus = true))
        assertTrue(produkKasirDapatDitambahkan(lacakStok = true, stok = -1, izinkanStokMinus = true))
    }
}