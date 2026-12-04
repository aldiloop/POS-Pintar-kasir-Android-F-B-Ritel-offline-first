package com.pospintar.app.backup

import android.content.Context
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.crypto.DatabaseManager
import com.pospintar.app.util.Jam
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.TanggalFormatter
import java.io.BufferedOutputStream
import java.io.File
import java.io.OutputStream
import java.util.concurrent.Callable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Ekspor seluruh database ke `.posbak` (T4A.3, R38-AC3, AC4).
 *
 * - Data dialirkan dari cursor → [PenulisPayload] → [PosbakOutputStream] → stream tujuan (SAF atau
 *   file bagikan yang sudah terenkripsi). Tidak ada salinan tanpa enkripsi di disk.
 * - Isi: semua tabel Room (termasuk `room_master_table`), hash PIN dan hash kode pemulihan.
 * - TIDAK termasuk: kunci database SQLCipher, token sync, API key gateway (semuanya hanya ada di
 *   SecureStore dengan kunci di luar daftar [KredensialStore.bolehDibackup]).
 * - Dibaca dalam satu transaksi sehingga isi backup konsisten (penulisan lain menunggu).
 */
class BackupExporter(
    private val context: Context,
    private val databaseManager: DatabaseManager,
    private val kredensial: KredensialStore,
    private val settings: SettingsStore,
    private val jam: Jam = Jam.SISTEM,
) {
    /**
     * Tulis backup ke [tujuan] lalu tutup stream. [password] tidak diubah (pemanggil menghapusnya).
     * Pada galat, stream ditutup tanpa segmen terakhir sehingga file yang terlanjur tertulis tidak
     * pernah lolos validasi restore.
     */
    suspend fun ekspor(
        tujuan: OutputStream,
        password: CharArray,
        progres: (Float) -> Unit = {},
    ): ManifestBackup = withContext(Dispatchers.IO) {
        val db = databaseManager.database ?: error("Database belum dibuka")
        val sdb = db.openHelper.writableDatabase
        val versiApp = versiAplikasi(context)
        val pos = PosbakFormat.penulis(BufferedOutputStream(tujuan, 64 * 1024), password)
        try {
            val manifest = db.runInTransaction(
                Callable {
                    val tabel = SkemaDb.daftarTabel(sdb)
                    val total = tabel.sumOf { SkemaDb.hitung(sdb, it) }.coerceAtLeast(1L)
                    val penulis = PenulisPayload(pos)
                    penulis.tulisPembuka(PembukaBackup(sdb.version, versiApp, jam.sekarang()))
                    var ditulis = 0L
                    for (t in tabel) {
                        penulis.mulaiTabel(t.keSkema())
                        SkemaDb.bacaBaris(sdb, t) { nilai ->
                            penulis.tulisBaris(nilai)
                            ditulis++
                            if (ditulis % 500L == 0L) progres(ditulis.toFloat() / total)
                        }
                        penulis.selesaiTabel()
                    }
                    penulis.tulisRahasia(kredensial.rahasiaUntukBackup(idPengguna(sdb)))
                    penulis.selesai(versiApp, daftarOutlet(sdb))
                }
            )
            pos.selesai()
            progres(1f)
            manifest
        } finally {
            pos.close()
        }
    }

    /** Catat waktu backup sukses (dasar pengingat R38-AC10 dan layar R38-AC11). */
    suspend fun catatBerhasil(manifest: ManifestBackup) {
        settings.setBackupTerakhir(manifest.dibuatPada)
    }

    /** Nama default `pospintar-<KODE>-<YYYYMMDD-HHmm>.posbak` (R38-AC5). */
    suspend fun namaFileDefault(): String = withContext(Dispatchers.IO) {
        val db = databaseManager.database
        val outletId = settings.ambilOutletAktifId()
        val kode = outletId?.let { db?.outletDao()?.ambil(it)?.kodeStruk }
            ?: db?.outletDao()?.ambilPertama()?.kodeStruk
            ?: "POS"
        val aman = kode.filter { it.isLetterOrDigit() }.uppercase().ifEmpty { "POS" }
        "pospintar-$aman-${TanggalFormatter.yyyymmddHHmm(jam.sekarang())}.posbak"
    }

    /**
     * File untuk "Bagikan" lewat share sheet (R38-AC5). Isinya `.posbak` terenkripsi; folder
     * dibersihkan setiap kali membuat file baru dan saat aplikasi dimulai.
     */
    fun fileBagikanBaru(nama: String): File {
        val dir = folderBagikan(context)
        bersihkanFolderBagikan(context)
        dir.mkdirs()
        return File(dir, nama)
    }

    private fun idPengguna(sdb: androidx.sqlite.db.SupportSQLiteDatabase): List<String> {
        val hasil = ArrayList<String>()
        sdb.query("SELECT id FROM users").use { c -> while (c.moveToNext()) hasil.add(c.getString(0)) }
        return hasil
    }

    private fun daftarOutlet(sdb: androidx.sqlite.db.SupportSQLiteDatabase): List<OutletRingkas> {
        val hasil = ArrayList<OutletRingkas>()
        sdb.query("SELECT id, nama FROM outlets WHERE deletedAt IS NULL ORDER BY nama").use { c ->
            while (c.moveToNext()) hasil.add(OutletRingkas(c.getString(0), c.getString(1)))
        }
        return hasil
    }

    companion object {
        private const val FOLDER_BAGIKAN = "berbagi"

        fun folderBagikan(context: Context) = File(context.cacheDir, FOLDER_BAGIKAN)

        fun bersihkanFolderBagikan(context: Context) {
            folderBagikan(context).listFiles()?.forEach { it.delete() }
        }

        fun versiAplikasi(context: Context): String = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }
    }
}
