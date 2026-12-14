package com.pospintar.app.ui.screens.laporan

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok K sisa Stitch terbaru: warna peringatan batas omzet bebas di Laporan Pajak. */
class LaporanPajakStitchTest {

    @Test fun dibawahBatasTidakMerah() {
        assertFalse(batasTerlampaui(0f, null))
        assertFalse(batasTerlampaui(0.99f, null))
    }

    @Test fun progresPenuhMerah() {
        assertTrue(batasTerlampaui(1f, null))
    }

    @Test fun adaBulanLewatBatasMerah() {
        assertTrue(batasTerlampaui(0.5f, 7))
    }
}
