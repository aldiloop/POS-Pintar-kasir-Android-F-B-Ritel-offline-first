package com.pospintar.app.ui.adaptif

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** R50: pemetaan ukuran jendela → tata letak (bottom nav/rail, split kasir, daftar-detail). */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
class UkuranLayarTest {

    @Test fun hpPotret360() {
        val u = UkuranLayar.dariDp(360f, 640f)
        assertTrue(u.ringkas)
        assertFalse(u.pakaiRail)
        assertFalse(u.duaPanel)
        assertFalse(u.splitKasir)
    }

    @Test fun tabletLandscape1024() {
        val u = UkuranLayar.dariDp(1024f, 768f)
        assertTrue(u.pakaiRail)
        assertTrue(u.duaPanel)
        assertTrue(u.splitKasir)
    }

    @Test fun tabletPotretMemakaiRailTanpaSplit() {
        val u = UkuranLayar.dariDp(800f, 1280f)
        assertEquals(KelasLebar.MEDIUM, u.lebar)
        assertTrue(u.pakaiRail)
        assertFalse(u.duaPanel)
        assertFalse(u.splitKasir)
    }

    @Test fun hpLandscapeLebarTidakSplitKarenaTinggiCompact() {
        val u = UkuranLayar.dariDp(915f, 412f)
        assertTrue(u.duaPanel)
        assertFalse(u.splitKasir)
    }

    @Test fun batasTepat() {
        assertEquals(KelasLebar.COMPACT, UkuranLayar.dariDp(599f, 800f).lebar)
        assertEquals(KelasLebar.MEDIUM, UkuranLayar.dariDp(600f, 800f).lebar)
        assertEquals(KelasLebar.MEDIUM, UkuranLayar.dariDp(839f, 800f).lebar)
        assertEquals(KelasLebar.EXPANDED, UkuranLayar.dariDp(840f, 800f).lebar)
    }

    @Test fun samaDenganWindowSizeClassMaterial() {
        val ukuran = listOf(360 to 640, 599 to 900, 600 to 480, 839 to 479, 840 to 900, 1024 to 768, 1280 to 800, 915 to 412)
        for ((w, h) in ukuran) {
            val wsc = WindowSizeClass.calculateFromSize(DpSize(w.dp, h.dp))
            assertEquals("$w×$h", UkuranLayar.dariDp(w.toFloat(), h.toFloat()), UkuranLayar.dari(wsc))
        }
    }
}
