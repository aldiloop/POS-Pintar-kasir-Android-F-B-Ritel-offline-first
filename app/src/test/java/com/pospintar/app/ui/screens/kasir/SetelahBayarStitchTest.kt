package com.pospintar.app.ui.screens.kasir

import com.pospintar.app.data.StatusOrder
import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok E Setelah bayar Stitch terbaru: badge status baris Riwayat. */
class SetelahBayarStitchTest {

    @Test fun transaksiLunasBerbadgeLunas() {
        assertEquals(LabelRiwayat.LUNAS, labelRiwayat(StatusOrder.PAID))
    }

    @Test fun transaksiVoidBerbadgeDibatalkan() {
        assertEquals(LabelRiwayat.DIBATALKAN, labelRiwayat(StatusOrder.VOID))
    }

    @Test fun statusLainTanpaBadge() {
        listOf(StatusOrder.OPEN, StatusOrder.HELD, StatusOrder.MERGED).forEach {
            assertEquals(LabelRiwayat.LAIN, labelRiwayat(it))
        }
    }
}
