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
import com.pospintar.app.data.repository.HasilGabung
import com.pospintar.app.data.repository.HasilSplit
import com.pospintar.app.data.repository.ItemRonde
import com.pospintar.app.data.repository.MergeSplitUseCase
import com.pospintar.app.data.repository.PindahItem
import com.pospintar.app.data.repository.RoomPortKasir
import com.pospintar.app.data.repository.RoomPortMeja
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Uji gabung & split bill (T12, R13–R14) dengan database Room file sungguhan.
 * Kriteria: gabung 3 bill totalnya benar; split bagian dijumlahkan sama dengan total awal;
 * tidak ada omzet ganda (bill asal MERGED, bukan PAID); meja kosong hanya setelah semua
 * bagian lunas.
 */
@RunWith(AndroidJUnit4::class)
class MergeSplitTest {

    private lateinit var db: AppDatabase
    private lateinit var billMeja: BillMejaUseCase
    private lateinit var mergeSplit: MergeSplitUseCase
    private lateinit var checkout: CheckoutUseCase

    private fun bukaDb(): AppDatabase {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        return Room.databaseBuilder(context, AppDatabase::class.java, "uji-merge-split.db")
            .openHelperFactory(SupportOpenHelperFactory("uji-ms".toByteArray()))
            .build()
    }

    @Before
    fun siapkan() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("uji-merge-split.db").delete()
        db = bukaDb()
        db.outletDao().upsert(Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsertKategori(Category(id = "k1", outletId = "o1", nama = "Menu", createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsert(Product(id = "p1", outletId = "o1", categoryId = "k1", nama = "Nasi Goreng", hargaJual = 15_000, stokAwal = 100, stok = 100, tipe = TipeProduk.MENU, createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsert(Product(id = "p2", outletId = "o1", categoryId = "k1", nama = "Es Teh", hargaJual = 5_000, stokAwal = 100, stok = 100, tipe = TipeProduk.MENU, createdAt = 1L, updatedAt = 1L))
        for (i in 1..3) {
            db.mejaDao().upsert(DiningTable(id = "m$i", outletId = "o1", nomor = i, nama = "Meja $i", createdAt = 1L, updatedAt = 1L))
        }
        db.userDao().upsert(User(id = "kasir-1", outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L))
        val port = RoomPortKasir(db)
        billMeja = BillMejaUseCase(port, RoomPortMeja(db))
        mergeSplit = MergeSplitUseCase(port, RoomPortMeja(db))
        checkout = CheckoutUseCase(port)
    }

    @After
    fun tutup() {
        db.close()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("uji-merge-split.db").delete()
        File(context.getDatabasePath("uji-merge-split.db").path + "-wal").delete()
        File(context.getDatabasePath("uji-merge-split.db").path + "-shm").delete()
    }

    private suspend fun bukaBill(mejaId: String, vararg ronde: List<ItemRonde>): String {
        val order = (billMeja.bukaBill("o1", mejaId, "kasir-1") as HasilBukaBill.Berhasil).order
        for (r in ronde) billMeja.tambahRonde(order.id, r)
        return order.id
    }

    @Test
    fun gabungTigaBillTotalBenarTanpaOmzetGanda() = runBlocking {
        val b1 = bukaBill("m1", listOf(ItemRonde("p1", 2))) // 30.000
        val b2 = bukaBill("m2", listOf(ItemRonde("p2", 3))) // 15.000
        val b3 = bukaBill("m3", listOf(ItemRonde("p1", 1), ItemRonde("p2", 1))) // 20.000
        val hasil = mergeSplit.gabung(b1, listOf(b2, b3), "kasir-1")
        assertTrue(hasil is HasilGabung.Berhasil)
        assertEquals(65_000L, (hasil as HasilGabung.Berhasil).orderTujuan.total)
        // Bill asal jadi MERGED (bukan PAID) — laporan omzet tidak menghitungnya dua kali.
        assertEquals(StatusOrder.MERGED, db.orderDao().ambilOrder(b2)!!.status)
        assertEquals(StatusOrder.MERGED, db.orderDao().ambilOrder(b3)!!.status)
        assertEquals(b1, db.orderDao().ambilOrder(b2)!!.digabungKeId)
        // Meja asal kosong, meja tujuan tetap terisi.
        assertEquals(StatusMeja.EMPTY, db.mejaDao().ambil("m2")!!.status)
        assertEquals(StatusMeja.EMPTY, db.mejaDao().ambil("m3")!!.status)
        assertEquals(StatusMeja.OCCUPIED, db.mejaDao().ambil("m1")!!.status)
        // Semua item pindah ke bill tujuan: 3 + 3 + 2 = 8 baris? (2 baris b1 + 3? tidak:
        // b1 1 baris, b2 1 baris, b3 2 baris → 4 baris).
        assertEquals(4, db.orderDao().ambilItem(b1).size)
    }

    @Test
    fun splitPerItemSebagianQtyJumlahTotalTetap() = runBlocking {
        val b1 = bukaBill("m1", listOf(ItemRonde("p1", 3), ItemRonde("p2", 2))) // 55.000
        val itemNasi = db.orderDao().ambilItem(b1).first { it.productId == "p1" }
        val hasil = mergeSplit.splitPerItem(b1, listOf(PindahItem(itemNasi.id, 2)), "kasir-1")
        assertTrue(hasil is HasilSplit.Berhasil)
        val sub = (hasil as HasilSplit.Berhasil).subBill
        assertEquals(30_000L, sub.total) // 2 × 15.000
        assertEquals(25_000L, db.orderDao().ambilOrder(b1)!!.total) // 1 × 15.000 + 2 × 5.000
        assertEquals(55_000L, sub.total + db.orderDao().ambilOrder(b1)!!.total)
        assertEquals(b1, sub.splitDariId)
        assertEquals("m1", sub.tableId)
    }

    @Test
    fun mejaKosongHanyaSetelahSemuaBagianLunas() = runBlocking {
        val b1 = bukaBill("m1", listOf(ItemRonde("p1", 2))) // 30.000
        val itemNasi = db.orderDao().ambilItem(b1).first()
        val sub = (mergeSplit.splitPerItem(b1, listOf(PindahItem(itemNasi.id, 1)), "kasir-1") as HasilSplit.Berhasil).subBill
        // Bayar sub-bill dulu (15.000) → meja masih Terisi karena bill utama masih OPEN.
        checkout.bayarTunai(sub.id, "kasir-1", 15_000, false)
        billMeja.kosongkanMejaUntukOrder(sub.id)
        assertEquals(StatusMeja.OCCUPIED, db.mejaDao().ambil("m1")!!.status)
        // Bayar bill utama (15.000) → meja kosong.
        checkout.bayarTunai(b1, "kasir-1", 15_000, false)
        billMeja.kosongkanMejaUntukOrder(b1)
        assertEquals(StatusMeja.EMPTY, db.mejaDao().ambil("m1")!!.status)
    }
}
