package com.pospintar.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.data.repository.AuditRepository
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.data.repository.PayloadSync
import com.pospintar.app.data.repository.PembelianRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression Tahap E: E4 terima PO dengan "perbarui HPP" mengantrekan sync produk.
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
}
