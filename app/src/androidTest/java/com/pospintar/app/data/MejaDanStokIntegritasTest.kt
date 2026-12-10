package com.pospintar.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.Repositori
import com.pospintar.app.data.repository.HasilBayarSebagian
import com.pospintar.app.data.repository.HasilCheckout
import com.pospintar.app.data.repository.HasilGabung
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.data.repository.HasilSplit
import com.pospintar.app.data.repository.HasilVoidRetur
import com.pospintar.app.data.repository.InventoryRepository
import com.pospintar.app.data.repository.PindahItem
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananKodePemulihan
import com.pospintar.app.util.LayananPin
import com.pospintar.app.util.Pbkdf2PinHasher
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression H-04 (gabung/split bill yang sudah dibayar), H-05 (edit produk menimpa stok),
 * M-05 (batalkan bill meja terbuka). Data sintetis, database uji terpisah dari aplikasi.
 */
@RunWith(AndroidJUnit4::class)
class MejaDanStokIntegritasTest {
    private val namaDb = "uji-meja-stok.db"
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
        val f = File(UjiAkunSintetis.konteks().cacheDir, "uji-meja-${System.nanoTime()}.preferences_pb").also { fileSetelan = it }
        val setelan = SettingsStore(PreferenceDataStoreFactory.create(produceFile = { f }))
        val kred = KredensialStore(SecureStoreMemori())
        val hasher = Pbkdf2PinHasher(iterasi = 100_000)
        val repo = Repositori(
            d, setelan, SecureStoreMemori(), hasher, kred, LayananPin(kred, hasher), LayananKodePemulihan(kred, hasher),
            sesiPelaku = { null },
        )
        d.outletDao().insert(Outlet(id = o, nama = "Toko Uji", kodeStruk = "UJI", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L))
        d.outletDao().insert(Outlet(id = "o-lain", nama = "Toko Lain", kodeStruk = "LAN", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L))
        d.userDao().upsert(UjiAkunSintetis.user("kasir-1", Peran.CASHIER, outletId = o))
        d.userDao().upsert(UjiAkunSintetis.user("mgr-1", Peran.MANAGER, outletId = o))
        d.produkDao().upsertKategori(Category(id = "k1", outletId = o, nama = "Umum", createdAt = 1L, updatedAt = 1L))
        d.produkDao().upsert(Product(id = "p1", outletId = o, categoryId = "k1", nama = "Menu Uji", hargaJual = 50_000, stokAwal = 10, stok = 10, createdAt = 1L, updatedAt = 1L))
        repo.shift.bukaShift(o, "kasir-1", 0)
        return repo to d
    }

    private suspend fun bill(d: AppDatabase, id: String, qty: Int, outlet: String = o) {
        d.orderDao().upsertOrder(Order(id = id, outletId = outlet, kasirId = "kasir-1", status = StatusOrder.OPEN, subtotal = 50_000L * qty, total = 50_000L * qty, createdAt = 2L, updatedAt = 2L))
        d.orderDao().upsertItem(OrderItem(id = "it-$id", outletId = outlet, orderId = id, productId = "p1", namaSnapshot = "Menu Uji", hargaSnapshot = 50_000, hppSnapshot = 0, qty = qty, createdAt = 2L, updatedAt = 2L))
    }

    @Test
    fun h04GabungDitolakBilaBillAsalSudahDibayar() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 2); bill(d, "B", 1)
        assertTrue(repo.payment.bayarTunaiPorsi("A", "kasir-1", 50_000, 50_000) is HasilBayarSebagian.Berhasil)
        assertEquals(HasilGabung.SudahAdaPembayaran, repo.mergeSplit.gabung("B", listOf("A"), "kasir-1"))
        // Data tidak berubah: item tetap di A, A tetap OPEN, tagihan B tetap.
        assertEquals(StatusOrder.OPEN, d.orderDao().ambilOrder("A")!!.status)
        assertEquals(1, d.orderDao().ambilItem("A").size)
        assertEquals(50_000L, d.orderDao().ambilOrder("B")!!.total)
    }

    @Test
    fun h04GabungDitolakBilaQrisMasihMenunggu() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 1); bill(d, "B", 1)
        repo.payment.buatPaymentQris("A", "kasir-1", 50_000, "PP-A-1", "qr", 0L, PenyediaGateway.MIDTRANS)!!
        assertEquals(HasilGabung.SudahAdaPembayaran, repo.mergeSplit.gabung("B", listOf("A"), "kasir-1"))
    }

    @Test
    fun h04GabungTanpaPembayaranTetapBerjalan() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 2); bill(d, "B", 1)
        val h = repo.mergeSplit.gabung("B", listOf("A"), "kasir-1")
        assertTrue("hasil: $h", h is HasilGabung.Berhasil)
        assertEquals(StatusOrder.MERGED, d.orderDao().ambilOrder("A")!!.status)
        assertEquals(150_000L, d.orderDao().ambilOrder("B")!!.total)
    }

    @Test
    fun h04GabungBedaOutletDitolak() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 1, outlet = "o-lain"); bill(d, "B", 1)
        assertEquals(HasilGabung.BukanBillTerbuka, repo.mergeSplit.gabung("B", listOf("A"), "kasir-1"))
    }

    @Test
    fun h04SplitDitolakBilaSudahDibayar() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 2)
        repo.payment.bayarTunaiPorsi("A", "kasir-1", 50_000, 50_000)
        assertEquals(HasilSplit.SudahAdaPembayaran, repo.mergeSplit.splitPerItem("A", listOf(PindahItem("it-A", 1)), "kasir-1"))
        assertEquals(2, d.orderDao().ambilItem("A").single().qty)
    }

    @Test
    fun h04SplitTanpaPembayaranTetapBerjalanDanItemGandaDitolak() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 2)
        assertEquals(
            HasilSplit.ItemTidakValid,
            repo.mergeSplit.splitPerItem("A", listOf(PindahItem("it-A", 2), PindahItem("it-A", 2)), "kasir-1"),
        )
        val h = repo.mergeSplit.splitPerItem("A", listOf(PindahItem("it-A", 1)), "kasir-1")
        assertTrue("hasil: $h", h is HasilSplit.Berhasil)
        assertEquals(50_000L, d.orderDao().ambilOrder("A")!!.total)
    }

    @Test
    fun h05EditHargaDenganFormBasiTidakMenimpaStok() = runBlocking {
        val (repo, d) = siapkan()
        val diForm = d.produkDao().ambil("p1")!!
        d.produkDao().tambahStok("p1", -3, 3L) // terjual saat form terbuka
        assertEquals(HasilSimpan.Berhasil, repo.produk.simpanProdukLengkap(diForm.copy(hargaJual = 55_000, stok = 10)))
        val p = d.produkDao().ambil("p1")!!
        assertEquals(7, p.stok)
        assertEquals(10, p.stokAwal)
        assertEquals(55_000L, p.hargaJual)
    }

    @Test
    fun h05UbahStokLewatPenyesuaianTercatatDanTahanHitungUlang() = runBlocking {
        val (repo, d) = siapkan()
        assertEquals(
            HasilSimpan.Berhasil,
            repo.inventory.sesuaikanStok("p1", 15, InventoryRepository.ALASAN_EDIT_FORM_PRODUK, "mgr-1"),
        )
        assertEquals(15, d.produkDao().ambil("p1")!!.stok)
        // Hitung ulang dari histori (seperti setelah sync) tidak menghilangkan +5.
        assertEquals(15, repo.inventory.hitungUlangStok("p1"))
        assertTrue(d.auditDao().daftarAudit(o).any { it.aksi == AksiAudit.PENYESUAIAN_STOK })
    }

    @Test
    fun h05ProdukBaruTetapMemakaiStokAwalDariForm() = runBlocking {
        val (repo, d) = siapkan()
        val baru = Product(id = "p2", outletId = o, categoryId = "k1", nama = "Baru", hargaJual = 10_000, stokAwal = 4, stok = 4, createdAt = 5L, updatedAt = 5L)
        assertEquals(HasilSimpan.Berhasil, repo.produk.simpanProdukLengkap(baru))
        assertEquals(4, d.produkDao().ambil("p2")!!.stok)
    }

    @Test
    fun m05ManagerMembatalkanBillTerbuka() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 1)
        assertEquals(HasilVoidRetur.Berhasil, repo.kasir.checkout.batalkanBillTerbuka("A", "mgr-1", null, "salah input"))
        val a = d.orderDao().ambilOrder("A")!!
        assertEquals(StatusOrder.VOID, a.status)
        assertEquals("salah input", a.alasanVoid)
        assertEquals("stok tidak berubah (belum pernah dipotong)", 10, d.produkDao().ambil("p1")!!.stok)
        assertTrue(d.auditDao().daftarAudit(o).any { it.aksi == AksiAudit.VOID_TRANSAKSI && it.refId == "A" })
    }

    @Test
    fun m05KasirButuhPersetujuanDanAlasanWajib() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 1)
        assertEquals(HasilVoidRetur.ButuhPersetujuanManager, repo.kasir.checkout.batalkanBillTerbuka("A", "kasir-1", null, "salah"))
        assertEquals(HasilVoidRetur.AlasanWajib, repo.kasir.checkout.batalkanBillTerbuka("A", "mgr-1", null, "  "))
        assertEquals(StatusOrder.OPEN, d.orderDao().ambilOrder("A")!!.status)
        assertEquals(HasilVoidRetur.Berhasil, repo.kasir.checkout.batalkanBillTerbuka("A", "kasir-1", "mgr-1", "salah"))
    }

    @Test
    fun m05BillYangSudahDibayarTidakBisaDibatalkan() = runBlocking {
        val (repo, d) = siapkan()
        bill(d, "A", 2)
        repo.payment.bayarTunaiPorsi("A", "kasir-1", 50_000, 50_000)
        assertEquals(HasilVoidRetur.SudahAdaPembayaran, repo.kasir.checkout.batalkanBillTerbuka("A", "mgr-1", null, "salah"))
        assertEquals(StatusOrder.OPEN, d.orderDao().ambilOrder("A")!!.status)
        // Transaksi lunas tidak bisa "dibatalkan" lewat jalur bill terbuka (pakai Void di struk).
        bill(d, "C", 1)
        assertTrue(repo.kasir.checkout.bayarTunai("C", "kasir-1", 50_000, false) is HasilCheckout.Berhasil)
        assertEquals(HasilVoidRetur.TidakDitemukan, repo.kasir.checkout.batalkanBillTerbuka("C", "mgr-1", null, "salah"))
    }
}
