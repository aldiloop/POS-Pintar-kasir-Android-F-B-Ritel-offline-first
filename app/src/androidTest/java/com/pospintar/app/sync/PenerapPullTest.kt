package com.pospintar.app.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.Category
import com.pospintar.app.data.JenisMutasiStok
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.OperasiSync
import com.pospintar.app.data.Order
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.StockMovement
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.data.repository.PayloadSync
import com.pospintar.app.net.HttpClientPalsu
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Uji pull sync ke Room (T10A.5–T10A.7, R43-AC4–AC7, AC12). Instrumented: dua database
 * in-memory (perangkat A dan B) + [HttpClientPalsu] yang menjawab seperti server.
 *
 * Kasus utama (R43-AC12): dua perangkat offline menjual produk yang sama 3 dan 4 unit;
 * setelah keduanya sync, stok di kedua perangkat = stok awal − 7.
 */
@RunWith(AndroidJUnit4::class)
class PenerapPullTest {

    private lateinit var dbA: AppDatabase
    private lateinit var dbB: AppDatabase

    private val outlet = Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L)
    private val kategori = Category(id = "k1", outletId = "o1", nama = "Minuman", createdAt = 1L, updatedAt = 1L)

    private fun produk(stokAwal: Int = 10) = Product(
        id = "p1", outletId = "o1", categoryId = "k1", nama = "Kopi",
        hargaJual = 10_000, stokAwal = stokAwal, stok = stokAwal, createdAt = 1L, updatedAt = 1L,
    )

    private fun buatDb(): AppDatabase {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        return Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .openHelperFactory(SupportOpenHelperFactory("uji-pull".toByteArray()))
            .build()
    }

    @Before
    fun siapkan() = runBlocking {
        dbA = buatDb()
        dbB = buatDb()
        for (db in listOf(dbA, dbB)) {
            db.outletDao().upsert(outlet)
            db.produkDao().upsertKategori(kategori)
            db.produkDao().upsert(produk())
        }
    }

    @After
    fun tutup() {
        dbA.close()
        dbB.close()
    }

    private fun konfigurasi() = KonfigurasiSync("https://contoh.test", "token-oke", "dev-1", "A1")

    /** Push satu antrean lewat [RestSyncApi] + [HttpClientPalsu] yang menjawab accepted. */
    private fun pushDiterima(http: HttpClientPalsu, api: RestSyncApi, antrean: List<com.pospintar.app.data.SyncQueue>) = runBlocking {
        val diterima = antrean.joinToString(",") { "\"${it.entityId}\"" }
        http.antre(http.ok(200, "{\"accepted\":[$diterima],\"rejected\":[],\"serverTime\":2000}"))
        api.kirimBatch(antrean)
    }

    /** JSON pull dengan perubahan yang payload-nya diambil dari builder [PayloadSync]. */
    private fun jsonPull(perubahan: List<Triple<String, String, String>>): String {
        // Triple(entityType, entityId, payloadJson)
        val isi = perubahan.joinToString(",") { (tipe, id, payload) ->
            "{\"entityType\":\"$tipe\",\"entityId\":\"$id\",\"outletId\":\"o1\",\"operasi\":\"UPSERT\",\"updatedAt\":2000,\"payload\":$payload}"
        }
        return "{\"changes\":[$isi],\"nextCursor\":null,\"hasMore\":false,\"serverTime\":2000}"
    }

    @Test
    fun duaPerangkatJualStokJadiAwalMinusTujuh() = runBlocking {
        // Perangkat A jual 3, perangkat B jual 4 (offline, masing-masing catat mutasi + stok lokal).
        val mutasiA = StockMovement(id = "mA", outletId = "o1", productId = "p1", jenis = JenisMutasiStok.SALE, qty = -3, refId = "oA", createdAt = 1000L, updatedAt = 1000L)
        val mutasiB = StockMovement(id = "mB", outletId = "o1", productId = "p1", jenis = JenisMutasiStok.SALE, qty = -4, refId = "oB", createdAt = 1000L, updatedAt = 1000L)
        dbA.stokDao().insert(mutasiA)
        dbA.produkDao().setStok("p1", 7, 1000L)
        dbB.stokDao().insert(mutasiB)
        dbB.produkDao().setStok("p1", 6, 1000L)

        // A push, B pull perubahan A → stok B = 10 − 3 − 4 = 3.
        val httpA = HttpClientPalsu()
        val apiA = RestSyncApi(httpA, konfigurasi())
        pushDiterima(httpA, apiA, listOf(PayloadSync.mutasi(mutasiA, 1000L)))
        val httpB = HttpClientPalsu()
        val apiB = RestSyncApi(httpB, konfigurasi())
        httpB.antre(httpB.ok(200, jsonPull(listOf(Triple("stock_movements", "mA", PayloadSync.mutasi(mutasiA, 1000L).payload)))))
        val pullB = apiB.pull("o1", null) as HasilPull.Sukses
        PenerapPull(dbB).terapkan("o1", pullB.perubahan, 2000L)
        assertEquals(3, dbB.produkDao().ambil("p1")!!.stok)

        // B push, A pull perubahan B → stok A juga 3.
        val httpB2 = HttpClientPalsu()
        val apiB2 = RestSyncApi(httpB2, konfigurasi())
        pushDiterima(httpB2, apiB2, listOf(PayloadSync.mutasi(mutasiB, 1000L)))
        val httpA2 = HttpClientPalsu()
        val apiA2 = RestSyncApi(httpA2, konfigurasi())
        httpA2.antre(httpA2.ok(200, jsonPull(listOf(Triple("stock_movements", "mB", PayloadSync.mutasi(mutasiB, 1000L).payload)))))
        val pullA = apiA2.pull("o1", null) as HasilPull.Sukses
        PenerapPull(dbA).terapkan("o1", pullA.perubahan, 2000L)
        assertEquals(3, dbA.produkDao().ambil("p1")!!.stok)
    }

    @Test
    fun lwwPendatangLamaDitolakPendatangBaruDiterima() = runBlocking {
        // Lokal di B sudah diubah (updatedAt 2000, harga 15.000).
        val lokal = dbB.produkDao().ambil("p1")!!.copy(hargaJual = 15_000, updatedAt = 2000L)
        dbB.produkDao().upsert(lokal)
        // Pull perubahan lama (updatedAt 1000, harga 12.000) → ditolak.
        val lama = produk().copy(hargaJual = 12_000, updatedAt = 1000L)
        val http = HttpClientPalsu()
        val api = RestSyncApi(http, konfigurasi())
        http.antre(http.ok(200, jsonPull(listOf(Triple("products", "p1", PayloadSync.produk(lama, 1000L).payload)))))
        // jsonPull memakai updatedAt 2000 untuk semua; ganti manual agar kasus ini valid:
        val pullLama = (api.pull("o1", null) as HasilPull.Sukses).perubahan
            .map { it.copy(updatedAt = 1000L) }
        PenerapPull(dbB).terapkan("o1", pullLama, 3000L)
        assertEquals(15_000L, dbB.produkDao().ambil("p1")!!.hargaJual)
        // Pull perubahan baru (updatedAt 3000, harga 20.000) → diterima.
        val baru = produk().copy(hargaJual = 20_000, updatedAt = 3000L)
        http.antre(http.ok(200, jsonPull(listOf(Triple("products", "p1", PayloadSync.produk(baru, 3000L).payload)))))
        val pullBaru = (api.pull("o1", null) as HasilPull.Sukses).perubahan
            .map { it.copy(updatedAt = 3000L) }
        PenerapPull(dbB).terapkan("o1", pullBaru, 3000L)
        assertEquals(20_000L, dbB.produkDao().ambil("p1")!!.hargaJual)
    }

    @Test
    fun tombstoneMenghapusLunakDanOrderOpenDilewati() = runBlocking {
        val http = HttpClientPalsu()
        val api = RestSyncApi(http, konfigurasi())
        // Tombstone produk.
        val hapusJson = "{\"changes\":[{\"entityType\":\"products\",\"entityId\":\"p1\",\"outletId\":\"o1\",\"operasi\":\"DELETE\",\"updatedAt\":2000,\"payload\":{\"id\":\"p1\",\"deletedAt\":2000}}],\"nextCursor\":null,\"hasMore\":false,\"serverTime\":2000}"
        http.antre(http.ok(200, hapusJson))
        val pullHapus = (api.pull("o1", null) as HasilPull.Sukses)
        PenerapPull(dbB).terapkan("o1", pullHapus.perubahan, 2000L)
        assertNotNull(dbB.produkDao().ambil("p1")!!.deletedAt)
        // Order OPEN dari perangkat lain tidak diterapkan (R43-AC7).
        val orderOpen = Order(id = "oX", outletId = "o1", status = StatusOrder.OPEN, total = 50_000, createdAt = 2000L, updatedAt = 2000L)
        http.antre(http.ok(200, jsonPull(listOf(Triple("orders", "oX", PayloadSync.order(orderOpen, 2000L).payload)))))
        val pullOpen = (api.pull("o1", null) as HasilPull.Sukses)
        val hasil = PenerapPull(dbB).terapkan("o1", pullOpen.perubahan, 2000L)
        assertEquals(0, hasil.diterapkan)
        assertNull(dbB.orderDao().ambilOrder("oX"))
    }

    /** Satu perubahan DELETE (tombstone) untuk [tipe]/[id] di outlet o1 dengan [updatedAt]. */
    private fun tombstone(tipe: String, id: String, updatedAt: Long) =
        PerubahanSync(tipe, id, "o1", OperasiSync.DELETE, updatedAt, "{\"id\":\"$id\",\"deletedAt\":$updatedAt}")

    @Test
    fun tombstoneLamaTidakMenghapusProdukLokalYangLebihBaru() = runBlocking {
        dbB.produkDao().upsert(dbB.produkDao().ambil("p1")!!.copy(hargaJual = 15_000, updatedAt = 3000L))
        val hasil = PenerapPull(dbB).terapkan("o1", listOf(tombstone(PayloadSync.PRODUCT, "p1", 2000L)), 4000L)
        assertEquals(0, hasil.diterapkan)
        assertNull(dbB.produkDao().ambil("p1")!!.deletedAt)
    }

    @Test
    fun tombstoneTidakMenghapusOrderPaidDanPembayarannya() = runBlocking {
        val order = Order(id = "oP", outletId = "o1", status = StatusOrder.PAID, total = 10_000, createdAt = 1000L, updatedAt = 1000L)
        dbB.orderDao().upsertOrder(order)
        val bayar = Payment(id = "pay1", outletId = "o1", orderId = "oP", metode = MetodeBayar.CASH, jumlah = 10_000, status = StatusBayar.SUCCESS, verifikasi = Verifikasi.TUNAI, createdAt = 1000L, updatedAt = 1000L)
        dbB.orderDao().upsertPayment(bayar)
        val hasil = PenerapPull(dbB).terapkan(
            "o1",
            listOf(tombstone(PayloadSync.ORDER, "oP", 5000L), tombstone(PayloadSync.PAYMENT, "pay1", 5000L)),
            6000L,
        )
        assertEquals(0, hasil.diterapkan)
        assertNull(dbB.orderDao().ambilOrder("oP")!!.deletedAt)
        assertNull(dbB.orderDao().ambilPaymentById("pay1")!!.deletedAt)
    }

    @Test
    fun perubahanOutletLainDilewati() = runBlocking {
        // Perubahan produk dari outlet o2 masuk di pull outlet o1: tidak boleh menimpa p1.
        val asing = produk().copy(outletId = "o2", hargaJual = 1, updatedAt = 5000L)
        val c = PerubahanSync(PayloadSync.PRODUCT, "p1", "o2", OperasiSync.UPSERT, 5000L, PayloadSync.produk(asing, 5000L).payload)
        val hasil = PenerapPull(dbB).terapkan("o1", listOf(c), 6000L)
        assertEquals(0, hasil.diterapkan)
        assertEquals(10_000L, dbB.produkDao().ambil("p1")!!.hargaJual)
    }

    @Test
    fun produkHargaNegatifDitolak() = runBlocking {
        val rusak = produk().copy(hargaJual = -5_000, updatedAt = 5000L)
        val c = PerubahanSync(PayloadSync.PRODUCT, "p1", "o1", OperasiSync.UPSERT, 5000L, PayloadSync.produk(rusak, 5000L).payload)
        val hasil = PenerapPull(dbB).terapkan("o1", listOf(c), 6000L)
        assertEquals(0, hasil.diterapkan)
        assertEquals(10_000L, dbB.produkDao().ambil("p1")!!.hargaJual)
    }

    @Test
    fun kasirTidakDinaikkanJadiOwner() = runBlocking {
        val kasir = User(id = "u1", outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1000L)
        dbB.userDao().upsert(kasir)
        val naik = kasir.copy(outletId = null, peran = Peran.OWNER, updatedAt = 5000L)
        val c1 = PerubahanSync(PayloadSync.USER, "u1", "o1", OperasiSync.UPSERT, 5000L, PayloadSync.pengguna(naik, 5000L).payload)
        PenerapPull(dbB).terapkan("o1", listOf(c1), 6000L)
        val hasil = dbB.userDao().ambil("u1")!!
        assertEquals(Peran.CASHIER, hasil.peran)
        assertEquals("o1", hasil.outletId)
        // Owner baru dari pull juga ditolak.
        val ownerBaru = User(id = "u9", outletId = null, nama = "Owner Lain", peran = Peran.OWNER, createdAt = 1L, updatedAt = 5000L)
        val c2 = PerubahanSync(PayloadSync.USER, "u9", "", OperasiSync.UPSERT, 5000L, PayloadSync.pengguna(ownerBaru, 5000L).payload)
        PenerapPull(dbB).terapkan("o1", listOf(c2), 6000L)
        assertNull(dbB.userDao().ambil("u9"))
    }

    @Test
    fun terapkanDuaKaliIdempoten() = runBlocking {
        val mutasi = StockMovement(id = "m1", outletId = "o1", productId = "p1", jenis = JenisMutasiStok.SALE, qty = -2, refId = "o1", createdAt = 1000L, updatedAt = 1000L)
        val http = HttpClientPalsu()
        val api = RestSyncApi(http, konfigurasi())
        val json = jsonPull(listOf(Triple("stock_movements", "m1", PayloadSync.mutasi(mutasi, 1000L).payload)))
        http.antre(http.ok(200, json))
        http.antre(http.ok(200, json))
        val perubahan = (api.pull("o1", null) as HasilPull.Sukses).perubahan
        PenerapPull(dbB).terapkan("o1", perubahan, 2000L)
        assertEquals(8, dbB.produkDao().ambil("p1")!!.stok)
        val perubahan2 = (api.pull("o1", null) as HasilPull.Sukses).perubahan
        PenerapPull(dbB).terapkan("o1", perubahan2, 2000L)
        assertEquals(8, dbB.produkDao().ambil("p1")!!.stok)
        // Hanya satu mutasi tersimpan (Σ qty tetap −2, bukan −4).
        assertEquals(-2L, dbB.stokDao().totalMutasi("p1"))
    }
}
