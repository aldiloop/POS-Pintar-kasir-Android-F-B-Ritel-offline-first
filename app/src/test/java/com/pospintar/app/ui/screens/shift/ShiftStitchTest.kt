package com.pospintar.app.ui.screens.shift

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok Shift Stitch terbaru: kotak selisih kas di Tutup Kasir dan kartu hasil tutup. */
class ShiftStitchTest {

    @Test fun uangLaciSamaDenganSeharusnyaPas() {
        assertEquals(SelisihKas(JenisSelisih.PAS, 0), selisihKas(1_080_000, 1_080_000))
    }

    @Test fun uangLaciKurangNominalPositif() {
        assertEquals(SelisihKas(JenisSelisih.KURANG, 5_000), selisihKas(1_075_000, 1_080_000))
    }

    @Test fun uangLaciLebih() {
        assertEquals(SelisihKas(JenisSelisih.LEBIH, 2_500), selisihKas(1_082_500, 1_080_000))
    }

    @Test fun selisihTercatatDibandingNol() {
        // Kartu hasil tutup memakai selisih tersimpan (laci − seharusnya) dibanding 0.
        assertEquals(SelisihKas(JenisSelisih.KURANG, 5_000), selisihKas(-5_000, 0))
        assertEquals(SelisihKas(JenisSelisih.PAS, 0), selisihKas(0, 0))
    }
}
