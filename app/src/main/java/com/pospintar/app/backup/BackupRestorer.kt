package com.pospintar.app.backup

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.SupportSQLiteStatement
import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.crypto.DatabaseKeyProvider
import com.pospintar.app.data.crypto.DatabaseManager
import com.pospintar.app.util.Jam
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.idBaru
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Restore `.posbak` (T4A.5, T4A.7, R38-AC6..AC9). Dua tahap:
 *
 * 1. [siapkan]: validasi berurutan (magic/versi → tag tiap segmen → SHA-256 payload & per tabel →
 *    versi skema) sambil menulis isi ke database SQLCipher SEMENTARA yang dienkripsi kunci
 *    perangkat. Lalu `PRAGMA integrity_check` dan jumlah record + SHA-256 per tabel dihitung ulang
 *    dari DB sementara. Database aktif tidak disentuh sama sekali.
 * 2. [terapkan]: hanya setelah pengguna mengetik `PULIHKAN`. DB sementara menggantikan DB aktif;
 *    bila gagal dibuka, DB lama dikembalikan. Pratinjau yang dibatalkan dihapus lewat [batalkan].
 *
 * Saat kunci DB lama hilang (layar R40-AC5), DB sementara memakai kunci acak baru yang baru
 * disimpan sebagai kunci perangkat saat [terapkan]; file lama dipindahkan, tidak dihapus.
 */
class BackupRestorer(
    private val context: Context,
    private val databaseManager: DatabaseManager,
    private val keyProvider: DatabaseKeyProvider,
    private val kredensial: KredensialStore,
    private val settings: SettingsStore,
    private val jam: Jam = Jam.SISTEM,
) {
    sealed interface HasilSiapkan {
        data class Siap(val pratinjau: Pratinjau) : HasilSiapkan
        /** Satu pesan untuk semua kegagalan baca/validasi (R38-AC6). */
        data object PasswordSalahAtauRusak : HasilSiapkan
        /** Versi skema backup lebih baru dari aplikasi. */
        data object PerbaruiAplikasi : HasilSiapkan
    }

    sealed interface HasilTerapkan {
        data object Berhasil : HasilTerapkan
        data object KonfirmasiSalah : HasilTerapkan
        /** Data lama tetap utuh. */
        data object Gagal : HasilTerapkan
    }

    /** Hasil tahap 1. Field internal tidak boleh ditampilkan atau dicatat di log. */
    class Pratinjau internal constructor(
        val manifest: ManifestBackup,
        val ringkasanBackup: RingkasanData,
        /** null bila database saat ini tidak dapat dibaca (kunci hilang). */
        val ringkasanSaatIni: RingkasanData?,
        /** HP berisi transaksi yang lebih baru dari waktu backup (R38-AC7). */
        val adaTransaksiLebihBaru: Boolean,
        val namaFile: String?,
        internal val kunciSementara: ByteArray?,
        internal val rahasia: Map<String, String>,
        internal val idPenggunaBackup: Set<String>,
        internal val outletAktifId: String,
        internal val modeOutletAktif: String,
    )

    private val mutex = Mutex()

    private val fileSementara: File get() = context.getDatabasePath(NAMA_SEMENTARA)

    /**
     * Tahap 1. [bukaInput] membuka stream file pilihan (SAF); [ukuran] untuk progres bila diketahui.
     * [password] tidak diubah; pemanggil wajib menghapusnya.
     */
    suspend fun siapkan(
        bukaInput: () -> InputStream,
        ukuran: Long?,
        password: CharArray,
        namaFile: String?,
        progres: (Float) -> Unit = {},
    ): HasilSiapkan = mutex.withLock {
        withContext(Dispatchers.IO) {
            hapusSementara()
            val modeTerkunci = databaseManager.database == null
            val kunci: ByteArray = if (modeTerkunci) {
                keyProvider.buatKunciSementara()
            } else {
                val ada: ByteArray? = try {
                    keyProvider.ambilKunci()
                } catch (e: Exception) {
                    null
                }
                ada ?: return@withContext HasilSiapkan.PasswordSalahAtauRusak
            }
            var berhasil = false
            try {
                val hasil = muatKeSementara(bukaInput, ukuran, password, namaFile, kunci, modeTerkunci, progres)
                berhasil = hasil is HasilSiapkan.Siap
                hasil
            } catch (e: SkemaLebihBaruException) {
                HasilSiapkan.PerbaruiAplikasi
            } catch (e: Exception) {
                // Pesan internal tidak diteruskan ke UI (R34-AC5).
                HasilSiapkan.PasswordSalahAtauRusak
            } finally {
                if (!berhasil) {
                    hapusSementara()
                    kunci.fill(0)
                } else if (!modeTerkunci) {
                    kunci.fill(0)
                }
            }
        }
    }

    private fun muatKeSementara(
        bukaInput: () -> InputStream,
        ukuran: Long?,
        password: CharArray,
        namaFile: String?,
        kunci: ByteArray,
        modeTerkunci: Boolean,
        progres: (Float) -> Unit,
    ): HasilSiapkan {
        val (helper, passphrase) = bukaHelperSementara(kunci)
        try {
            val sdb = helper.writableDatabase
            val penerima = PenerimaDbSementara(sdb)
            val manifest = bukaInput().use { mentah ->
                PosbakFormat.pembaca(mentah, password).use { pembaca ->
                    val pelapor = PelaporProgres(pembaca, ukuran, progres)
                    sdb.beginTransaction()
                    try {
                        val m = PayloadPosbak.bacaSemua(pelapor, penerima)
                        sdb.setTransactionSuccessful()
                        m
                    } finally {
                        sdb.endTransaction()
                    }
                }
            }
            // Tahap 4: versi skema (setelah tag dan hash terbukti utuh).
            PayloadPosbak.validasiVersiSkema(manifest, AppDatabase.VERSI)

            penerima.buatIndeks()
            sdb.version = manifest.versiSkema
            validasiDbSementara(sdb, manifest, penerima, modeTerkunci)

            val ringkasanBackup = SkemaDb.ringkasan(sdb)
            val idPengguna = HashSet<String>()
            sdb.query("SELECT id FROM users").use { c -> while (c.moveToNext()) idPengguna.add(c.getString(0)) }
            val (outletId, mode) = sdb.query(
                "SELECT id, mode FROM outlets WHERE deletedAt IS NULL ORDER BY createdAt LIMIT 1"
            ).use { c -> if (c.moveToFirst()) c.getString(0) to c.getString(1) else null }
                ?: throw PosbakRusakException("tanpa outlet")
            val rahasia = penerima.rahasia.filterKeys { k ->
                KredensialStore.userIdDari(k)?.let { it in idPengguna } == true
            }

            val aktif = if (modeTerkunci) null else databaseManager.database?.openHelper?.readableDatabase
            val ringkasanSaatIni = aktif?.let { SkemaDb.ringkasan(it) }
            val lebihBaru = (ringkasanSaatIni?.transaksiTerakhir ?: 0L) > manifest.dibuatPada
            progres(1f)
            return HasilSiapkan.Siap(
                Pratinjau(
                    manifest = manifest,
                    ringkasanBackup = ringkasanBackup,
                    ringkasanSaatIni = ringkasanSaatIni,
                    adaTransaksiLebihBaru = lebihBaru,
                    namaFile = namaFile,
                    kunciSementara = if (modeTerkunci) kunci else null,
                    rahasia = rahasia,
                    idPenggunaBackup = idPengguna,
                    outletAktifId = outletId,
                    modeOutletAktif = mode,
                )
            )
        } finally {
            helper.close()
            passphrase.fill(0)
        }
    }

    /** Melaporkan progres berdasarkan byte terenkripsi yang sudah dibaca. */
    private class PelaporProgres(
        private val pembaca: PosbakInputStream,
        private val ukuran: Long?,
        private val progres: (Float) -> Unit,
    ) : java.io.FilterInputStream(pembaca) {
        private var terakhir = 0L

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = super.read(b, off, len)
            val dibaca = pembaca.byteDibaca
            if (ukuran != null && ukuran > 0 && dibaca - terakhir > LANGKAH_PROGRES) {
                terakhir = dibaca
                progres((dibaca.toFloat() / ukuran).coerceIn(0f, 0.95f))
            }
            return n
        }
    }

    /** `PRAGMA integrity_check`, set tabel, kolom, jumlah record, dan SHA-256 per tabel (R38-AC8). */
    private fun validasiDbSementara(
        sdb: SupportSQLiteDatabase,
        manifest: ManifestBackup,
        penerima: PenerimaDbSementara,
        modeTerkunci: Boolean,
    ) {
        sdb.query("PRAGMA integrity_check").use { c ->
            if (!c.moveToFirst() || !"ok".equals(c.getString(0), ignoreCase = true)) {
                throw PosbakRusakException("integrity_check")
            }
        }
        val tabel = SkemaDb.daftarTabel(sdb).associateBy { it.nama }
        if (tabel.keys != manifest.tabel.map { it.nama }.toSet()) throw PosbakRusakException("set tabel")
        for (info in manifest.tabel) {
            val t = tabel.getValue(info.nama)
            if (t.kolom != penerima.kolom[info.nama]) throw PosbakRusakException("kolom")
            if (!SkemaDb.hashTabel(sdb, t).samaDengan(info)) throw PosbakRusakException("hash db sementara")
        }
        val jumlahOwner = SkemaDb.hitungSatu(
            sdb, "SELECT COUNT(*) FROM users WHERE peran = 'OWNER' AND aktif = 1 AND deletedAt IS NULL",
        ) ?: 0L
        if (jumlahOwner < 1L) throw PosbakRusakException("tanpa owner")
        // Skema versi sama: tabel dan kolom harus sama dengan database aplikasi ini.
        if (!modeTerkunci && manifest.versiSkema == AppDatabase.VERSI) {
            val aktif = databaseManager.database?.openHelper?.readableDatabase ?: return
            val harapan = SkemaDb.daftarTabel(aktif).associate { it.nama to it.kolom }
            if (harapan != tabel.mapValues { it.value.kolom }) throw PosbakRusakException("skema berbeda")
        }
    }

    /** Tahap 2 (R38-AC7..AC9). [konfirmasi] harus persis `PULIHKAN`. */
    suspend fun terapkan(p: Pratinjau, konfirmasi: String, pelakuId: String?, pelakuNama: String?): HasilTerapkan =
        mutex.withLock {
            if (konfirmasi != KONFIRMASI) return@withLock HasilTerapkan.KonfirmasiSalah
            withContext(Dispatchers.IO) {
                if (!fileSementara.isFile) return@withContext HasilTerapkan.Gagal
                val kunciBaru = p.kunciSementara
                val hasil = if (kunciBaru != null) terapkanSaatTerkunci(p, kunciBaru) else terapkanNormal(p)
                if (hasil == HasilTerapkan.Berhasil) setelahBerhasil(p, pelakuId, pelakuNama)
                hasil
            }
        }

    private suspend fun terapkanNormal(p: Pratinjau): HasilTerapkan {
        val aktif = databaseManager.database ?: return HasilTerapkan.Gagal
        val idLama = HashSet<String>()
        aktif.openHelper.readableDatabase.query("SELECT id FROM users").use { c ->
            while (c.moveToNext()) idLama.add(c.getString(0))
        }
        // Simpan nilai lama untuk rollback, lalu tulis rahasia backup lebih dulu.
        val kunciTerdampak = (p.rahasia.keys + p.idPenggunaBackup.flatMap {
            listOf(KredensialStore.kunciPin(it), KredensialStore.kunciKode(it))
        }).filter { KredensialStore.bolehDibackup(it) }
        val nilaiLama = kunciTerdampak.associateWith { kredensial.ambilMentah(it) }
        try {
            for (k in kunciTerdampak) kredensial.simpanMentah(k, p.rahasia[k])
        } catch (e: Exception) {
            pulihkanRahasia(nilaiLama)
            return HasilTerapkan.Gagal
        }

        val status = try {
            databaseManager.gantiFile { fileDb -> tukarFile(fileDb) }
        } catch (e: Exception) {
            null
        }
        if (status !is DatabaseManager.Status.Siap) {
            // Kembalikan DB lama (bila sempat ditukar) dan rahasia lama.
            try {
                databaseManager.gantiFile { fileDb -> kembalikanFileLama(fileDb) }
            } catch (diabaikan: Exception) {
            }
            pulihkanRahasia(nilaiLama)
            hapusSementara()
            return HasilTerapkan.Gagal
        }
        hapusDenganPendamping(File(databaseManager.fileDatabase.path + AKHIRAN_LAMA))
        // Kredensial pengguna lama yang tidak ada di backup tidak berlaku lagi.
        for (id in idLama - p.idPenggunaBackup) kredensial.hapusSemuaMilik(id)
        return HasilTerapkan.Berhasil
    }

    private suspend fun terapkanSaatTerkunci(p: Pratinjau, kunciBaru: ByteArray): HasilTerapkan {
        val akhiran = jam.sekarang().toString()
        val status = try {
            databaseManager.gantiFile { fileDb ->
                check(databaseManager.pindahkanFileTerkunci(akhiran)) { "gagal memindahkan file lama" }
                databaseManager.resetPenyimpananAman(akhiran)
                keyProvider.pasangKunci(kunciBaru)
                for ((k, v) in p.rahasia) kredensial.simpanMentah(k, v)
                check(fileSementara.renameTo(fileDb)) { "gagal memasang file" }
            }
        } catch (e: Exception) {
            null
        } finally {
            kunciBaru.fill(0)
        }
        return if (status is DatabaseManager.Status.Siap) HasilTerapkan.Berhasil else HasilTerapkan.Gagal
    }

    /** DB aktif (+ -wal/-shm) → `.sebelum-pulihkan`, DB sementara → DB aktif. */
    private fun tukarFile(fileDb: File) {
        val dir = checkNotNull(fileDb.parentFile)
        val lama = File(dir, fileDb.name + AKHIRAN_LAMA)
        hapusDenganPendamping(lama)
        for (a in PENDAMPING) {
            val f = File(dir, fileDb.name + a)
            if (f.exists()) check(f.renameTo(File(dir, lama.name + a))) { "gagal memindahkan file lama" }
        }
        if (!fileSementara.renameTo(fileDb)) {
            kembalikanFileLama(fileDb)
            error("gagal memasang file")
        }
    }

    private fun kembalikanFileLama(fileDb: File) {
        val dir = checkNotNull(fileDb.parentFile)
        val lama = File(dir, fileDb.name + AKHIRAN_LAMA)
        if (!lama.exists()) return
        hapusDenganPendamping(fileDb)
        for (a in PENDAMPING) {
            val f = File(dir, lama.name + a)
            if (f.exists()) f.renameTo(File(dir, fileDb.name + a))
        }
    }

    private fun pulihkanRahasia(nilaiLama: Map<String, String?>) {
        for ((k, v) in nilaiLama) {
            try {
                kredensial.simpanMentah(k, v)
            } catch (diabaikan: Exception) {
            }
        }
    }

    private suspend fun setelahBerhasil(p: Pratinjau, pelakuId: String?, pelakuNama: String?) {
        val mode = ModeUsaha.entries.firstOrNull { it.name == p.modeOutletAktif } ?: ModeUsaha.RETAIL
        settings.setOutletAktif(p.outletAktifId, mode)
        settings.setOnboardingSelesai(true)
        settings.setBackupTerakhir(p.manifest.dibuatPada)
        // Backup bisa dari versi lama (HPP menu hanya bahan): tanda direset, lalu PulihkanViewModel
        // langsung memanggil AppContainer.hitungUlangHppSekali (cadangan: start berikutnya).
        settings.setHppLengkapSelesai(false)
        val db = databaseManager.database ?: return
        val t = jam.sekarang()
        val adaPelaku = pelakuId != null && pelakuId in p.idPenggunaBackup
        val detail = buildString {
            append("file=").append(p.namaFile?.take(120) ?: "-")
            if (!adaPelaku && pelakuNama != null) append("; oleh=").append(pelakuNama.take(60))
        }
        try {
            db.auditDao().insert(
                AuditLog(
                    id = idBaru(), outletId = p.outletAktifId, userId = if (adaPelaku) pelakuId else null,
                    aksi = AksiAudit.RESTORE_BACKUP, detail = detail, waktu = t, createdAt = t, updatedAt = t,
                )
            )
        } catch (diabaikan: Exception) {
            // Data sudah terpulihkan; kegagalan audit tidak membatalkan restore.
        }
    }

    /** Batalkan pratinjau: hapus DB sementara (R38-AC8: file sementara tidak tertinggal). */
    suspend fun batalkan(p: Pratinjau?) = mutex.withLock {
        withContext(Dispatchers.IO) {
            p?.kunciSementara?.fill(0)
            hapusSementara()
        }
    }

    /**
     * Dipanggil sekali saat aplikasi dimulai, sebelum database dibuka: hapus DB sementara sisa
     * restore yang terhenti, dan selesaikan penukaran file yang terputus (proses mati di tengah).
     */
    fun bersihkanSisa() {
        hapusSementara()
        val fileDb = databaseManager.fileDatabase
        val lama = File(fileDb.path + AKHIRAN_LAMA)
        if (!lama.exists()) return
        if (fileDb.exists()) {
            // DB hasil restore sudah terpasang dan tervalidasi sebelum ditukar.
            hapusDenganPendamping(lama)
        } else {
            kembalikanFileLama(fileDb)
        }
    }

    private fun hapusSementara() = hapusDenganPendamping(fileSementara)

    private fun hapusDenganPendamping(f: File) {
        val dir = f.parentFile ?: return
        for (a in PENDAMPING) {
            val x = File(dir, f.name + a)
            if (x.exists()) x.delete()
        }
    }

    private fun bukaHelperSementara(kunci: ByteArray): Pair<SupportSQLiteOpenHelper, ByteArray> {
        val passphrase = DatabaseKeyProvider.keSqlCipherPassphrase(kunci)
        val konfigurasi = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(NAMA_SEMENTARA)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {}
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        // Passphrase dipegang factory sampai helper ditutup (helper hanya hidup selama tahap 1).
        return SupportOpenHelperFactory(passphrase).create(konfigurasi) to passphrase
    }

    /** Menulis isi backup ke DB sementara. Tidak menulis apa pun bila skema lebih baru. */
    private class PenerimaDbSementara(private val db: SupportSQLiteDatabase) : PenerimaPayload {
        var skemaLebihBaru = false
            private set
        val rahasia = LinkedHashMap<String, String>()
        val kolom = HashMap<String, List<String>>()
        private val indeks = ArrayList<String>()
        private var insert: SupportSQLiteStatement? = null

        override fun pembuka(p: PembukaBackup) {
            skemaLebihBaru = p.versiSkema > AppDatabase.VERSI
        }

        override fun mulaiTabel(s: SkemaTabel) {
            kolom[s.nama] = s.kolom
            if (skemaLebihBaru) return
            db.execSQL(s.ddl)
            indeks.addAll(s.indeks)
            val k = s.kolom.joinToString(", ") { NamaSql.kutip(it) }
            val tanya = s.kolom.joinToString(", ") { "?" }
            insert = db.compileStatement("INSERT INTO ${NamaSql.kutip(s.nama)} ($k) VALUES ($tanya)")
        }

        override fun baris(nilai: Array<Any?>) {
            val st = insert ?: return
            st.clearBindings()
            nilai.forEachIndexed { i, v ->
                val idx = i + 1
                when (v) {
                    null -> st.bindNull(idx)
                    is Long -> st.bindLong(idx, v)
                    is Double -> st.bindDouble(idx, v)
                    is String -> st.bindString(idx, v)
                    is ByteArray -> st.bindBlob(idx, v)
                    else -> throw PosbakRusakException("tipe nilai")
                }
            }
            st.executeInsert()
        }

        override fun selesaiTabel(nama: String) {
            insert?.close()
            insert = null
        }

        override fun rahasia(isi: Map<String, String>) {
            for ((k, v) in isi) if (KredensialStore.bolehDibackup(k)) rahasia[k] = v
        }

        fun buatIndeks() {
            if (skemaLebihBaru) return
            indeks.forEach { db.execSQL(it) }
        }
    }

    companion object {
        const val KONFIRMASI = "PULIHKAN"
        const val NAMA_SEMENTARA = "pospintar-pulihkan.db"
        private const val AKHIRAN_LAMA = ".sebelum-pulihkan"
        private val PENDAMPING = listOf("", "-wal", "-shm", "-journal")
        private const val LANGKAH_PROGRES = 256L * 1024L
    }
}
