package com.pospintar.app.data.crypto

import android.content.Context
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.diagnosa.PerekamCrash
import com.pospintar.app.util.EncryptedPrefsSecureStore
import com.pospintar.app.util.SecureStore
import com.pospintar.app.util.SecureStoreTidakTerbacaException
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Membuka [AppDatabase] lewat SQLCipher (R40-AC1, T3.8) di build debug maupun rilis.
 *
 * Alur [buka]:
 * 1. Muat library native `sqlcipher`.
 * 2. Bila file DB berheader SQLite biasa → [PlaintextDbMigrator] (R40-AC4).
 * 3. Bila file DB ada tetapi kunci tidak ada/tidak terbaca/salah → [Status.KunciTidakTerbaca]
 *    (R40-AC5). Database TIDAK pernah dihapus diam-diam dan kunci baru TIDAK dibuat.
 * 4. Bila belum ada DB → buat kunci baru lalu DB baru.
 *
 * Semua kerja berat berjalan di [Dispatchers.IO] (R37-AC3).
 */
class DatabaseManager(
    private val context: Context,
    private val secureStore: SecureStore,
    private val keyProvider: DatabaseKeyProvider,
    private val migrator: PlaintextDbMigrator = PlaintextDbMigrator(),
) {
    sealed interface Status {
        data class Siap(val db: AppDatabase) : Status
        /** Kunci hilang/tidak cocok: tampilkan layar "Database tidak dapat dibuka di HP ini". */
        data object KunciTidakTerbaca : Status
        /** Migrasi DB tanpa enkripsi gagal; file lama tetap ada, dicoba lagi saat start berikutnya. */
        data object MigrasiGagal : Status
        /**
         * Gagal membuka DB karena sebab teknis (pustaka native, kunci baru, Room, koneksi).
         * [detail] = rantai galat (class + pesan + caused by) untuk ditampilkan di layar gagal
         * supaya sebab di HP pengguna tidak lagi tersembunyi di berkas crash internal.
         */
        data class Gagal(val detail: String? = null) : Status
    }

    private val mutex = Mutex()

    @Volatile
    var database: AppDatabase? = null
        private set

    private val fileDb: File get() = context.getDatabasePath(AppDatabase.NAMA_FILE)

    suspend fun buka(): Status = mutex.withLock {
        withContext(Dispatchers.IO) {
            database?.let { return@withContext Status.Siap(it) }
            bukaAman()
        }
    }

    /**
     * "Mulai dari kosong" (R40-AC5). Hanya dipanggil setelah pengguna mengetik HAPUS.
     * File DB lama DIPINDAHKAN ke `databases/terkunci-<waktu>/` (tidak dihapus), isi penyimpanan
     * aman dikosongkan, lalu DB baru dibuat dengan kunci baru.
     */
    suspend fun mulaiDariKosong(): Status = mutex.withLock {
        withContext(Dispatchers.IO) {
            database?.close()
            database = null
            val akhiran = System.currentTimeMillis().toString()
            if (!pindahkanFileTerkunci(akhiran)) {
                return@withContext Status.Gagal("pindahkanFileTerkunci: folder databases tidak dapat ditulis")
            }
            resetPenyimpananAman(akhiran)
            bukaAman()
        }
    }

    /**
     * Penukaran file database untuk restore `.posbak` (T4A.7). Database aktif ditutup, [blok]
     * menukar file di folder `databases/`, lalu database dibuka lagi. Galat dari [blok] diteruskan
     * setelah percobaan membuka ulang, sehingga pemanggil dapat melakukan rollback.
     */
    suspend fun gantiFile(blok: (fileDb: File) -> Unit): Status = mutex.withLock {
        withContext(Dispatchers.IO) {
            database?.close()
            database = null
            val galat = try {
                blok(fileDb)
                null
            } catch (e: Exception) {
                e
            }
            val status = bukaAman()
            if (galat != null) throw galat
            status
        }
    }

    /** File database aktif (untuk penukaran restore). */
    val fileDatabase: File get() = fileDb

    /**
     * Pindahkan file DB yang kuncinya hilang ke `databases/terkunci-<akhiran>/` (tidak dihapus,
     * R40-AC5). Dipakai "Mulai dari kosong" dan restore dari layar database terkunci.
     */
    internal fun pindahkanFileTerkunci(akhiran: String): Boolean {
        val dir = fileDb.parentFile ?: return false
        val ada = PENDAMPING.any { File(dir, AppDatabase.NAMA_FILE + it).exists() }
        if (!ada) return true
        val tujuan = File(dir, "terkunci-$akhiran")
        if (!tujuan.mkdirs() && !tujuan.isDirectory) return false
        for (a in PENDAMPING) {
            val f = File(dir, AppDatabase.NAMA_FILE + a)
            if (f.exists() && !f.renameTo(File(tujuan, f.name))) return false
        }
        return true
    }

    /** Kosongkan penyimpanan aman; bila tidak terbaca, reset total (salinan file lama disimpan). */
    internal fun resetPenyimpananAman(akhiran: String) {
        keyProvider.lupakanCache()
        try {
            secureStore.hapusSemua()
        } catch (e: SecureStoreTidakTerbacaException) {
            (secureStore as? EncryptedPrefsSecureStore)?.resetTotal(akhiran)
        }
    }

    /**
     * Net terakhir: galat apa pun — termasuk `Error` seperti [UnsatisfiedLinkError] saat pustaka
     * native SQLCipher tidak bisa dimuat — diubah menjadi [Status.Gagal] dan dicatat ke berkas
     * crash. Tanpa ini `Error` lolos dari `catch (e: Exception)`, keluar dari coroutine startup,
     * lalu mematikan proses sebelum layar pertama tampil.
     */
    private fun bukaAman(): Status = try {
        bukaInternal()
    } catch (e: Throwable) {
        gagal("bukaInternal", e)
    }

    private fun gagal(asal: String, e: Throwable): Status {
        PerekamCrash.catat(e, asal)
        return Status.Gagal("${asal}: " + PerekamCrash.rantaiGalat(e))
    }

    private fun bukaInternal(): Status {
        try {
            muatLibraryNative()
        } catch (e: Throwable) {
            return gagal("muatLibraryNative", e)
        }
        val file = fileDb
        if (file.isFile && file.length() == 0L) file.delete()

        // Migrasi DB lama tanpa enkripsi (R40-AC4).
        if (migrator.adalahPlaintext(file)) {
            val kunci = try {
                keyProvider.ambilAtauBuatKunci()
            } catch (e: Exception) {
                return Status.MigrasiGagal
            }
            val pass = DatabaseKeyProvider.keSqlCipherPassphrase(kunci)
            kunci.fill(0)
            val hasil = migrator.migrasi(file, pass)
            pass.fill(0)
            if (hasil !is PlaintextDbMigrator.Hasil.Berhasil) return Status.MigrasiGagal
        }

        val adaFile = file.isFile
        val kunci: ByteArray = try {
            if (adaFile) (keyProvider.ambilKunci() ?: return Status.KunciTidakTerbaca)
            else keyProvider.ambilAtauBuatKunci()
        } catch (e: SecureStoreTidakTerbacaException) {
            // vc6: layar "Database terkunci" hanya bermakna bila ADA file DB lama yang butuh
            // kunci lama. Fresh install (demo) tidak punya kunci lama — tampilkan layar gagal
            // dengan detail galat, jangan layar terkunci.
            return if (adaFile) Status.KunciTidakTerbaca else gagal("kunciBaru", e)
        } catch (e: Throwable) {
            return if (adaFile) Status.KunciTidakTerbaca else gagal("kunciBaru", e)
        }

        // Passphrase dipegang factory selama proses hidup karena Room dapat membuka ulang koneksi.
        val passphrase = DatabaseKeyProvider.keSqlCipherPassphrase(kunci)
        kunci.fill(0)
        val db = try {
            AppDatabase.bangun(context, SupportOpenHelperFactory(passphrase))
        } catch (e: Throwable) {
            return gagal("bangunDatabase", e)
        }
        return try {
            // Paksa buka sekarang (di IO) agar kunci salah terdeteksi di sini, bukan di layar UI.
            db.openHelper.writableDatabase
            database = db
            Status.Siap(db)
        } catch (e: Throwable) {
            try { db.close() } catch (diabaikan: Throwable) { }
            if (adaFile) Status.KunciTidakTerbaca else gagal("bukaKoneksi", e)
        }
    }

    companion object {
        private val PENDAMPING = listOf("", "-wal", "-shm", "-journal")

        @Volatile
        private var libraryDimuat = false

        @Synchronized
        fun muatLibraryNative() {
            if (!libraryDimuat) {
                System.loadLibrary("sqlcipher")
                libraryDimuat = true
            }
        }
    }
}
