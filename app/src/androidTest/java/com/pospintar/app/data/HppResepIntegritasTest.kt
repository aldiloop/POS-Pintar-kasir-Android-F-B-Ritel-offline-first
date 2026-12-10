package com.pospintar.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.data.repository.BahanBakuRepository
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.data.repository.HasilSimpanResep
import com.pospintar.app.data.repository.ProdukRepository
import com.pospintar.app.util.AlasanTolakResep
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression Tahap E (layar HPP & Bahan Baku): E1 simpan produk + resep + HPP satu transaksi,
 * E2 ubah harga bahan menghitung ulang HPP menu pemakainya.
 * Data sintetis, database uji terpisah dari aplikasi.
 */
@RunWith(AndroidJUnit4::class)
class HppResepIntegritasTest {
    private val namaDb = "uji-hpp-resep.db"
    private var db: AppDatabase? = null
    private val o = UjiAkunSintetis.OUTLET

    @After
    fun tutup() {
        db?.close()
        UjiAkunSintetis.hapusDb(namaDb)
    }

    private suspend fun siapkan(): AppDatabase {
        val d = UjiAkunSintetis.bukaDb(namaDb).also { db = it }
        d.outletDao().insert(Outlet(id = o, nama = "Toko Uji", kodeStruk = "UJI", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L))
        d.produkDao().upsertKategori(Category(id = "k1", outletId = o, nama = "Umum", createdAt = 1L, updatedAt = 1L))
        d.produkDao().upsert(
            Product(
                id = "m1", outletId = o, categoryId = "k1", nama = "Menu Uji", hargaJual = 20_000, hpp = 1_000,
                tipe = TipeProduk.MENU, lacakStok = false, createdAt = 1L, updatedAt = 1L,
            )
        )
        d.bahanBakuDao().upsert(BahanBaku(id = "b1", outletId = o, nama = "Ayam", satuan = "gram", hargaPerSatuan = 50, createdAt = 1L, updatedAt = 1L))
        d.bahanBakuDao().upsert(BahanBaku(id = "b2", outletId = o, nama = "Beras", satuan = "gram", hargaPerSatuan = 10, createdAt = 1L, updatedAt = 1L))
        d.bahanBakuDao().upsert(BahanBaku(id = "bx", outletId = o, nama = "Lama", satuan = "gram", hargaPerSatuan = 5, aktif = false, createdAt = 1L, updatedAt = 1L))
        d.resepDao().upsert(ResepItem(id = "r1", outletId = o, productId = "m1", bahanId = "b1", qtyPerPorsi = 20.0, createdAt = 1L, updatedAt = 1L))
        return d
    }

    @Test
    fun e1BahanNonaktifBaruMembatalkanSeluruhSimpan() = runBlocking {
        val d = siapkan()
        val bb = BahanBakuRepository(d)
        val pr = ProdukRepository(d)
        val produk = d.produkDao().ambil("m1")!!.copy(hargaJual = 99_000)
        val antreanAwal = d.syncDao().ambilSemua().size
        val h = bb.simpanResepLengkap(produk, mapOf("b2" to 100.0, "bx" to 1.0)) { pr.simpanProdukLengkap(it) }
        assertEquals(HasilSimpanResep.ResepDitolak(AlasanTolakResep.BAHAN_NONAKTIF, "bx"), h)
        // Tidak ada yang berubah: harga jual, HPP, resep, antrean sync.
        val p = d.produkDao().ambil("m1")!!
        assertEquals(20_000L, p.hargaJual)
        assertEquals(1_000L, p.hpp)
        assertEquals(listOf("r1"), d.resepDao().ambilPerProduk("m1").map { it.id })
        assertEquals(antreanAwal, d.syncDao().ambilSemua().size)
    }

    @Test
    fun e1ProdukDitolakTidakMengubahResep() = runBlocking {
        val d = siapkan()
        val bb = BahanBakuRepository(d)
        val produk = d.produkDao().ambil("m1")!!
        val h = bb.simpanResepLengkap(produk, mapOf("b2" to 100.0)) { HasilSimpan.Ditolak(HasilSimpan.Alasan.NAMA_KOSONG) }
        assertEquals(HasilSimpanResep.ProdukDitolak(HasilSimpan.Alasan.NAMA_KOSONG), h)
        assertEquals(listOf("b1"), d.resepDao().ambilPerProduk("m1").map { it.bahanId })
    }

    @Test
    fun e1ExceptionSetelahSimpanProdukMembatalkanSemuanya() = runBlocking {
        val d = siapkan()
        val bb = BahanBakuRepository(d)
        val pr = ProdukRepository(d)
        val produk = d.produkDao().ambil("m1")!!.copy(hargaJual = 99_000)
        val gagal = runCatching {
            bb.simpanResepLengkap(produk, mapOf("b2" to 100.0)) {
                pr.simpanProdukLengkap(it)
                throw IllegalStateException("uji")
            }
        }
        assertTrue(gagal.isFailure)
        assertEquals(20_000L, d.produkDao().ambil("m1")!!.hargaJual)
        assertEquals(listOf("b1"), d.resepDao().ambilPerProduk("m1").map { it.bahanId })
    }

    @Test
    fun e1SimpanValidMenggantiResepDanHpp() = runBlocking {
        val d = siapkan()
        val bb = BahanBakuRepository(d)
        val pr = ProdukRepository(d)
        val produk = d.produkDao().ambil("m1")!!.copy(hargaJual = 25_000)
        val h = bb.simpanResepLengkap(produk, mapOf("b1" to 100.0, "b2" to 150.0)) { pr.simpanProdukLengkap(it) }
        assertTrue("hasil: $h", h is HasilSimpanResep.Berhasil)
        // Produk uji tanpa tenaga kerja/overhead, jadi HPP = bahan: 100 x 50 + 150 x 10 = 6.500.
        val p = d.produkDao().ambil("m1")!!
        assertEquals(6_500L, p.hpp)
        assertEquals(25_000L, p.hargaJual)
        val resep = d.resepDao().ambilPerProduk("m1").associateBy { it.bahanId }
        assertEquals(setOf("b1", "b2"), resep.keys)
        assertEquals("r1", resep["b1"]!!.id)
        assertTrue(d.syncDao().ambilSemua().any { it.entityId == "m1" })
    }

    @Test
    fun e2UbahHargaBahanMenghitungUlangHppMenuDanMengantrekanSync() = runBlocking {
        val d = siapkan()
        val bb = BahanBakuRepository(d)
        // Resep m1 = 20 gram b1. Harga b1 50 → 80: HPP 20 x 80 = 1.600.
        val h = bb.simpanBahan(d.bahanBakuDao().ambil("b1")!!.copy(hargaPerSatuan = 80))
        assertEquals(HasilSimpan.Berhasil, h)
        assertEquals(1_600L, d.produkDao().ambil("m1")!!.hpp)
        assertTrue(d.syncDao().ambilSemua().any { it.entityId == "m1" })
    }

    @Test
    fun e2UbahNamaBahanTanpaUbahHargaTidakMenyentuhProduk() = runBlocking {
        val d = siapkan()
        val bb = BahanBakuRepository(d)
        bb.simpanBahan(d.bahanBakuDao().ambil("b1")!!.copy(nama = "Ayam Fillet"))
        assertEquals(1_000L, d.produkDao().ambil("m1")!!.hpp)
        assertTrue(d.syncDao().ambilSemua().none { it.entityId == "m1" })
    }

    @Test
    fun e1BahanNonaktifLamaTetapBoleh() = runBlocking {
        val d = siapkan()
        d.resepDao().upsert(ResepItem(id = "rx", outletId = o, productId = "m1", bahanId = "bx", qtyPerPorsi = 2.0, createdAt = 1L, updatedAt = 1L))
        val bb = BahanBakuRepository(d)
        val pr = ProdukRepository(d)
        val produk = d.produkDao().ambil("m1")!!
        val h = bb.simpanResepLengkap(produk, mapOf("b1" to 20.0, "bx" to 4.0)) { pr.simpanProdukLengkap(it) }
        assertTrue("hasil: $h", h is HasilSimpanResep.Berhasil)
        assertEquals(4.0, d.resepDao().ambil("rx")!!.qtyPerPorsi, 0.0)
    }

    /** Keputusan Owner 1: hitung ulang sekali mengubah HPP lama (hanya bahan) menjadi HPP lengkap. */
    @Test
    fun hitungUlangSemuaMenuBerResepMenjadiHppLengkap() = runBlocking {
        val d = siapkan()
        // m1: resep 20 gram x 50 = 1.000 (sama dengan HPP lama), tenaga 300, overhead lewat biayaLain 200.
        d.produkDao().upsert(d.produkDao().ambil("m1")!!.copy(biayaTenagaKerja = 300, biayaLain = 200))
        // m2: tanpa resep, HPP manual harus tetap.
        d.produkDao().upsert(
            Product(
                id = "m2", outletId = o, categoryId = "k1", nama = "Menu Manual", hargaJual = 10_000, hpp = 4_000,
                tipe = TipeProduk.MENU, lacakStok = false, biayaTenagaKerja = 500, createdAt = 1L, updatedAt = 1L,
            )
        )
        BahanBakuRepository(d).hitungUlangHppSemuaMenuBerResep()
        assertEquals(1_500L, d.produkDao().ambil("m1")!!.hpp)
        assertEquals(4_000L, d.produkDao().ambil("m2")!!.hpp)
        assertTrue(d.syncDao().ambilSemua().any { it.entityId == "m1" })
        assertTrue(d.syncDao().ambilSemua().none { it.entityId == "m2" })
    }

    /** Hitung ulang aman diulang: HPP yang sudah benar tidak ditulis ulang dan tidak diantrekan sync. */
    @Test
    fun hitungUlangMelewatiProdukYangHppSudahBenar() = runBlocking {
        val d = siapkan()
        // m1: resep 20 gram x 50 = 1.000, tanpa tenaga/overhead = HPP tersimpan 1.000.
        val sebelum = d.produkDao().ambil("m1")!!
        BahanBakuRepository(d).hitungUlangHppSemuaMenuBerResep()
        val sesudah = d.produkDao().ambil("m1")!!
        assertEquals(1_000L, sesudah.hpp)
        assertEquals(sebelum.updatedAt, sesudah.updatedAt)
        assertTrue(d.syncDao().ambilSemua().none { it.entityId == "m1" })
    }
}
