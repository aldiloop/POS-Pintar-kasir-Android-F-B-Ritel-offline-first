package com.pospintar.app.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit test resolusi konflik LWW (T10A.6, R43-AC5). */
class ConflictResolverTest {

    private fun v(outlet: String = "o1", device: String = "dev-A", updatedAt: Long) =
        ConflictResolver.Versi(outlet, device, updatedAt)

    @Test fun pendatangLebihBaruMenang() {
        assertTrue(ConflictResolver.pendatangMenang(v(updatedAt = 100), v(updatedAt = 200)))
    }

    @Test fun pendatangLebihLamaKalah() {
        assertFalse(ConflictResolver.pendatangMenang(v(updatedAt = 200), v(updatedAt = 100)))
    }

    @Test fun updatedAtSamaPertahankanLokal() {
        // Kontrak pull tidak membawa deviceId per perubahan (lihat PenerapPull): tie
        // dipecah dengan mempertahankan lokal, dan edit berikutnya menyelesaikan konflik.
        assertFalse(ConflictResolver.pendatangMenang(v(updatedAt = 100), v(device = "dev-Z", updatedAt = 100)))
    }

    @Test fun outletBerbedaTidakPernahMenimpa() {
        assertFalse(ConflictResolver.pendatangMenang(v(outlet = "o1", updatedAt = 100), v(outlet = "o2", updatedAt = 999)))
    }

    @Test fun pemenangMemilihYangLebihBaru() {
        val lama = v(updatedAt = 100)
        val baru = v(updatedAt = 200)
        assertEquals(baru, ConflictResolver.pemenang(lama, baru))
        assertEquals(baru, ConflictResolver.pemenang(baru, lama))
    }
}
