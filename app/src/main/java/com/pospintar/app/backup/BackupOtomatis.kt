package com.pospintar.app.backup

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pospintar.app.AppContainer
import com.pospintar.app.MainActivity
import com.pospintar.app.PosPintarApp
import com.pospintar.app.R
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.crypto.DatabaseManager
import com.pospintar.app.util.SecureStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Alasan backup otomatis gagal; disimpan dengan nama enum di [SettingsStore]. */
enum class AlasanGagalOtomatis { FOLDER_TIDAK_BISA_DIAKSES, PASSWORD_HILANG, GAGAL_MENULIS }

/** Hasil backup otomatis terakhir untuk layar Backup. [alasan] null = berhasil. */
data class StatusBackupOtomatis(val waktu: Long, val alasan: AlasanGagalOtomatis?) {
    val berhasil: Boolean get() = alasan == null
}

/**
 * Rotasi file backup otomatis (R38-AC15). Hanya file berpenanda [PENANDA] yang dihitung dan
 * dihapus; backup manual di folder yang sama tidak pernah disentuh.
 */
object RotasiBackupOtomatis {
    const val SIMPAN_MAKS = 7
    const val PENANDA = "-otomatis"

    data class Berkas(val id: String, val nama: String, val diubah: Long)

    /** `pospintar-KODE-20261207-1830.posbak` → `pospintar-KODE-20261207-1830-otomatis.posbak`. */
    fun namaFile(namaDefault: String): String = namaDefault.removeSuffix(".posbak") + PENANDA + ".posbak"

    fun milikOtomatis(nama: String): Boolean =
        nama.startsWith("pospintar-") && nama.contains(PENANDA) && nama.endsWith(".posbak")

    /** Berkas otomatis di luar [simpan] yang terbaru (urut waktu ubah, lalu nama bertimestamp). */
    fun yangDihapus(daftar: List<Berkas>, simpan: Int = SIMPAN_MAKS): List<Berkas> =
        daftar.filter { milikOtomatis(it.nama) }
            .sortedWith(compareByDescending<Berkas> { it.diubah }.thenByDescending { it.nama })
            .drop(simpan)
}

/**
 * Konfigurasi backup otomatis saat tutup shift (R38-AC15). Folder tujuan (URI SAF, bukan rahasia)
 * ada di [SettingsStore]; password backup disimpan di [SecureStore] (Android Keystore). Kunci
 * password tidak berawalan prefiks kredensial sehingga tidak pernah ikut file backup (R38-AC4).
 */
class KonfigurasiBackupOtomatis(private val settings: SettingsStore, private val secure: SecureStore) {
    val folder: Flow<String?> = settings.backupOtomatisFolder
    val status: Flow<StatusBackupOtomatis?> = settings.statusBackupOtomatis

    suspend fun aktif(): Boolean = folder.first() != null

    suspend fun simpan(folderUri: Uri, password: CharArray) {
        withContext(Dispatchers.IO) { secure.simpanString(KUNCI_PASSWORD, String(password)) }
        settings.setBackupOtomatisFolder(folderUri.toString())
    }

    /** Salinan password; pemanggil wajib mengosongkan array setelah dipakai. */
    suspend fun password(): CharArray? =
        withContext(Dispatchers.IO) { secure.ambilString(KUNCI_PASSWORD)?.toCharArray() }

    suspend fun matikan() {
        withContext(Dispatchers.IO) { secure.hapus(KUNCI_PASSWORD) }
        settings.setBackupOtomatisFolder(null)
    }

    companion object {
        private const val KUNCI_PASSWORD = "backup_otomatis_password"
    }
}

/** Menjalankan satu backup otomatis ke folder SAF lalu merotasi file lama. */
object BackupOtomatis {
    private const val KERJA = "backup_otomatis_tutup_shift"
    private const val MIME = "application/octet-stream"
    private const val KANAL = "backup_otomatis"
    private const val ID_NOTIFIKASI = 4102

    /** Antrekan backup (berurutan bila beberapa shift ditutup berdekatan). */
    fun jadwalkan(context: Context) {
        val req = OneTimeWorkRequestBuilder<BackupOtomatisWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(KERJA, ExistingWorkPolicy.APPEND_OR_REPLACE, req)
    }

    /** null = berhasil. Password dikosongkan dari memori sebelum fungsi selesai. */
    suspend fun jalankan(context: Context, c: AppContainer, folder: Uri): AlasanGagalOtomatis? =
        withContext(Dispatchers.IO) { jalankanDiIo(context.contentResolver, c, folder) }

    private suspend fun jalankanDiIo(resolver: ContentResolver, c: AppContainer, folder: Uri): AlasanGagalOtomatis? {
        val izinAda = resolver.persistedUriPermissions.any { it.uri == folder && it.isWritePermission }
        if (!izinAda) return AlasanGagalOtomatis.FOLDER_TIDAK_BISA_DIAKSES
        val pw = c.backupOtomatis.password() ?: return AlasanGagalOtomatis.PASSWORD_HILANG
        try {
            val induk = try {
                DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
            } catch (e: Exception) {
                return AlasanGagalOtomatis.FOLDER_TIDAK_BISA_DIAKSES
            }
            val nama = RotasiBackupOtomatis.namaFile(c.backupExporter.namaFileDefault())
            val berkas = try {
                DocumentsContract.createDocument(resolver, induk, MIME, nama)
            } catch (e: Exception) {
                null
            } ?: return AlasanGagalOtomatis.FOLDER_TIDAK_BISA_DIAKSES
            try {
                val out = resolver.openOutputStream(berkas, "w") ?: error("stream")
                val m = c.backupExporter.ekspor(out, pw)
                c.backupExporter.catatBerhasil(m)
            } catch (e: Exception) {
                // File setengah jadi tidak pernah lolos validasi restore, tetapi tetap dihapus.
                runCatching { DocumentsContract.deleteDocument(resolver, berkas) }
                return AlasanGagalOtomatis.GAGAL_MENULIS
            }
        } finally {
            pw.fill('\u0000')
        }
        runCatching { rotasi(resolver, folder) }
        return null
    }

    private fun rotasi(resolver: ContentResolver, folder: Uri) {
        val idInduk = DocumentsContract.getTreeDocumentId(folder)
        val anak = DocumentsContract.buildChildDocumentsUriUsingTree(folder, idInduk)
        val kolom = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        val daftar = ArrayList<RotasiBackupOtomatis.Berkas>()
        resolver.query(anak, kolom, null, null, null)?.use { cur ->
            while (cur.moveToNext()) {
                val id = cur.getString(0) ?: continue
                val nama = cur.getString(1) ?: continue
                val diubah = if (cur.isNull(2)) 0L else cur.getLong(2)
                daftar.add(RotasiBackupOtomatis.Berkas(id, nama, diubah))
            }
        }
        for (b in RotasiBackupOtomatis.yangDihapus(daftar)) {
            runCatching { DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(folder, b.id)) }
        }
    }

    /** Nama folder untuk ditampilkan; null bila tidak terbaca. */
    fun namaFolder(resolver: ContentResolver, folder: Uri): String? = try {
        val doc = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        resolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (e: Exception) {
        null
    }

    fun teksAlasan(context: Context, alasan: AlasanGagalOtomatis): String = context.getString(
        when (alasan) {
            AlasanGagalOtomatis.FOLDER_TIDAK_BISA_DIAKSES -> R.string.backup_otomatis_gagal_folder
            AlasanGagalOtomatis.PASSWORD_HILANG -> R.string.backup_otomatis_gagal_password
            AlasanGagalOtomatis.GAGAL_MENULIS -> R.string.backup_otomatis_gagal_menulis
        }
    )

    /** Notifikasi gagal tanpa data sensitif; diam bila izin notifikasi tidak ada. */
    fun notifikasiGagal(context: Context, alasan: AlasanGagalOtomatis) {
        if (!PengingatBackupAndroid.notifikasiDiizinkan(context)) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(KANAL, context.getString(R.string.backup_otomatis_kanal), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val buka = PendingIntent.getActivity(
            context, 2,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notif = NotificationCompat.Builder(context, KANAL)
            .setSmallIcon(R.drawable.ic_notif_backup)
            .setContentTitle(context.getString(R.string.backup_otomatis_notif_gagal_judul))
            .setContentText(teksAlasan(context, alasan))
            .setContentIntent(buka)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(ID_NOTIFIKASI, notif)
        } catch (e: SecurityException) {
            // Izin dicabut di antara pemeriksaan dan notify; status tetap tampil di layar Backup.
        }
    }
}

/**
 * Worker backup otomatis setelah shift ditutup (R38-AC15). Berjalan sebagai aksi sistem yang
 * diaktifkan Owner, jadi tidak bergantung pada peran yang sedang login (kasir boleh menutup shift).
 */
class BackupOtomatisWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? PosPintarApp ?: return Result.success()
        val c = app.container
        val folder = c.backupOtomatis.folder.first() ?: return Result.success()
        val alasan = if (c.databaseManager.buka() !is DatabaseManager.Status.Siap) {
            AlasanGagalOtomatis.GAGAL_MENULIS
        } else {
            try {
                BackupOtomatis.jalankan(applicationContext, c, Uri.parse(folder))
            } catch (e: Exception) {
                AlasanGagalOtomatis.GAGAL_MENULIS
            }
        }
        c.settingsStore.setStatusBackupOtomatis(System.currentTimeMillis(), alasan)
        if (alasan != null) BackupOtomatis.notifikasiGagal(applicationContext, alasan)
        return Result.success()
    }
}
