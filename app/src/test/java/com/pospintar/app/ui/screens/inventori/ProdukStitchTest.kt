package com.pospintar.app.ui.screens.inventori

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok H sisa Stitch terbaru: badge stok daftar Produk. */
class ProdukStitchTest {

    @Test fun tidakDilacak() {
        assertEquals(StatusStokProduk.TIDAK_DILACAK, statusStokProduk(false, 0, 5))
    }

    @Test fun habisMenipisAman() {
        assertEquals(StatusStokProduk.HABIS, statusStokProduk(true, 0, 5))
        assertEquals(StatusStokProduk.HABIS, statusStokProduk(true, -2, 5))
        assertEquals(StatusStokProduk.MENIPIS, statusStokProduk(true, 5, 5))
        assertEquals(StatusStokProduk.MENIPIS, statusStokProduk(true, 1, 5))
        assertEquals(StatusStokProduk.AMAN, statusStokProduk(true, 6, 5))
    }
}
