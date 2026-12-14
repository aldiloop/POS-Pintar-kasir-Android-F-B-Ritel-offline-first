package com.pospintar.app.ui.screens.kasir

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok D Stitch terbaru: keypad nominal Checkout dan ukuran QR QRIS. */
class PembayaranStitchTest {

    private fun ketik(vararg t: TombolNominal): String {
        var nilai: Long? = null
        var teks = ""
        for (x in t) {
            teks = ketikNominal(nilai, x)
            nilai = teks.toLongOrNull()
        }
        return teks
    }

    @Test fun keypadMenyusunNominal() {
        assertEquals("30000", ketik(TombolNominal.TIGA, TombolNominal.NOL, TombolNominal.NOL_NOL, TombolNominal.NOL))
    }

    @Test fun nolDiDepanDiabaikan() {
        assertEquals("", ketik(TombolNominal.NOL_NOL))
        assertEquals("5", ketik(TombolNominal.NOL, TombolNominal.LIMA))
    }

    @Test fun hapusSatuDigitDanKosong() {
        assertEquals("2", ketikNominal(24L, TombolNominal.HAPUS))
        assertEquals("", ketikNominal(2L, TombolNominal.HAPUS))
        assertEquals("", ketikNominal(null, TombolNominal.HAPUS))
    }

    @Test fun lanjutDariNominalCepat() {
        // Setelah "Rp50.000" ditekan, keypad melanjutkan angka yang sama.
        assertEquals("500000", ketikNominal(50_000L, TombolNominal.NOL))
    }

    @Test fun dibatasi12Digit() {
        val maks = 999_999_999_999L
        assertEquals(maks.toString(), ketikNominal(maks, TombolNominal.SEMBILAN))
        assertEquals(maks.toString(), ketikNominal(maks, TombolNominal.NOL_NOL))
        // 11 digit + "00" = 13 digit → ditolak, nominal tetap.
        assertEquals("99999999999", ketikNominal(99_999_999_999L, TombolNominal.NOL_NOL))
    }

    @Test fun keypadTigaKaliEmpat() {
        assertEquals(12, TombolNominal.entries.size)
        assertEquals(4, TombolNominal.entries.chunked(3).size)
    }

    @Test fun ukuranQrMengikutiSisaTinggiDalam220Sampai280() {
        assertEquals(QR_MIN_DP, ukuranQrDp(400f), 0.01f)
        assertEquals(250f, ukuranQrDp(TINGGI_ISI_QRIS_LAIN_DP + 250f), 0.01f)
        assertEquals(QR_MAKS_DP, ukuranQrDp(1200f), 0.01f)
    }
}
