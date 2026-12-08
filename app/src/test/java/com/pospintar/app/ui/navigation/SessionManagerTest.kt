package com.pospintar.app.ui.navigation

import com.pospintar.app.data.Peran
import com.pospintar.app.data.User
import com.pospintar.app.util.Jam
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T5.5 (R25-AC5): kunci otomatis saat tidak aktif tanpa menghapus sesi. */
class SessionManagerTest {
    private var t = 0L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val sesi = SessionManager(scope, flowOf(5), Jam { t })
    private val kasir = User(
        id = "k1", outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 0, updatedAt = 0,
    )

    @After fun tutup() = scope.cancel()

    @Test fun kunciSetelahTimeoutTanpaKehilanganSesi() {
        sesi.masuk(kasir)
        assertEquals(Peran.CASHIER, sesi.peranAktif.value)
        t += 4 * 60_000L
        sesi.periksaTimeout()
        assertFalse(sesi.terkunci.value)
        sesi.catatAktivitas()
        t += 5 * 60_000L - 1
        sesi.periksaTimeout()
        assertFalse(sesi.terkunci.value)
        t += 1
        sesi.periksaTimeout()
        assertTrue(sesi.terkunci.value)
        // Sesi (dan keranjang yang terikat padanya) tetap ada saat terkunci.
        assertEquals("k1", sesi.sesi.value?.userId)
        sesi.bukaKunci()
        assertFalse(sesi.terkunci.value)
    }

    /** C-01: pelaku kelola akun hanya dari sesi login yang tidak terkunci. */
    @Test fun userIdTerautentikasiHanyaSaatSesiSahDanTidakTerkunci() {
        assertNull(sesi.userIdTerautentikasi())
        sesi.masuk(kasir)
        assertEquals("k1", sesi.userIdTerautentikasi())
        sesi.kunciSekarang()
        assertNull(sesi.userIdTerautentikasi())
        sesi.bukaKunci()
        assertEquals("k1", sesi.userIdTerautentikasi())
        sesi.keluar()
        assertNull(sesi.userIdTerautentikasi())
    }

    @Test fun keluarMenghapusSesi() {
        sesi.masuk(kasir)
        sesi.keluar()
        assertNull(sesi.sesi.value)
        assertNull(sesi.peranAktif.value)
        assertFalse(sesi.terkunci.value)
    }
}
