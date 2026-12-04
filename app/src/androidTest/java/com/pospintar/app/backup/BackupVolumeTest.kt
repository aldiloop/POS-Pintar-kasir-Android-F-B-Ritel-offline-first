package com.pospintar.app.backup

import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.PosPintarApp
import com.pospintar.app.data.Category
import com.pospintar.app.data.Customer
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.data.crypto.DatabaseManager
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Uji volume backup/restore (T4A.12, dijalankan penuh di T22.8; R38-AC13).
 *
 * PERINGATAN: memakai database aplikasi sungguhan di perangkat uji dan MENGHAPUS isinya.
 * Jalankan hanya di emulator/perangkat uji (CI), bukan HP berisi data asli.
 *
 * Dataset: 2 outlet, 500 produk, 1.000 pelanggan, 10.000 Order PAID, 30.000 OrderItem,
 * 10.000 Payment. Restore dilakukan di atas data yang sudah diubah (pengganti instalasi bersih),
 * lalu jumlah record + SHA-256 per tabel dan laporan bulan uji dibandingkan.
 */
@RunWith(AndroidJUnit4::class)
class BackupVolumeTest {
    private val app = ApplicationProvider.getApplicationContext<PosPintarApp>()
    private val c = app.container
    private val password = "password-volume-uji".toCharArray()

    @Test
    fun backupRestore10000Transaksi() = runBlocking {
        assertTrue(c.databaseManager.buka() is DatabaseManager.Status.Siap)
        val db = c.databaseManager.database!!
        val outletA = "outlet-a"
        val awalBulan = 1_730_419_200_000L // 1 Nov 2024 00.00 UTC
        db.withTransaction {
            db.resetDao().hapusSemua()
            isi(db, outletA, "outlet-b", awalBulan)
        }
        c.settingsStore.setOutletAktif(outletA, ModeUsaha.RETAIL)
        c.settingsStore.setOnboardingSelesai(true)

        val sdb = db.openHelper.writableDatabase
        val sebelum = SkemaDb.daftarTabel(sdb).associate { it.nama to SkemaDb.hashTabel(sdb, it) }
        val laporanSebelum = c.repositori.laporan.ringkasan(outletA, awalBulan, awalBulan + 30L * 86_400_000L)
        assertEquals(10_000L, sebelum.getValue("orders").jumlah)
        assertEquals(30_000L, sebelum.getValue("order_items").jumlah)

        // --- Backup ≤ 60 detik ---
        val bos = ByteArrayOutputStream()
        val t0 = System.currentTimeMillis()
        c.backupExporter.ekspor(bos, password)
        val durasiBackup = System.currentTimeMillis() - t0
        assertTrue("backup $durasiBackup ms", durasiBackup <= 60_000L)
        val file = bos.toByteArray()
        assertFalse(String(file, Charsets.ISO_8859_1).contains("Produk Uji 1"))

        // Ubah data aktif agar restore terbukti menggantikan.
        sdb.execSQL("DELETE FROM order_items WHERE rowid IN (SELECT rowid FROM order_items LIMIT 10)")

        // --- Negatif: password salah tidak mengubah data ---
        val sebelumNegatif = SkemaDb.hashTabel(sdb, SkemaDb.daftarTabel(sdb).first { it.nama == "order_items" })
        val salah = c.backupRestorer.siapkan({ ByteArrayInputStream(file) }, file.size.toLong(), "salah-salah-salah".toCharArray(), "uji.posbak")
        assertEquals(BackupRestorer.HasilSiapkan.PasswordSalahAtauRusak, salah)
        assertTrue(sebelumNegatif.samaDengan(SkemaDb.hashTabel(sdb, SkemaDb.daftarTabel(sdb).first { it.nama == "order_items" })))

        // --- Restore ≤ 60 detik ---
        val t1 = System.currentTimeMillis()
        val siap = c.backupRestorer.siapkan({ ByteArrayInputStream(file) }, file.size.toLong(), password, "uji.posbak")
        assertTrue(siap is BackupRestorer.HasilSiapkan.Siap)
        val p = (siap as BackupRestorer.HasilSiapkan.Siap).pratinjau
        // Tanpa PULIHKAN: tidak ada perubahan.
        assertEquals(BackupRestorer.HasilTerapkan.KonfirmasiSalah, c.backupRestorer.terapkan(p, "pulihkan", null, null))
        assertEquals(BackupRestorer.HasilTerapkan.Berhasil, c.backupRestorer.terapkan(p, BackupRestorer.KONFIRMASI, null, null))
        val durasiRestore = System.currentTimeMillis() - t1
        assertTrue("restore $durasiRestore ms", durasiRestore <= 60_000L)

        val dbBaru = c.databaseManager.database!!
        val sdbBaru = dbBaru.openHelper.writableDatabase
        val sesudah = SkemaDb.daftarTabel(sdbBaru).associate { it.nama to SkemaDb.hashTabel(sdbBaru, it) }
        assertEquals(sebelum.keys, sesudah.keys)
        for ((nama, info) in sebelum) {
            if (nama == "audit_logs") continue // restore menambah satu entri "restore backup"
            assertTrue("tabel $nama", info.samaDengan(sesudah.getValue(nama)))
        }
        assertEquals(sebelum.getValue("audit_logs").jumlah + 1, sesudah.getValue("audit_logs").jumlah)
        assertEquals(laporanSebelum, c.repositori.laporan.ringkasan(outletA, awalBulan, awalBulan + 30L * 86_400_000L))

        // Tidak ada file tanpa enkripsi / sisa sementara.
        assertFalse(app.getDatabasePath(BackupRestorer.NAMA_SEMENTARA).exists())
        listOf(app.cacheDir, app.filesDir, app.getDatabasePath("x").parentFile!!).forEach { dir ->
            dir.walkTopDown().filter { it.isFile }.forEach { f -> assertFalse(f.path, adalahSqlitePolos(f)) }
        }
    }

    private fun adalahSqlitePolos(f: File): Boolean {
        if (f.length() < 16) return false
        val b = ByteArray(16)
        f.inputStream().use { it.read(b) }
        return String(b, Charsets.US_ASCII) == "SQLite format 3\u0000"
    }

    private suspend fun isi(db: com.pospintar.app.data.AppDatabase, a: String, b: String, awal: Long) {
        val t = awal
        db.outletDao().insert(Outlet(a, "Outlet Uji A", kodeStruk = "UJA", mode = ModeUsaha.RETAIL, createdAt = t, updatedAt = t))
        db.outletDao().insert(Outlet(b, "Outlet Uji B", kodeStruk = "UJB", mode = ModeUsaha.FNB, createdAt = t, updatedAt = t))
        db.userDao().insertSemua(listOf(User("owner-uji", null, "Owner Uji", Peran.OWNER, createdAt = t, updatedAt = t)))
        val kat = Category("kat-1", a, "Umum", createdAt = t, updatedAt = t)
        db.produkDao().insertKategoriSemua(listOf(kat))
        val produk = List(500) { i ->
            Product(
                id = "p$i", outletId = if (i % 2 == 0) a else b, categoryId = kat.id, nama = "Produk Uji $i",
                hargaJual = 1_000L + i * 100L, hpp = 600L + i * 50L, stokAwal = 1000, stok = 1000,
                createdAt = t, updatedAt = t,
            )
        }
        db.produkDao().insertSemua(produk)
        repeat(1000) { i ->
            db.pelangganDao().upsert(
                Customer("c$i", a, "Pelanggan $i", telepon = "08123" + i.toString().padStart(6, '0'), createdAt = t, updatedAt = t)
            )
        }
        repeat(10_000) { i ->
            val outlet = if (i % 2 == 0) a else b
            val waktu = awal + (i % 28) * 86_400_000L + i
            val items = List(3) { j ->
                val p = produk[(i * 3 + j) % produk.size]
                OrderItem(
                    id = "oi$i-$j", outletId = outlet, orderId = "o$i", productId = p.id, namaSnapshot = p.nama,
                    hargaSnapshot = p.hargaJual, hppSnapshot = p.hpp, qty = 1 + j, createdAt = waktu, updatedAt = waktu,
                )
            }
            val total = items.sumOf { it.hargaSnapshot * it.qty }
            db.orderDao().insertOrder(
                Order(
                    id = "o$i", outletId = outlet, nomorStruk = "UJ-$i", status = StatusOrder.PAID,
                    subtotal = total, total = total, dibayarPada = waktu, createdAt = waktu, updatedAt = waktu,
                    customerId = "c${i % 1000}",
                )
            )
            db.orderDao().insertItemSemua(items)
            db.orderDao().insertPayment(
                Payment(
                    id = "pay$i", outletId = outlet, orderId = "o$i", metode = MetodeBayar.CASH, jumlah = total,
                    status = StatusBayar.SUCCESS, verifikasi = Verifikasi.TUNAI, createdAt = waktu, updatedAt = waktu,
                )
            )
        }
    }
}
