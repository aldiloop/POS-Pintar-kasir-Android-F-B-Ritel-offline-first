package com.pospintar.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.data.repository.AuditRepository
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.data.repository.LaporanRepository
import com.pospintar.app.data.repository.PayloadSync
import com.pospintar.app.data.repository.PembelianRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression Tahap E: E4 terima PO dengan "perbarui HPP" mengantrekan sync produk,
 * E5 laporan HPP dan produk terlaris mengurangi unit yang diretur (dan diskon item).
 * Data sintetis, database uji terpisah dari aplikasi.
 */
@RunWith(AndroidJUnit4::class)
class LaporanDanPoIntegritasTest {
    private val namaDb = "uji-laporan-po.db"
    private var db: AppDatabase? = null
    private val o = UjiAkunSintetis.OUTLET

    @After
    fun tutup() {
        db?.close()
        UjiAkunSintetis.hapusDb(namaDb)
    }

    private suspend fun siapkan(): AppDatabase {
        val d = UjiAkunSintetis.bukaDb(namaDb).also { db = it }
        d.outletDao().insert(Outlet(id = o, nama = "Toko Uji", kodeStruk = "UJI", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L))
        d.produkDao().upsertKategori(Category(id = "k1", outletId = o, nama = "Umum", createdAt = 1L, updatedAt = 1L))
        d.produkDao().upsert(
            Product(
                id = "p1", outletId = o, categoryId = "k1", nama = "Teh Botol", hargaJual = 5_000, hpp = 3_000,
                lacakStok = true, createdAt = 1L, updatedAt = 1L,
            )
        )
        d.produkDao().upsert(
            Product(
                id = "p2", outletId = o, categoryId = "k1", nama = "Roti", hargaJual = 8_000, hpp = 4_000,
                lacakStok = true, createdAt = 1L, updatedAt = 1L,
            )
        )
        return d
    }

    private suspend fun buatPoDipesan(d: AppDatabase, hargaP1: Long, hargaP2: Long): String {
        d.pembelianDao().upsertPo(
            PurchaseOrder(id = "po1", outletId = o, supplierId = "s1", status = StatusPo.ORDERED, tanggal = 1L, createdAt = 1L, updatedAt = 1L)
        )
        d.pembelianDao().upsertItemPo(PurchaseOrderItem(id = "pi1", outletId = o, poId = "po1", productId = "p1", qtyPesan = 10, hargaBeli = hargaP1, createdAt = 1L, updatedAt = 1L))
        d.pembelianDao().upsertItemPo(PurchaseOrderItem(id = "pi2", outletId = o, poId = "po1", productId = "p2", qtyPesan = 5, hargaBeli = hargaP2, createdAt = 1L, updatedAt = 1L))
        return "po1"
    }

    @Test
    fun e4TerimaPoPerbaruiHppMengantrekanSyncProduk() = runBlocking {
        val d = siapkan()
        val repo = PembelianRepository(d, AuditRepository(d))
        // p1 harga beli berubah (3.000 → 3.500), p2 sama dengan HPP lama (4.000).
        val po = buatPoDipesan(d, hargaP1 = 3_500, hargaP2 = 4_000)
        val h = repo.terimaBarang(po, emptyMap(), perbaruiHpp = true, bayar = false, userId = null)
        assertEquals(HasilSimpan.Berhasil, h)
        // Kebijakan tetap: HPP = harga beli terakhir.
        val p1 = d.produkDao().ambil("p1")!!
        assertEquals(3_500L, p1.hpp)
        assertEquals(10, p1.stok)
        val antreanProduk = d.syncDao().ambilSemua().filter { it.entityType == PayloadSync.PRODUCT }
        assertEquals(listOf("p1"), antreanProduk.map { it.entityId })
        assertTrue(antreanProduk.single().payload.contains("\"hpp\":3500"))
    }

    @Test
    fun e4TerimaPoTanpaPerbaruiHppTidakMengantrekanProduk() = runBlocking {
        val d = siapkan()
        val repo = PembelianRepository(d, AuditRepository(d))
        val po = buatPoDipesan(d, hargaP1 = 3_500, hargaP2 = 4_500)
        repo.terimaBarang(po, emptyMap(), perbaruiHpp = false, bayar = false, userId = null)
        assertEquals(3_000L, d.produkDao().ambil("p1")!!.hpp)
        assertTrue(d.syncDao().ambilSemua().none { it.entityType == PayloadSync.PRODUCT })
    }

    private suspend fun isiPenjualan(d: AppDatabase) {
        d.orderDao().insertOrder(
            Order(id = "or1", outletId = o, status = StatusOrder.PAID, subtotal = 40_000, total = 40_000, dibayarPada = 1_000L, createdAt = 1_000L, updatedAt = 1_000L)
        )
        // p1: 4 unit @5.000, HPP 3.000, diskon item 2.000 (baris), 1 unit diretur.
        // p2: 1 dus isi 3 (faktor 3) @24.000, HPP 12.000 per dus, diretur penuh.
        d.orderDao().insertItemSemua(
            listOf(
                OrderItem(
                    id = "oi1", outletId = o, orderId = "or1", productId = "p1", namaSnapshot = "Teh Botol",
                    hargaSnapshot = 5_000, hppSnapshot = 3_000, qty = 4, diskonItem = 2_000, qtyRetur = 1,
                    createdAt = 1_000L, updatedAt = 1_000L,
                ),
                OrderItem(
                    id = "oi2", outletId = o, orderId = "or1", productId = "p2", namaSnapshot = "Roti",
                    hargaSnapshot = 24_000, hppSnapshot = 12_000, qty = 1, faktorSatuan = 3, qtyRetur = 1,
                    createdAt = 1_000L, updatedAt = 1_000L,
                ),
            )
        )
    }

    @Test
    fun e5TotalHppMengurangiUnitDiretur() = runBlocking {
        val d = siapkan()
        isiPenjualan(d)
        // p1: 3.000 x (4 - 1) = 9.000; p2 diretur penuh = 0 (tanpa faktorSatuan).
        assertEquals(9_000L, d.laporanDao().totalHpp(o, 0L, 2_000L))
        assertEquals(9_000L, LaporanRepository(d).ringkasan(o, 0L, 2_000L).hpp)
    }

    @Test
    fun e5ProdukTerlarisMengurangiReturDanDiskonItem() = runBlocking {
        val d = siapkan()
        isiPenjualan(d)
        // p1 sisa 3 unit: 5.000 x 3 - (2.000 - 2.000 x 1 / 4) = 15.000 - 1.500 = 13.500.
        // p2 diretur penuh: tidak muncul di daftar.
        val perQty = d.laporanDao().topProdukQty(o, 0L, 2_000L)
        assertEquals(listOf("p1"), perQty.map { it.productId })
        assertEquals(3L, perQty.single().qty)
        assertEquals(13_500L, perQty.single().omzet)
        val perOmzet = d.laporanDao().topProdukOmzet(o, 0L, 2_000L)
        assertEquals(perQty, perOmzet)
    }

    @Test
    fun e5TanpaReturNilaiBarisSamaDenganHargaKaliQtyMinusDiskon() = runBlocking {
        val d = siapkan()
        d.orderDao().insertOrder(
            Order(id = "or2", outletId = o, status = StatusOrder.PAID, total = 27_000, dibayarPada = 1_000L, createdAt = 1_000L, updatedAt = 1_000L)
        )
        d.orderDao().insertItemSemua(
            listOf(
                OrderItem(
                    id = "oi3", outletId = o, orderId = "or2", productId = "p2", namaSnapshot = "Roti",
                    hargaSnapshot = 10_000, hppSnapshot = 5_000, qty = 3, faktorSatuan = 2, diskonItem = 3_000,
                    createdAt = 1_000L, updatedAt = 1_000L,
                ),
            )
        )
        val top = d.laporanDao().topProdukQty(o, 0L, 2_000L).single()
        assertEquals(6L, top.qty)
        assertEquals(27_000L, top.omzet)
        assertEquals(15_000L, d.laporanDao().totalHpp(o, 0L, 2_000L))
    }

    @Test
    fun e5ProdukTerlarisSatuanBesarMengalikanQtyBersihDenganFaktor() = runBlocking {
        val d = siapkan()
        d.orderDao().insertOrder(
            Order(id = "or4", outletId = o, status = StatusOrder.PAID, total = 44_000, dibayarPada = 1_000L, createdAt = 1_000L, updatedAt = 1_000L)
        )
        d.orderDao().insertItemSemua(
            listOf(
                OrderItem(
                    id = "oi6", outletId = o, orderId = "or4", productId = "p2", namaSnapshot = "Roti",
                    hargaSnapshot = 24_000, hppSnapshot = 12_000, qty = 2, qtyRetur = 1, faktorSatuan = 3,
                    diskonItem = 4_000, createdAt = 1_000L, updatedAt = 1_000L,
                ),
            )
        )

        val top = d.laporanDao().topProdukQty(o, 0L, 2_000L).single()

        assertEquals(3L, top.qty)
        assertEquals(22_000L, top.omzet)
        assertEquals(12_000L, d.laporanDao().totalHpp(o, 0L, 2_000L))
    }

    @Test
    fun setoranKonsinyasiMengurangiReturPenuhDanMemakaiFaktorSatuanUntukQty() = runBlocking {
        val d = siapkan()
        val produk = d.produkDao().ambil("p1")!!
        d.produkDao().upsert(produk.copy(isKonsinyasi = true, namaPenitip = "Bu Rina"))
        val produkLain = d.produkDao().ambil("p2")!!
        d.produkDao().upsert(produkLain.copy(isKonsinyasi = true, namaPenitip = "Pak Budi"))
        d.orderDao().insertOrder(
            Order(id = "or3", outletId = o, status = StatusOrder.PAID, total = 56_000, dibayarPada = 1_000L, createdAt = 1_000L, updatedAt = 1_000L)
        )
        d.orderDao().insertItemSemua(
            listOf(
                OrderItem(
                    id = "oi4", outletId = o, orderId = "or3", productId = "p1", namaSnapshot = "Teh Botol",
                    hargaSnapshot = 24_000, hppSnapshot = 12_000, qty = 2, qtyRetur = 1, faktorSatuan = 3,
                    createdAt = 1_000L, updatedAt = 1_000L,
                ),
                OrderItem(
                    id = "oi5", outletId = o, orderId = "or3", productId = "p2", namaSnapshot = "Roti",
                    hargaSnapshot = 8_000, hppSnapshot = 4_000, qty = 1, qtyRetur = 1,
                    createdAt = 1_000L, updatedAt = 1_000L,
                ),
            )
        )

        val setoran = d.tokoDao().setoranKonsinyasi(o, 0L, 2_000L)

        assertEquals(1, setoran.size)
        assertEquals("Bu Rina", setoran.single().namaPenitip)
        assertEquals(3L, setoran.single().qtyTerjual)
        assertEquals(24_000L, setoran.single().totalJual)
        assertEquals(12_000L, setoran.single().totalSetor)
    }
}
