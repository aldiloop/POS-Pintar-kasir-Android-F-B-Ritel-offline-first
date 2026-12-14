package com.pospintar.app.ui.screens.meja

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok G Meja Stitch terbaru: durasi meja dari strings.xml dipakai Daftar meja dan Bill meja. */
class MejaStitchTest {

    @Test fun kurangDariSemenitNol() {
        assertEquals(0, menitBerjalan(59_999))
    }

    @Test fun menitDibulatkanKeBawah() {
        assertEquals(1, menitBerjalan(60_000))
        assertEquals(75, menitBerjalan(75 * 60_000L + 30_000))
    }

    @Test fun jamPerangkatMundurTidakNegatif() {
        assertEquals(0, menitBerjalan(-5 * 60_000L))
    }
}
