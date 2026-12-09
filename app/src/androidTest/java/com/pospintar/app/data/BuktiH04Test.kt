package com.pospintar.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.Repositori
import com.pospintar.app.data.repository.HasilBayarSebagian
import com.pospintar.app.data.repository.HasilGabung
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.data.repository.HasilSplit
import com.pospintar.app.data.repository.PindahItem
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
import org.junit.Test
import org.junit.runner.RunWith

/** SEMENTARA — bukti H-04, H-05, M-05 pada kode lama (diharapkan GAGAL). Data sintetis. */
@RunWith(AndroidJUnit4::class)
class BuktiH04Test {
    private val namaDb = "uji-bukti-h04.db"
    private var db: AppDatabase? = null
    private var fileSetelan: File? = null
    private val o = "o-uji"

    @After
    fun tutup() {
        db?.close()
        UjiAkunSintetis.hapusDb(namaDb)
        fileSetelan?.delete()
    }

    private suspend fun siapkan(): Pair<Repositori, AppDatabase> {
        val d = UjiAkunSintetis.bukaDb(namaDb).also { db = it }
        val f = File(UjiAkunSintetis.konteks().cacheDir, "uji-h04-${System.nanoTime()}.preferences_pb").also { fileSetelan = it }
        val setelan = SettingsStore(PreferenceDataStoreFactory.create(produceFile = { f }))
        val kred = KredensialStore(SecureStoreMemori())
        val hasher = Pbkdf2PinHasher(iterasi = 100_000)
        val repo = Repositori(
            d, setelan, SecureStoreMemori(), hasher, kred, LayananPin(kred, hasher), LayananKodePemulihan(kred, hasher),
            sesiPelaku = { null },
        )
        d.outletDao().insert(Outlet(id = o, nama = "Toko Uji", kodeStruk = "UJI", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L))
        d.userDao().upsert(UjiAkunSintetis.user("kasir-1", Peran.CASHIER, outletId = o))
        d.userDao().upsert(UjiAkunSintetis.user("mgr-1", Peran.MANAGER, outletId = o))
        d.produkDao().upsertKategori(Category(id = "k1", outletId = o, nama = "Umum", createdAt = 1L, updatedAt = 1L))
        d.produkDao().upsert(Product(id = "p1", outletId = o, categoryId = "k1", nama = "Menu Uji", hargaJual = 50_000, stokAwal = 10, stok = 10, createdAt = 1L, updatedAt = 1L))
        return repo to d
    }

    private suspend fun bill(d: AppDatabase, id: String, qty: Int) {
        d.orderDao().upsertOrder(Order(id = id, outletId = o, kasirId = "kasir-1", status = StatusOrder.OPEN, subtotal = 50_000L * qty, total = 50_000L * qty, createdAt = 2L, updatedAt = 2L))
        d.orderDao().upsertItem(OrderItem(id = "it-$id", outletId = o, orderId = id, productId = "p1", namaSnapshot = "Menu Uji", hargaSnapshot = 50_000, hppSnapshot = 0, qty = qty, createdAt = 2L, updatedAt = 2L))
    }

    /** H-04: bill A sudah dibayar sebagian tunai, lalu digabung → seharusnya ditolak. */
    @Test
    fun h04GabungBillYangSudahDibayarDitolak() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 2); bill(d, "B", 1)
        val bayar = repo.payment.bayarTunaiPorsi("A", "kasir-1", 50_000, 50_000)
        assertTrue("kontrol: $bayar", bayar is HasilBayarSebagian.Berhasil)
        val h = repo.mergeSplit.gabung("B", listOf("A"), "kasir-1")
        assertFalse("gabung diterima walau bill asal sudah dibayar: $h", h is HasilGabung.Berhasil)
    }

    /** H-04: split per item pada bill yang sudah dibayar sebagian → seharusnya ditolak. */
    @Test
    fun h04SplitBillYangSudahDibayarDitolak() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 2)
        repo.payment.bayarTunaiPorsi("A", "kasir-1", 50_000, 50_000)
        val h = repo.mergeSplit.splitPerItem("A", listOf(PindahItem("it-A", 1)), "kasir-1")
        assertFalse("split diterima walau bill sudah dibayar: $h", h is HasilSplit.Berhasil)
    }

    /** H-05: form dibuka (stok 10), terjual 3, lalu hanya harga diubah → stok harus tetap 7. */
    @Test
    fun h05EditHargaTidakMenimpaStok() = runBlocking {
        val (repo, d) = siapkan()
        val diForm = d.produkDao().ambil("p1")!!
        d.produkDao().tambahStok("p1", -3, 3L)
        assertEquals(HasilSimpan.Berhasil, repo.produk.simpanProdukLengkap(diForm.copy(hargaJual = 55_000)))
        assertEquals(7, d.produkDao().ambil("p1")!!.stok)
    }

    /** M-05: bill meja belum dibayar dibatalkan Manager lewat jalur yang dipakai layar Meja. */
    @Test
    fun m05BatalkanBillTerbukaBerhasil() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 1)
        repo.kasir.checkout.void("A", "mgr-1", null, "salah input")
        assertEquals(StatusOrder.VOID, d.orderDao().ambilOrder("A")!!.status)
    }
}
