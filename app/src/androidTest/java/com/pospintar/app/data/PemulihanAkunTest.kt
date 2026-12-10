package com.pospintar.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.data.repository.AuditRepository
import com.pospintar.app.data.repository.AuthRepository
import com.pospintar.app.util.HasilVerifikasi
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananKodePemulihan
import com.pospintar.app.util.LayananPin
import com.pospintar.app.util.Pbkdf2PinHasher
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression C-01: jalur reset PIN dan pemulihan akun di luar menu Karyawan tidak boleh melewati
 * otorisasi (kode pemulihan khusus Owner, PIN Owner pertama hanya bila belum ada Owner ber-PIN,
 * ganti PIN wajib PIN lama, persetujuan PIN Kasir ditolak). Data sintetis; DataStore dan
 * SecureStore uji terpisah dari milik aplikasi.
 */
@RunWith(AndroidJUnit4::class)
class PemulihanAkunTest {
    private val namaDb = "uji-c01-pemulihan.db"
    private lateinit var db: AppDatabase
    private lateinit var layananPin: LayananPin
    private lateinit var auth: AuthRepository
    private lateinit var fileSetelan: File

    private val owner = UjiAkunSintetis.user("owner-1", Peran.OWNER, outletId = null)
    private val ownerTanpaPin = UjiAkunSintetis.user("owner-2", Peran.OWNER, outletId = null)
    private val manager = UjiAkunSintetis.user("mgr-1", Peran.MANAGER)
    private val kasir = UjiAkunSintetis.user("kasir-1", Peran.CASHIER)
    private val pin = mapOf(owner.id to "2468", manager.id to "1357", kasir.id to "9753")
    private val pinBaru = "4826"

    @Before
    fun siapkan() = runBlocking {
        db = UjiAkunSintetis.bukaDb(namaDb)
        val kredensial = KredensialStore(SecureStoreMemori())
        val hasher = Pbkdf2PinHasher(iterasi = 100_000)
        layananPin = LayananPin(kredensial, hasher)
        for (u in listOf(owner, manager, kasir)) {
            db.userDao().upsert(u)
            layananPin.simpanPin(u.id, pin.getValue(u.id).toCharArray())
        }
        db.userDao().upsert(ownerTanpaPin)
        fileSetelan = File(UjiAkunSintetis.konteks().cacheDir, "uji-c01-${System.nanoTime()}.preferences_pb")
        val setelan = SettingsStore(PreferenceDataStoreFactory.create(produceFile = { fileSetelan }))
        auth = AuthRepository(db, kredensial, layananPin, LayananKodePemulihan(kredensial, hasher), AuditRepository(db), setelan)
    }

    @After
    fun tutup() {
        db.close()
        UjiAkunSintetis.hapusDb(namaDb)
        fileSetelan.delete()
    }

    private fun pinTetap(userId: String) {
        assertEquals("PIN $userId tidak berubah", HasilVerifikasi.Cocok, layananPin.verifikasi(userId, pin.getValue(userId).toCharArray()))
    }

    @Test
    fun kodePemulihanTidakBisaDipakaiUntukAkunSelainOwner() = runBlocking {
        val kode = String(auth.buatKodeAwal(owner.id))
        for (u in listOf(kasir, manager)) {
            val h = auth.resetPinDenganKode(u.id, kode, pinBaru.toCharArray(), pinBaru.toCharArray())
            assertEquals(AuthRepository.HasilReset.KodeDitolak(AuthRepository.HasilKode.BukanOwner), h)
            pinTetap(u.id)
        }
    }

    @Test
    fun kodePemulihanSalahDitolakDanPinOwnerTetap() = runBlocking {
        val benar = String(auth.buatKodeAwal(owner.id))
        val salah = (if (benar[0] == 'A') 'B' else 'A') + benar.substring(1)
        val h = auth.resetPinDenganKode(owner.id, salah, pinBaru.toCharArray(), pinBaru.toCharArray())
        assertTrue("kode salah ditolak: $h", h is AuthRepository.HasilReset.KodeDitolak)
        pinTetap(owner.id)
    }

    @Test
    fun kodePemulihanBenarHanyaSekaliPakai() = runBlocking {
        val kode = String(auth.buatKodeAwal(owner.id))
        val h = auth.resetPinDenganKode(owner.id, kode, pinBaru.toCharArray(), pinBaru.toCharArray())
        assertTrue("kontrol positif: $h", h is AuthRepository.HasilReset.Berhasil)
        assertEquals(HasilVerifikasi.Cocok, layananPin.verifikasi(owner.id, pinBaru.toCharArray()))
        val ulang = auth.resetPinDenganKode(owner.id, kode, "8264".toCharArray(), "8264".toCharArray())
        assertTrue("kode lama tidak berlaku lagi: $ulang", ulang is AuthRepository.HasilReset.KodeDitolak)
    }

    @Test
    fun pinOwnerPertamaTidakBisaDibuatBilaSudahAdaOwnerBerPin() = runBlocking {
        assertFalse(auth.perluBuatPinOwner(ownerTanpaPin.id))
        val (h, akun) = auth.buatPinOwnerPertama(ownerTanpaPin.id, pinBaru.toCharArray(), pinBaru.toCharArray())
        assertEquals(AuthRepository.HasilUbahPin.TidakDiizinkan, h)
        assertEquals(null, akun)
        assertEquals(HasilVerifikasi.BelumAda, layananPin.verifikasi(ownerTanpaPin.id, pinBaru.toCharArray()))
        // Kasir tanpa PIN tidak pernah boleh "membuat PIN Owner".
        assertFalse(auth.perluBuatPinOwner(kasir.id))
    }

    @Test
    fun gantiPinSendiriWajibPinLama() = runBlocking {
        val h = auth.gantiPin(kasir.id, "1111".toCharArray(), pinBaru.toCharArray(), pinBaru.toCharArray())
        assertTrue("PIN lama salah ditolak: $h", h is AuthRepository.HasilUbahPin.PinLamaSalah)
        pinTetap(kasir.id)
    }

    @Test
    fun persetujuanDenganPinKasirDitolak() = runBlocking {
        assertEquals(AuthRepository.HasilPersetujuan.BukanManager, auth.setujui(kasir.id, pin.getValue(kasir.id).toCharArray()))
    }

    @Test
    fun buatUlangKodePemulihanHanyaOwner() = runBlocking {
        for (u in listOf(kasir, manager)) {
            val (h, kode) = auth.buatUlangKode(u.id, pin.getValue(u.id).toCharArray())
            assertEquals(AuthRepository.HasilUbahPin.TidakDiizinkan, h)
            assertEquals(null, kode)
        }
    }
}
