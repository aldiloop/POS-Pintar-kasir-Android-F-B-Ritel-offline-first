package com.pospintar.app.ui.screens.inventori

import com.pospintar.app.data.StatusPo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok I Supplier & PO Stitch terbaru: tombol sticky per tab, aksi per status PO. */
class PembelianStitchTest {

    @Test fun tombolBawahIkutTab() {
        assertEquals(AksiBawahPembelian.TAMBAH_SUPPLIER, aksiBawahPembelian(0))
        assertEquals(AksiBawahPembelian.BUAT_PO, aksiBawahPembelian(1))
    }

    @Test fun terimaBarangHanyaDrafAtauDipesan() {
        assertTrue(poBisaDiterima(StatusPo.DRAFT))
        assertTrue(poBisaDiterima(StatusPo.ORDERED))
        assertFalse(poBisaDiterima(StatusPo.RECEIVED))
        assertFalse(poBisaDiterima(StatusPo.CANCELLED))
    }

    @Test fun tandaiDanBatalkanHanyaDraf() {
        assertTrue(poBisaDiubah(StatusPo.DRAFT))
        listOf(StatusPo.ORDERED, StatusPo.RECEIVED, StatusPo.CANCELLED).forEach { assertFalse(poBisaDiubah(it)) }
    }
}
