package com.pospintar.app.ui.screens.laporan

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok K Laporan Stitch terbaru: peringkat produk terlaris mulai dari 1. */
class LaporanStitchTest {

    @Test fun peringkatPertamaSatu() {
        assertEquals("1. Es Kopi Susu", labelPeringkat(0, "Es Kopi Susu"))
    }

    @Test fun peringkatKesepuluh() {
        assertEquals("10. Roti Bakar", labelPeringkat(9, "Roti Bakar"))
    }
}
