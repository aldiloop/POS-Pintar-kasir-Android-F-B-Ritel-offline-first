package com.pospintar.app.ui.screens.toko

import com.pospintar.app.ui.screens.laporan.tampilkanJudulMutasi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok J sisa Stitch terbaru: badge tempo kartu Piutang dan judul bagian Cek Mutasi. */
class PiutangMutasiStitchTest {

    private val sekarang = 1_000_000L

    @Test fun lunasSelaluBadgeLunas() {
        assertEquals(StatusTempo.LUNAS, statusTempo(0, sekarang - 1, sekarang))
        assertEquals(StatusTempo.LUNAS, statusTempo(0, null, sekarang))
    }

    @Test fun tanpaJatuhTempoTanpaBadge() {
        assertEquals(StatusTempo.TANPA, statusTempo(5_000, null, sekarang))
    }

    @Test fun lewatJatuhTempoMerah() {
        assertEquals(StatusTempo.LEWAT, statusTempo(5_000, sekarang - 1, sekarang))
    }

    @Test fun belumJatuhTempoNetral() {
        assertEquals(StatusTempo.TEMPO, statusTempo(5_000, sekarang, sekarang))
        assertEquals(StatusTempo.TEMPO, statusTempo(5_000, sekarang + 1, sekarang))
    }

    @Test fun judulMutasiHanyaBilaAdaDuaBagian() {
        assertTrue(tampilkanJudulMutasi(adaTinjau = true, adaMutasi = true))
        assertFalse(tampilkanJudulMutasi(adaTinjau = false, adaMutasi = true))
        assertFalse(tampilkanJudulMutasi(adaTinjau = true, adaMutasi = false))
    }
}
