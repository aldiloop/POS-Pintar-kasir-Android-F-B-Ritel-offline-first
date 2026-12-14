package com.pospintar.app.ui.screens.scan

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok G sisa Stitch terbaru: input barcode manual sebaris di layar Scan. */
class ScanStitchTest {

    @Test fun spasiDibuang() {
        assertEquals("8991002101015", kodeManualBersih(" 8991 0021\t01015 \n"))
    }

    @Test fun maksimal64Karakter() {
        assertEquals(64, kodeManualBersih("1".repeat(80)).length)
    }
}
