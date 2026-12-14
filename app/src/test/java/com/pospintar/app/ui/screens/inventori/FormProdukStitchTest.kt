package com.pospintar.app.ui.screens.inventori

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Kelompok H sisa Stitch terbaru: baris "Perkiraan margin" Form produk. */
class FormProdukStitchTest {

    @Test fun belumDiisiTidakDitampilkan() {
        assertNull(perkiraanMarginProduk(0, 18_000))
        assertNull(perkiraanMarginProduk(9_500, 0))
    }

    @Test fun untungDanPersenDariHargaJual() {
        val m = perkiraanMarginProduk(9_500, 18_000)!!
        assertEquals(8_500, m.selisih)
        assertEquals(47.2, m.persen, 0.1)
    }

    @Test fun rugiSelisihNegatif() {
        val m = perkiraanMarginProduk(10_000, 9_500)!!
        assertEquals(-500, m.selisih)
    }
}
