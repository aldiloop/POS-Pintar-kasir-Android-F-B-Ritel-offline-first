package com.pospintar.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.data.repository.AuditRepository
import com.pospintar.app.data.repository.HasilShift
import com.pospintar.app.data.repository.KaryawanRepository
import com.pospintar.app.util.HasilVerifikasi
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananPin
import com.pospintar.app.util.Pbkdf2PinHasher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression C-01 (bug-hunt-report.md) di lapisan repository dengan database dan SecureStore
 * sintetis: pelaku diambil dari sesi (bukan parameter), peran dibaca dari database, Manager tidak
 * bisa menyentuh Owner, Owner aktif terakhir terlindungi. Data uji: 2 Owner, 2 Manager, 3 Kasir.
 */
@RunWith(AndroidJUnit4::class)
class KaryawanOtorisasiTest {
    private val namaDb = "uji-c01-karyawan.db"
    private lateinit var db: AppDatabase
    private lateinit var layananPin: LayananPin
    private lateinit var repo: KaryawanRepository

    /** Sesi login tiruan: id pengguna terautentikasi (null = tanpa sesi / terkunci). */
    private var sesi: String? = null

    private val owner = UjiAkunSintetis.user("owner-1", Peran.OWNER, outletId = null)
    private val owner2 = UjiAkunSintetis.user("owner-2", Peran.OWNER, outletId = null)
    private val manager = UjiAkunSintetis.user("mgr-1", Peran.MANAGER)
    private val manager2 = UjiAkunSintetis.user("mgr-2", Peran.MANAGER)
    private val kasir = UjiAkunSintetis.user("kasir-1", Peran.CASHIER)
    private val kasir2 = UjiAkunSintetis.user("kasir-2", Peran.CASHIER)
    private val kasirLain = UjiAkunSintetis.user("kasir-lain", Peran.CASHIER, outletId = UjiAkunSintetis.OUTLET_LAIN)

    private val pinAwal = mapOf(
        owner.id to "2468", owner2.id to "8642", manager.id to "1357", manager2.id to "7531",
        kasir.id to "9753", kasir2.id to "3579", kasirLain.id to "5791",
    )
    private val pinBaru = "4826".toCharArray()

    @Before
    fun siapkan() = runBlocking {
        db = UjiAkunSintetis.bukaDb(namaDb)
        // 100.000 iterasi = batas minimum PBKDF2 agar uji tidak terlalu lambat.
        layananPin = LayananPin(KredensialStore(SecureStoreMemori()), Pbkdf2PinHasher(iterasi = 100_000))
        for (u in listOf(owner, manager, manager2, kasir, kasir2, kasirLain)) {
            db.userDao().upsert(u)
            layananPin.simpanPin(u.id, pinAwal.getValue(u.id).toCharArray())
        }
        repo = KaryawanRepository(db, layananPin, AuditRepository(db), sesiPelaku = { sesi })
    }

    @After
    fun tutup() {
        db.close()
        UjiAkunSintetis.hapusDb(namaDb)
    }

    private fun ditolak(alasan: HasilShift.Alasan) = HasilShift.Ditolak(alasan)
    private val tidakBerwenang = ditolak(HasilShift.Alasan.TIDAK_BERWENANG)

    private fun pinMasihLama(userId: String) {
        assertEquals("PIN lama $userId tetap berlaku", HasilVerifikasi.Cocok, layananPin.verifikasi(userId, pinAwal.getValue(userId).toCharArray()))
    }

    private fun pinBaruBerlaku(userId: String) {
        assertEquals("PIN baru $userId berlaku", HasilVerifikasi.Cocok, layananPin.verifikasi(userId, pinBaru.copyOf()))
    }

    private suspend fun aktif(id: String) = db.userDao().ambil(id)!!.aktif
    private suspend fun peran(id: String) = db.userDao().ambil(id)!!.peran

    // ------------------------------------------------------------ Skenario serangan C-01

    @Test
    fun kasirTidakBisaResetPinOwnerDanLoginSebagaiOwner() = runBlocking {
        sesi = kasir.id
        assertEquals(tidakBerwenang, repo.resetPin(owner.id, pinBaru.copyOf()))
        pinMasihLama(owner.id)
        assertNotEquals(HasilVerifikasi.Cocok, layananPin.verifikasi(owner.id, pinBaru.copyOf()))
    }

    @Test
    fun kasirTidakBisaMengelolaAkunSiapaPun() = runBlocking {
        sesi = kasir.id
        for (target in listOf(owner, manager, kasir2)) {
            assertEquals(tidakBerwenang, repo.resetPin(target.id, pinBaru.copyOf()))
            assertEquals(tidakBerwenang, repo.nonaktifkan(target.id))
            assertEquals(tidakBerwenang, repo.ubahPeran(target.id, Peran.CASHIER))
            assertTrue(aktif(target.id))
            pinMasihLama(target.id)
        }
        assertEquals(tidakBerwenang, repo.tambah("Penyusup", Peran.OWNER, UjiAkunSintetis.OUTLET, "8462".toCharArray()))
        assertEquals(tidakBerwenang, repo.tambah("Penyusup", Peran.CASHIER, UjiAkunSintetis.OUTLET, "8462".toCharArray()))
        assertEquals(6, db.userDao().ambilSemua().size)
    }

    @Test
    fun kasirTidakBisaMenaikkanPeranSendiri() = runBlocking {
        sesi = kasir.id
        assertEquals(tidakBerwenang, repo.ubahPeran(kasir.id, Peran.OWNER))
        assertEquals(Peran.CASHIER, peran(kasir.id))
    }

    @Test
    fun managerTidakBisaMengubahAtauMengambilAlihOwner() = runBlocking {
        sesi = manager.id
        assertEquals(tidakBerwenang, repo.resetPin(owner.id, pinBaru.copyOf()))
        assertEquals(tidakBerwenang, repo.nonaktifkan(owner.id))
        assertEquals(tidakBerwenang, repo.ubahPeran(owner.id, Peran.CASHIER))
        pinMasihLama(owner.id)
        assertTrue(aktif(owner.id))
        assertEquals(Peran.OWNER, peran(owner.id))
    }

    @Test
    fun managerTidakBisaMengelolaManagerLainAtauMenaikkanPeran() = runBlocking {
        sesi = manager.id
        assertEquals(tidakBerwenang, repo.resetPin(manager2.id, pinBaru.copyOf()))
        assertEquals(tidakBerwenang, repo.nonaktifkan(manager2.id))
        assertEquals(tidakBerwenang, repo.ubahPeran(kasir.id, Peran.MANAGER))
        assertEquals(tidakBerwenang, repo.ubahPeran(kasir.id, Peran.OWNER))
        assertEquals(tidakBerwenang, repo.tambah("Manager Baru", Peran.MANAGER, UjiAkunSintetis.OUTLET, "8462".toCharArray()))
        assertEquals(tidakBerwenang, repo.tambah("Owner Baru", Peran.OWNER, UjiAkunSintetis.OUTLET, "8462".toCharArray()))
        pinMasihLama(manager2.id)
        assertEquals(Peran.CASHIER, peran(kasir.id))
    }

    @Test
    fun managerBolehKelolaKasirOutletnyaSaja() = runBlocking {
        sesi = manager.id
        assertEquals(HasilShift.Berhasil, repo.resetPin(kasir.id, pinBaru.copyOf()))
        pinBaruBerlaku(kasir.id)
        assertEquals(HasilShift.Berhasil, repo.nonaktifkan(kasir2.id))
        assertFalse(aktif(kasir2.id))
        assertEquals(HasilShift.Berhasil, repo.tambah("Kasir Baru", Peran.CASHIER, UjiAkunSintetis.OUTLET, "8462".toCharArray()))
        // Kasir outlet lain tidak boleh disentuh Manager outlet ini.
        assertEquals(tidakBerwenang, repo.resetPin(kasirLain.id, pinBaru.copyOf()))
        assertEquals(tidakBerwenang, repo.nonaktifkan(kasirLain.id))
        assertEquals(tidakBerwenang, repo.tambah("Kasir Lain", Peran.CASHIER, UjiAkunSintetis.OUTLET_LAIN, "8462".toCharArray()))
        pinMasihLama(kasirLain.id)
        assertTrue(aktif(kasirLain.id))
    }

    @Test
    fun ownerBolehKelolaSemuaAkunLain() = runBlocking {
        sesi = owner.id
        assertEquals(HasilShift.Berhasil, repo.resetPin(manager.id, pinBaru.copyOf()))
        pinBaruBerlaku(manager.id)
        assertEquals(HasilShift.Berhasil, repo.ubahPeran(kasir.id, Peran.MANAGER))
        assertEquals(Peran.MANAGER, peran(kasir.id))
        assertEquals(HasilShift.Berhasil, repo.nonaktifkan(manager2.id))
        assertFalse(aktif(manager2.id))
        assertEquals(HasilShift.Berhasil, repo.tambah("Owner Kedua", Peran.OWNER, null, "8462".toCharArray()))
    }

    // ------------------------------------------------------------ Sumber identitas tepercaya

    @Test
    fun tanpaSesiAtauSesiTerkunciSemuaDitolak() = runBlocking {
        sesi = null
        assertEquals(tidakBerwenang, repo.resetPin(kasir.id, pinBaru.copyOf()))
        assertEquals(tidakBerwenang, repo.nonaktifkan(kasir.id))
        assertEquals(tidakBerwenang, repo.ubahPeran(kasir.id, Peran.MANAGER))
        assertEquals(tidakBerwenang, repo.tambah("X", Peran.CASHIER, UjiAkunSintetis.OUTLET, "8462".toCharArray()))
        pinMasihLama(kasir.id)
    }

    @Test
    fun sesiAkunTidakDikenalDitolak() = runBlocking {
        sesi = "id-palsu-owner"
        assertEquals(tidakBerwenang, repo.resetPin(owner.id, pinBaru.copyOf()))
        pinMasihLama(owner.id)
    }

    @Test
    fun peranDibacaUlangDariDatabaseBukanDariSesi() = runBlocking {
        // Manager diturunkan jadi Kasir oleh Owner; sesi Manager yang masih terbuka kehilangan hak.
        sesi = owner.id
        assertEquals(HasilShift.Berhasil, repo.ubahPeran(manager.id, Peran.CASHIER))
        sesi = manager.id
        assertEquals(tidakBerwenang, repo.resetPin(kasir.id, pinBaru.copyOf()))
        pinMasihLama(kasir.id)
    }

    @Test
    fun akunNonaktifKehilanganHakWalauSesiMasihAda() = runBlocking {
        sesi = owner.id
        assertEquals(HasilShift.Berhasil, repo.nonaktifkan(manager.id))
        sesi = manager.id
        assertEquals(tidakBerwenang, repo.nonaktifkan(kasir.id))
        assertTrue(aktif(kasir.id))
    }

    // ------------------------------------------------------------ Akun sendiri & Owner terakhir

    @Test
    fun akunSendiriTidakBisaDiresetDinonaktifkanAtauDiubahPerannya() = runBlocking {
        sesi = owner.id
        val sendiri = ditolak(HasilShift.Alasan.AKUN_SENDIRI)
        assertEquals(sendiri, repo.resetPin(owner.id, pinBaru.copyOf()))
        assertEquals(sendiri, repo.nonaktifkan(owner.id))
        assertEquals(sendiri, repo.ubahPeran(owner.id, Peran.CASHIER))
        pinMasihLama(owner.id)
        assertTrue(aktif(owner.id))
        assertEquals(Peran.OWNER, peran(owner.id))
        sesi = manager.id
        assertEquals(sendiri, repo.resetPin(manager.id, pinBaru.copyOf()))
    }

    @Test
    fun ownerTerakhirTidakPernahHilang() = runBlocking {
        // Dua Owner: Owner 1 boleh menonaktifkan Owner 2, lalu Owner 1 jadi Owner aktif terakhir.
        db.userDao().upsert(owner2)
        layananPin.simpanPin(owner2.id, pinAwal.getValue(owner2.id).toCharArray())
        sesi = owner.id
        assertEquals(HasilShift.Berhasil, repo.nonaktifkan(owner2.id))
        assertEquals(1, db.userDao().ambilAktifPerPeran(Peran.OWNER).size)
        // Tidak ada jalur yang melepas Owner terakhir: diri sendiri (AKUN_SENDIRI), Manager, Kasir,
        // atau sesi Owner 2 yang sudah nonaktif.
        assertEquals(ditolak(HasilShift.Alasan.AKUN_SENDIRI), repo.nonaktifkan(owner.id))
        assertEquals(ditolak(HasilShift.Alasan.AKUN_SENDIRI), repo.ubahPeran(owner.id, Peran.MANAGER))
        for (pelaku in listOf(manager.id, kasir.id, owner2.id)) {
            sesi = pelaku
            assertEquals(tidakBerwenang, repo.nonaktifkan(owner.id))
            assertEquals(tidakBerwenang, repo.ubahPeran(owner.id, Peran.CASHIER))
        }
        assertTrue(aktif(owner.id))
        assertEquals(Peran.OWNER, peran(owner.id))
        assertEquals(1, db.userDao().ambilAktifPerPeran(Peran.OWNER).size)
    }

    @Test
    fun auditMencatatPelakuDariSesi() = runBlocking {
        sesi = manager.id
        assertEquals(HasilShift.Berhasil, repo.resetPin(kasir.id, pinBaru.copyOf()))
        val log = db.auditDao().observe(UjiAkunSintetis.OUTLET, 10).first()
        assertEquals(manager.id, log.firstOrNull { it.aksi == AksiAudit.RESET_PIN_KARYAWAN }?.userId)
    }
}
