package com.pospintar.app.data.crypto

import java.io.File
import java.io.RandomAccessFile
import net.zetetic.database.sqlcipher.SQLiteDatabase

/**
 * Migrasi database lama tanpa enkripsi ke SQLCipher (R40-AC4, T3.9).
 *
 * Urutan aman:
 * 1. Deteksi header `SQLite format 3\0` di 16 byte pertama.
 * 2. Buka DB lama (tanpa kunci), `ATTACH` file sementara dengan kunci, `sqlcipher_export`,
 *    salin `user_version` (versi skema Room).
 * 3. Bandingkan jumlah record per tabel DB lama vs DB baru.
 * 4. Baru setelah cocok: pindahkan DB lama + `-wal`/`-shm` ke nama cadangan, pasang DB baru,
 *    lalu hapus cadangan.
 * Bila gagal di langkah mana pun, file lama tetap ada di tempatnya dan migrasi dicoba lagi
 * saat aplikasi dibuka berikutnya. Library native SQLCipher harus sudah dimuat.
 */
class PlaintextDbMigrator {

    sealed interface Hasil {
        data object Berhasil : Hasil
        /** [alasan] hanya untuk diagnosis internal; jangan ditampilkan ke pengguna (R34-AC5). */
        data class Gagal(val alasan: String) : Hasil
    }

    /** true bila file diawali header SQLite biasa (belum terenkripsi). */
    fun adalahPlaintext(file: File): Boolean {
        if (!file.isFile || file.length() < HEADER.size) return false
        val buf = ByteArray(HEADER.size)
        RandomAccessFile(file, "r").use { it.readFully(buf) }
        return buf.contentEquals(HEADER)
    }

    fun migrasi(file: File, passphraseSqlCipher: ByteArray): Hasil {
        val dir = file.parentFile ?: return Hasil.Gagal("folder tidak ada")
        val sementara = File(dir, file.name + AKHIRAN_SEMENTARA)
        hapusDenganPendamping(sementara)

        var lama: SQLiteDatabase? = null
        try {
            val db = SQLiteDatabase.openDatabase(
                file.absolutePath, "", null, SQLiteDatabase.OPEN_READWRITE, null, null,
            )
            lama = db
            val versiSkema = db.version
            val tabel = daftarTabel(db)
            val jumlahLama = tabel.associateWith { hitung(db, "main", it) }

            val kunci = String(passphraseSqlCipher, Charsets.US_ASCII)
            db.execSQL("ATTACH DATABASE ? AS terenkripsi KEY ?", arrayOf<Any>(sementara.absolutePath, kunci))
            db.query("SELECT sqlcipher_export('terenkripsi')").use { it.moveToFirst() }
            db.execSQL("PRAGMA terenkripsi.user_version = $versiSkema")
            val jumlahBaru = tabel.associateWith { hitung(db, "terenkripsi", it) }
            db.execSQL("DETACH DATABASE terenkripsi")
            db.close()
            lama = null

            if (jumlahLama != jumlahBaru) {
                hapusDenganPendamping(sementara)
                return Hasil.Gagal("jumlah record berbeda")
            }
            if (!sementara.isFile || adalahPlaintext(sementara)) {
                hapusDenganPendamping(sementara)
                return Hasil.Gagal("hasil ekspor tidak terenkripsi")
            }
            return tukarFile(file, sementara)
        } catch (e: Exception) {
            try { lama?.close() } catch (diabaikan: Exception) { }
            hapusDenganPendamping(sementara)
            return Hasil.Gagal(e.javaClass.simpleName)
        }
    }

    /** Pasang DB baru di path lama. File lama baru dihapus setelah DB baru terpasang. */
    private fun tukarFile(file: File, baru: File): Hasil {
        val dir = file.parentFile!!
        val cadangan = File(dir, file.name + AKHIRAN_CADANGAN)
        hapusDenganPendamping(cadangan)
        val pendamping = listOf("-wal", "-shm", "-journal")

        if (!file.renameTo(cadangan)) {
            hapusDenganPendamping(baru)
            return Hasil.Gagal("gagal memindahkan file lama")
        }
        // -wal/-shm lama WAJIB ikut pindah agar tidak diterapkan ke DB terenkripsi.
        for (a in pendamping) {
            val f = File(dir, file.name + a)
            if (f.exists()) f.renameTo(File(dir, cadangan.name + a))
        }
        if (!baru.renameTo(file)) {
            // Kembalikan file lama ke tempatnya.
            cadangan.renameTo(file)
            for (a in pendamping) {
                val f = File(dir, cadangan.name + a)
                if (f.exists()) f.renameTo(File(dir, file.name + a))
            }
            hapusDenganPendamping(baru)
            return Hasil.Gagal("gagal memasang file baru")
        }
        hapusDenganPendamping(cadangan)
        return Hasil.Berhasil
    }

    private fun daftarTabel(db: SQLiteDatabase): List<String> {
        val hasil = ArrayList<String>()
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name")
            .use { c -> while (c.moveToNext()) hasil.add(c.getString(0)) }
        return hasil
    }

    private fun hitung(db: SQLiteDatabase, skema: String, tabel: String): Long {
        val aman = tabel.replace("\"", "\"\"")
        return db.query("SELECT COUNT(*) FROM $skema.\"$aman\"").use { c ->
            if (c.moveToFirst()) c.getLong(0) else -1L
        }
    }

    private fun hapusDenganPendamping(f: File) {
        for (a in listOf("", "-wal", "-shm", "-journal")) {
            val x = File(f.parentFile, f.name + a)
            if (x.exists()) x.delete()
        }
    }

    companion object {
        /** "SQLite format 3" + byte 0. */
        val HEADER: ByteArray = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        private const val AKHIRAN_SEMENTARA = ".enkripsi-sementara"
        private const val AKHIRAN_CADANGAN = ".lama-tanpa-enkripsi"
    }
}
