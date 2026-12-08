package com.pospintar.app.meja

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.Category
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.StatusMeja
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.data.repository.BillMejaUseCase
import com.pospintar.app.data.repository.CheckoutUseCase
import com.pospintar.app.data.repository.HasilBukaBill
import com.pospintar.app.data.repository.HasilKurangiRonde
import com.pospintar.app.data.repository.HasilPindah
import com.pospintar.app.data.repository.HasilRonde
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.data.repository.ItemRonde
import com.pospintar.app.data.repository.MejaRepository
import com.pospintar.app.data.repository.RoomPortKasir
import com.pospintar.app.data.repository.RoomPortMeja
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Uji bill meja F&B (T11, R11–R12) dengan database Room file sungguhan.
 * Kriteria: status meja selalu konsisten dengan bill (buka, tambah ronde, pindah, lunas, void);
 * bill bertahan setelah restart perangkat (diuji dengan tutup + buka ulang file DB).
 */
@RunWith(AndroidJUnit4::class)
class BillMejaTest {

    private lateinit var db: AppDatabase
    private lateinit var useCase: BillMejaUseCase
    private lateinit var mejaRepo: MejaRepository
    private lateinit var checkout: CheckoutUseCase

    private val kasir = User(id = "kasir-1", outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
    private val manager = User(id = "mgr-1", outletId = "o1", nama = "Manager", peran = Peran.MANAGER, createdAt = 1L, updatedAt = 1L)

    private fun bukaDb(): AppDatabase {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        return Room.databaseBuilder(context, AppDatabase::class.java, "uji-meja.db")
            .openHelperFactory(SupportOpenHelperFactory("uji-meja".toByteArray()))
            .build()
    }

    @Before
    fun siapkan() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("uji-meja.db").delete()
        db = bukaDb()
        db.outletDao().upsert(Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsertKategori(Category(id = "k1", outletId = "o1", nama = "Menu", createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsert(Product(id = "p1", outletId = "o1", categoryId = "k1", nama = "Nasi Goreng", hargaJual = 15_000, stokAwal = 10, stok = 10, tipe = TipeProduk.MENU, createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsert(Product(id = "p2", outletId = "o1", categoryId = "k1", nama = "Es Teh", hargaJual = 5_000, stokAwal = 10, stok = 10, tipe = TipeProduk.MENU, createdAt = 1L, updatedAt = 1L))
        db.mejaDao().upsert(DiningTable(id = "m1", outletId = "o1", nomor = 1, nama = "Meja 1", createdAt = 1L, updatedAt = 1L))
        db.mejaDao().upsert(DiningTable(id = "m2", outletId = "o1", nomor = 2, nama = "Meja 2", createdAt = 1L, updatedAt = 1L))
        db.userDao().upsert(kasir)
        db.userDao().upsert(manager)
        val port = RoomPortKasir(db)
        useCase = BillMejaUseCase(port, RoomPortMeja(db))
        mejaRepo = MejaRepository(db)
        checkout = CheckoutUseCase(port)
    }

    @After
    fun tutup() {
        db.close()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("uji-meja.db").delete()
        // Bersihkan file pendamping SQLCipher bila ada.
        File(context.getDatabasePath("uji-meja.db").path + "-wal").delete()
        File(context.getDatabasePath("uji-meja.db").path + "-shm").delete()
    }

    private suspend fun bukaBillMeja1() =
        (useCase.bukaBill("o1", "m1", "kasir-1") as HasilBukaBill.Berhasil).order

    @Test
    fun bukaBillMembuatBillDanMejaTerisi() = runBlocking {
        val order = bukaBillMeja1()
        assertEquals(StatusOrder.OPEN, order.status)
        assertEquals("m1", order.tableId)
        val meja = db.mejaDao().ambil("m1")!!
        assertEquals(StatusMeja.OCCUPIED, meja.status)
        assertEquals(order.id, meja.billAktifId)
        // Buka lagi → bill yang sama, bukan bill baru.
        val lagi = useCase.bukaBill("o1", "m1", "kasir-1") as HasilBukaBill.Berhasil
        assertEquals(order.id, lagi.order.id)
    }

    @Test
    fun tambahRondeDanSimpanRonde() = runBlocking {
        val order = bukaBillMeja1()
        val r1 = useCase.tambahRonde(order.id, listOf(ItemRonde("p1", 2), ItemRonde("p2", 1)))
        assertTrue(r1 is HasilRonde.Berhasil)
        assertEquals(1, (r1 as HasilRonde.Berhasil).ronde)
        val r2 = useCase.tambahRonde(order.id, listOf(ItemRonde("p2", 2)))
        assertEquals(2, (r2 as HasilRonde.Berhasil).ronde)
        val simpan = useCase.simpanRonde(order.id, 1)
        assertTrue(simpan is HasilRonde.Berhasil)
        val items = db.orderDao().ambilItem(order.id)
        assertTrue(items.filter { it.ronde == 1 }.all { it.rondeTerkirim })
        assertTrue(items.filter { it.ronde == 2 }.none { it.rondeTerkirim })
        // Total bill = 2×15.000 + 1×5.000 + 2×5.000 = 45.000.
        assertEquals(45_000L, db.orderDao().ambilOrder(order.id)!!.total)
    }

    @Test
    fun kurangiItemTerkirimButuhManager() = runBlocking {
        val order = bukaBillMeja1()
        useCase.tambahRonde(order.id, listOf(ItemRonde("p1", 2)))
        useCase.simpanRonde(order.id, 1)
        val item = db.orderDao().ambilItem(order.id).first()
        // Kasir sebagai penyetuju → ditolak.
        assertEquals(
            HasilKurangiRonde.BukanManager,
            useCase.ubahQtyItemTerkirim(order.id, item.id, 1, "kasir-1", "kasir-1"),
        )
        // Manager menyetujui → berhasil + audit tercatat.
        assertEquals(
            HasilKurangiRonde.Berhasil,
            useCase.ubahQtyItemTerkirim(order.id, item.id, 1, "kasir-1", "mgr-1"),
        )
        assertEquals(1, db.orderDao().ambilItem(order.id).first().qty)
        val audit = db.auditDao().observe("o1", 10).first()
        assertTrue(audit.any { it.aksi == com.pospintar.app.data.AksiAudit.KURANGI_ITEM_RONDE })
    }

    @Test
    fun pindahBillMengosongkanMejaAsal() = runBlocking {
        val order = bukaBillMeja1()
        useCase.tambahRonde(order.id, listOf(ItemRonde("p1", 1)))
        assertEquals(HasilPindah.Berhasil, useCase.pindahBill(order.id, "m2", "kasir-1"))
        assertEquals(StatusMeja.EMPTY, db.mejaDao().ambil("m1")!!.status)
        assertNull(db.mejaDao().ambil("m1")!!.billAktifId)
        val meja2 = db.mejaDao().ambil("m2")!!
        assertEquals(StatusMeja.OCCUPIED, meja2.status)
        assertEquals(order.id, meja2.billAktifId)
        assertEquals("m2", db.orderDao().ambilOrder(order.id)!!.tableId)
    }

    @Test
    fun checkoutMengosongkanMeja() = runBlocking {
        val order = bukaBillMeja1()
        useCase.tambahRonde(order.id, listOf(ItemRonde("p1", 1)))
        val hasil = checkout.bayarTunai(order.id, "kasir-1", 20_000, false)
        assertTrue(hasil is com.pospintar.app.data.repository.HasilCheckout.Berhasil)
        useCase.kosongkanMejaUntukOrder(order.id)
        assertEquals(StatusMeja.EMPTY, db.mejaDao().ambil("m1")!!.status)
        // Stok berkurang saat checkout (R12-AC6): 10 − 1 = 9.
        assertEquals(9, db.produkDao().ambil("p1")!!.stok)
    }

    @Test
    fun hapusMejaTerisiDitolak() = runBlocking {
        bukaBillMeja1()
        val hasil = mejaRepo.hapus("m1")
        assertTrue(hasil is HasilSimpan.Ditolak)
        assertEquals(HasilSimpan.Alasan.MEJA_TERISI, (hasil as HasilSimpan.Ditolak).alasan)
        assertTrue(db.mejaDao().ambil("m1") != null)
    }

    @Test
    fun billBertahanSetelahRestart() = runBlocking {
        val order = bukaBillMeja1()
        useCase.tambahRonde(order.id, listOf(ItemRonde("p1", 1)))
        db.close()
        db = bukaDb()
        val port = RoomPortKasir(db)
        useCase = BillMejaUseCase(port, RoomPortMeja(db))
        val orderLagi = db.orderDao().ambilOrder(order.id)!!
        assertEquals(StatusOrder.OPEN, orderLagi.status)
        assertEquals(1, db.orderDao().ambilItem(order.id).size)
        val meja = db.mejaDao().ambil("m1")!!
        assertEquals(StatusMeja.OCCUPIED, meja.status)
        assertEquals(order.id, meja.billAktifId)
    }
}
