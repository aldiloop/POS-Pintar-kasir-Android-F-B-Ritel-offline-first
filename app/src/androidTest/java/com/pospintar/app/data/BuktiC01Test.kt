package com.pospintar.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.data.repository.AuditRepository
import com.pospintar.app.data.repository.HasilShift
import com.pospintar.app.data.repository.KaryawanRepository
import com.pospintar.app.util.HasilVerifikasi
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananPin
import com.pospintar.app.util.Pbkdf2PinHasher
import com.pospintar.app.util.SecureStore
import java.io.File
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * SEMENTARA — bukti C-01 pada kode LAMA (sebelum perbaikan). Mengharapkan perilaku aman; pada
 * kode lama test ini harus GAGAL. Dihapus setelah bukti terkumpul dan diganti
 * KaryawanOtorisasiTest. Data sintetis saja.
 */
@RunWith(AndroidJUnit4::class)
class BuktiC01Test {
    private class StoreMemori : SecureStore {
        private val isi = HashMap<String, Any>()
        override fun ambilString(kunci: String): String? = isi[kunci] as? String
        override fun simpanString(kunci: String, nilai: String) { isi[kunci] = nilai }
        override fun ambilBytes(kunci: String): ByteArray? = isi[kunci] as? ByteArray
        override fun simpanBytes(kunci: String, nilai: ByteArray) { isi[kunci] = nilai }
        override fun hapus(kunci: String) { isi.remove(kunci) }
        override fun ada(kunci: String): Boolean = isi.containsKey(kunci)
        override fun hapusSemua() = isi.clear()
    }

    private val namaDb = "uji-bukti-c01.db"
    private lateinit var db: AppDatabase
    private lateinit var pin: LayananPin
    private lateinit var repo: KaryawanRepository
    private val owner = User(id = "owner-1", outletId = null, nama = "Uji Owner", peran = Peran.OWNER, createdAt = 1L, updatedAt = 1L)
    private val kasir = User(id = "kasir-1", outletId = "o-uji", nama = "Uji Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)

    @Before
    fun siapkan() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        System.loadLibrary("sqlcipher")
        ctx.getDatabasePath(namaDb).delete()
        db = Room.databaseBuilder(ctx, AppDatabase::class.java, namaDb)
            .openHelperFactory(SupportOpenHelperFactory("uji-sintetis".toByteArray())).build()
        pin = LayananPin(KredensialStore(StoreMemori()), Pbkdf2PinHasher(iterasi = 100_000))
        db.userDao().upsert(owner)
        db.userDao().upsert(kasir)
        pin.simpanPin(owner.id, "2468".toCharArray())
        pin.simpanPin(kasir.id, "9753".toCharArray())
        repo = KaryawanRepository(db, pin, AuditRepository(db))
    }

    @After
    fun tutup() {
        db.close()
        val f = ApplicationProvider.getApplicationContext<android.content.Context>().getDatabasePath(namaDb)
        f.delete(); File(f.path + "-wal").delete(); File(f.path + "-shm").delete()
    }

    @Test
    fun kasirTidakBolehResetPinOwner() = runBlocking {
        val hasil = repo.resetPin(owner.id, "4826".toCharArray(), pelakuId = kasir.id)
        val pinOwnerBerubah = pin.verifikasi(owner.id, "4826".toCharArray()) == HasilVerifikasi.Cocok
        assertNotEquals("C-01: Kasir berhasil reset PIN Owner (hasil=$hasil, PIN Owner berubah=$pinOwnerBerubah)", HasilShift.Berhasil, hasil)
    }

    @Test
    fun kasirTidakBolehMenaikkanPeranSendiriJadiOwner() = runBlocking {
        repo.ubahPeran(kasir.id, Peran.OWNER, pelakuId = kasir.id)
        assertEquals("C-01: Kasir menaikkan peran sendiri", Peran.CASHIER, db.userDao().ambil(kasir.id)!!.peran)
    }
}
