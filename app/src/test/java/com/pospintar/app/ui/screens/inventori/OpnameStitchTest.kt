package com.pospintar.app.ui.screens.inventori

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok H Opname Stitch terbaru: stepper stok fisik. */
class OpnameStitchTest {

    @Test fun belumDiisiMulaiDariStokSistem() {
        assertEquals(25, langkahFisik(null, 24, 1))
        assertEquals(23, langkahFisik(null, 24, -1))
    }

    @Test fun sudahDiisiMulaiDariIsian() {
        assertEquals(4, langkahFisik(3, 5, 1))
        assertEquals(2, langkahFisik(3, 5, -1))
    }

    @Test fun tidakPernahNegatif() {
        assertEquals(0, langkahFisik(0, 5, -1))
        assertEquals(0, langkahFisik(null, -3, -1))
    }
}
