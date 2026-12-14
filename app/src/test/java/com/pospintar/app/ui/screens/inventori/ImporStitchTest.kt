package com.pospintar.app.ui.screens.inventori

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok H sisa Stitch terbaru: daftar baris bermasalah Impor dipotong 30 baris pertama. */
class ImporStitchTest {

    @Test fun tidakAdaYangTersembunyiSampai30() {
        assertEquals(0, galatTersembunyi(0))
        assertEquals(0, galatTersembunyi(30))
    }

    @Test fun sisanyaDihitung() {
        assertEquals(1, galatTersembunyi(31))
        assertEquals(70, galatTersembunyi(100))
    }
}
