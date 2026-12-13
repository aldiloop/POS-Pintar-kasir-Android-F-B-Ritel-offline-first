package com.pospintar.app.bukti

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pospintar.app.PosPintarApp
import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.crypto.DatabaseManager
import com.pospintar.app.data.repository.PayloadSync
import com.pospintar.app.payment.FotoBuktiTercatat
import com.pospintar.app.util.Jam
import com.pospintar.app.util.idBaru
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * Hapus foto bukti otomatis (privasi). Periodik tiap [INTERVAL_JAM] jam tanpa syarat jaringan
 * (offline tetap jalan) dan dijadwalkan ulang otomatis oleh WorkManager setelah HP restart.
 * Dipicu juga sekali segera setelah rekonsiliasi atau tutup shift ([jalankanSekarang]).
 * Gagal hapus tidak memicu retry cepat: berkas itu dicoba lagi di siklus berikutnya.
 */
class HapusFotoBuktiWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as PosPintarApp).container
        val db = (container.databaseManager.buka() as? DatabaseManager.Status.Siap)?.db ?: return Result.success()
        val mode = container.settingsStore.retensiFotoBukti.first()
        return try {
            PembersihFotoBukti(SumberFotoBuktiRoom(db), PenyimpanFotoBukti(applicationContext), Jam.SISTEM).jalankan(mode)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val NAMA_PERIODIK = "hapus-foto-bukti-periodik"
        const val NAMA_SEKALI = "hapus-foto-bukti-sekali"
        private const val INTERVAL_JAM = 6L

        fun jadwalkanPeriodik(context: Context) {
            val permintaan = PeriodicWorkRequestBuilder<HapusFotoBuktiWorker>(INTERVAL_JAM, TimeUnit.HOURS).build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(NAMA_PERIODIK, ExistingPeriodicWorkPolicy.KEEP, permintaan)
        }

        /** Jalankan sekali sesegera mungkin (setelah rekonsiliasi / tutup shift / ubah pengaturan). */
        fun jalankanSekarang(context: Context) {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                NAMA_SEKALI, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<HapusFotoBuktiWorker>().build(),
            )
        }
    }
}

/** [SumberFotoBukti] di atas Room. */
class SumberFotoBuktiRoom(private val db: AppDatabase) : SumberFotoBukti {
    override suspend fun daftar(): List<FotoBuktiTercatat> = db.orderDao().daftarFotoBukti()

    override suspend fun lepas(orderId: String, nama: String) = db.orderDao().lepasFotoBukti(orderId, nama)

    override suspend fun catatDihapus(foto: FotoBuktiTercatat, waktu: Long) {
        val log = AuditLog(
            id = idBaru(), outletId = foto.outletId, userId = "sistem", aksi = AksiAudit.FOTO_BUKTI_DIHAPUS,
            refId = foto.orderId, detail = "status=${foto.statusVerifikasi?.name}", waktu = waktu, createdAt = waktu, updatedAt = waktu,
        )
        db.auditDao().insert(log)
        db.syncDao().antrekan(PayloadSync.audit(log, waktu))
    }
}
