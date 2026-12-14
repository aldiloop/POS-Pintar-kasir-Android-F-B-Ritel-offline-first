package com.pospintar.app.ui.screens.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok M sisa Stitch terbaru: isian nominal Pembayaran (batas manual, batas kasbon). */
class PembayaranStitchTest {

    @Test fun nominalHanyaAngkaMaksSembilanDigit() {
        assertEquals("250000", saringNominal("Rp250.000"))
        assertEquals("123456789", saringNominal("1234567890"))
        assertEquals("", saringNominal("abc"))
    }

    @Test fun batasManualKosongKembaliBawaan() {
        assertEquals(500_000L, nilaiBatasManual(""))
        assertEquals(750_000L, nilaiBatasManual("750000"))
        assertEquals(0L, nilaiBatasManual("0"))
    }
}
