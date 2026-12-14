package com.pospintar.app.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok L Stitch terbaru (Karyawan, Pelanggan & Promo): inisial avatar. */
class InisialNamaTest {

    @Test fun duaKataPertama() {
        assertEquals("BS", inisialNama("Budi Santoso"))
        assertEquals("IS", inisialNama("ibu sari wijaya"))
    }

    @Test fun satuKata() {
        assertEquals("A", inisialNama("andi"))
    }

    @Test fun spasiBerlebihDiabaikan() {
        assertEquals("DL", inisialNama("  Dewi   Lestari "))
    }

    @Test fun kosongJadiTandaTanya() {
        assertEquals("?", inisialNama(""))
        assertEquals("?", inisialNama("   "))
    }
}
