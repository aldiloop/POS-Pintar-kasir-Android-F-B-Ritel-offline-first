package com.pospintar.app.ui.screens.kasir

import com.pospintar.app.data.repository.KeranjangUseCase
import com.pospintar.app.util.PilihModifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok F Sheet & dialog Stitch terbaru: label aturan grup modifier, harga opsi, stepper item cepat. */
class SheetDialogStitchTest {

    private fun grup(wajib: Boolean, maks: Int) = PilihModifier.Grup("g", "Ukuran", wajib, maks, emptyList())

    @Test fun grupWajibPilihSatu() {
        assertEquals(AturanGrupModifier.WAJIB_SATU, aturanGrupModifier(grup(wajib = true, maks = 1)))
    }

    @Test fun grupWajibBanyak() {
        assertEquals(AturanGrupModifier.WAJIB_MAKS, aturanGrupModifier(grup(wajib = true, maks = 3)))
    }

    @Test fun grupOpsional() {
        assertEquals(AturanGrupModifier.OPSIONAL_SATU, aturanGrupModifier(grup(wajib = false, maks = 1)))
        assertEquals(AturanGrupModifier.OPSIONAL_MAKS, aturanGrupModifier(grup(wajib = false, maks = 2)))
    }

    @Test fun hargaOpsiBerbayarDiawaliPlus() {
        val teks = teksHargaOpsi(4_000)
        assertTrue(teks.startsWith("+Rp"))
        assertTrue(teks.contains("4.000"))
    }

    @Test fun opsiGratisTanpaAngka() {
        assertEquals("", teksHargaOpsi(0))
    }

    @Test fun stepperItemCepatTidakTurunDiBawahSatu() {
        assertEquals("1", ubahQtyItemCepat("1", -1))
        assertEquals("1", ubahQtyItemCepat("", -1))
        assertEquals("2", ubahQtyItemCepat("", 1))
        assertEquals("4", ubahQtyItemCepat("3", 1))
    }

    @Test fun stepperItemCepatTidakMelewatiBatas() {
        val maks = KeranjangUseCase.QTY_CEPAT_MAKS.toString()
        assertEquals(maks, ubahQtyItemCepat(maks, 1))
    }
}
