package com.pospintar.app.sync

import com.pospintar.app.data.repository.PayloadSync
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit test aturan pull sync [AturanPull] (R43-AC5–AC7, F11). */
class AturanPullTest {

    // -- LWW + tombstone (D1) ------------------------------------------------

    @Test fun timpaBilaLokalBelumAda() {
        assertTrue(AturanPull.bolehTimpa(null, 100))
    }

    @Test fun timpaHanyaBilaPendatangLebihBaru() {
        assertTrue(AturanPull.bolehTimpa(100, 200))
        assertFalse(AturanPull.bolehTimpa(200, 100))
        assertFalse(AturanPull.bolehTimpa(100, 100))
    }

    @Test fun tombstoneLamaTidakMenghapusLokalYangLebihBaru() {
        assertFalse(AturanPull.bolehHapus(PayloadSync.PRODUCT, lokalUpdatedAt = 2000, pendatangUpdatedAt = 1000))
    }

    @Test fun tombstoneSamaWaktuMempertahankanLokal() {
        assertFalse(AturanPull.bolehHapus(PayloadSync.PRODUCT, lokalUpdatedAt = 2000, pendatangUpdatedAt = 2000))
    }

    @Test fun tombstoneBaruMenghapusProduk() {
        assertTrue(AturanPull.bolehHapus(PayloadSync.PRODUCT, lokalUpdatedAt = 1000, pendatangUpdatedAt = 2000))
        assertTrue(AturanPull.bolehHapus(PayloadSync.CUSTOMER, lokalUpdatedAt = 1000, pendatangUpdatedAt = 2000))
    }

    @Test fun tombstoneTidakPernahMenghapusTransaksiDanPembayaran() {
        for (tipe in listOf(PayloadSync.ORDER, PayloadSync.ORDER_ITEM, PayloadSync.PAYMENT)) {
            assertFalse(tipe, AturanPull.bolehHapus(tipe, lokalUpdatedAt = 1000, pendatangUpdatedAt = 9_999))
        }
    }
}
