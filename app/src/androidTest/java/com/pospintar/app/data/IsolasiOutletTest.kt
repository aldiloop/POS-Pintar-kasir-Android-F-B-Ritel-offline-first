package com.pospintar.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Uji isolasi outlet (T22.2 + T18.4, R27-AC4): data satu outlet tidak boleh terlihat
 * dari outlet lain. Mengunci perbaikan Batch 7: cari pelanggan, cek duplikat telepon,
 * dan cari voucher kini difilter `outletId`.
 */
@RunWith(AndroidJUnit4::class)
class IsolasiOutletTest {

    private lateinit var db: AppDatabase

    private fun bukaDb(): AppDatabase {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        return Room.databaseBuilder(context, AppDatabase::class.java, "uji-isolasi.db")
            .openHelperFactory(SupportOpenHelperFactory("uji-isolasi".toByteArray()))
            .build()
    }

    @Before
    fun siapkan() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("uji-isolasi.db").delete()
        db = bukaDb()
        db.outletDao().upsert(Outlet(id = "o1", nama = "Toko A", kodeStruk = "TKA", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L))
        db.outletDao().upsert(Outlet(id = "o2", nama = "Toko B", kodeStruk = "TKB", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsertKategori(Category(id = "k1", outletId = "o1", nama = "Umum", createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsertKategori(Category(id = "k2", outletId = "o2", nama = "Umum", createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsert(Product(id = "p1", outletId = "o1", categoryId = "k1", nama = "Kopi", hargaJual = 10_000, stokAwal = 10, stok = 10, createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsert(Product(id = "p2", outletId = "o2", categoryId = "k2", nama = "Teh", hargaJual = 5_000, stokAwal = 10, stok = 10, createdAt = 1L, updatedAt = 1L))
        // Nomor HP sama di dua outlet — harus tetap jadi dua pelanggan berbeda.
        db.pelangganDao().upsert(Customer(id = "c1", outletId = "o1", nama = "Budi", telepon = "081200000001", createdAt = 1L, updatedAt = 1L))
        db.pelangganDao().upsert(Customer(id = "c2", outletId = "o2", nama = "Budi B", telepon = "081200000001", createdAt = 1L, updatedAt = 1L))
        // Kode voucher sama di dua outlet.
        db.promoDao().upsertVoucher(Voucher(id = "v1", outletId = "o1", kode = "DISKON10", jenis = JenisVoucher.NOMINAL, nilai = 10_000, kuota = 5, createdAt = 1L, updatedAt = 1L))
        db.promoDao().upsertVoucher(Voucher(id = "v2", outletId = "o2", kode = "DISKON10", jenis = JenisVoucher.NOMINAL, nilai = 5_000, kuota = 5, createdAt = 1L, updatedAt = 1L))
    }

    @After
    fun tutup() {
        db.close()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("uji-isolasi.db").delete()
        File(context.getDatabasePath("uji-isolasi.db").path + "-wal").delete()
        File(context.getDatabasePath("uji-isolasi.db").path + "-shm").delete()
    }

    @Test
    fun cariPelanggan_hanyaOutletSendiri() = runBlocking {
        val hasilA = db.pelangganDao().cari("o1", "%0812%").first()
        assertEquals(listOf("c1"), hasilA.map { it.id })
        val hasilB = db.pelangganDao().cari("o2", "%0812%").first()
        assertEquals(listOf("c2"), hasilB.map { it.id })
    }

    @Test
    fun duplikatTelepon_hanyaDalamOutletYangSama() = runBlocking {
        assertEquals("c1", db.pelangganDao().ambilByTelepon("o1", "081200000001")?.id)
        assertEquals("c2", db.pelangganDao().ambilByTelepon("o2", "081200000001")?.id)
    }

    @Test
    fun voucherKodeSama_dibedakanPerOutlet() = runBlocking {
        assertEquals("v1", db.promoDao().ambilVoucher("o1", "DISKON10")?.id)
        assertEquals("v2", db.promoDao().ambilVoucher("o2", "DISKON10")?.id)
        assertEquals(5_000L, db.promoDao().ambilVoucher("o2", "diskon10")?.nilai)
    }

    @Test
    fun produkAktif_hanyaOutletSendiri() = runBlocking {
        val produkA = db.produkDao().observeProdukAktif("o1").first()
        assertEquals(listOf("p1"), produkA.map { it.id })
        val produkB = db.produkDao().observeProdukAktif("o2").first()
        assertEquals(listOf("p2"), produkB.map { it.id })
        assertTrue(produkA.none { it.id == "p2" })
    }
}
