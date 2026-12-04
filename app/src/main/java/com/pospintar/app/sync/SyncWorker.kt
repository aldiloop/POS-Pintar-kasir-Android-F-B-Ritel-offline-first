package com.pospintar.app.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pospintar.app.PosPintarApp
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.SyncQueue
import com.pospintar.app.data.crypto.DatabaseManager
import com.pospintar.app.data.repository.PayloadSync
import java.util.concurrent.TimeUnit

/**
 * Akses antrean sinkronisasi untuk [PemrosesAntrean]. Dipisah dari Room agar logika pengiriman
 * dapat diuji di JVM dengan implementasi in-memory (T10.2, T22.9).
 */
interface AksesAntrean {
    suspend fun ambilBatch(batas: Int): List<SyncQueue>
    suspend fun hapus(ids: List<Long>)
    suspend fun tambahPercobaan(id: Long, error: String)

    /**
     * Tandai record sumber SYNCED setelah push sukses (T10.4). Guard `updatedAt`: bila record
     * diedit sesudah antrean dibuat, tandanya tidak berubah (tetap PENDING + antrean baru).
     */
    suspend fun tandaiSynced(entityType: String, entityId: String, updatedAt: Long)
}

class RoomAksesAntrean(private val db: AppDatabase) : AksesAntrean {
    private val dao = db.syncDao()
    override suspend fun ambilBatch(batas: Int) = dao.ambilBatch(batas)
    override suspend fun hapus(ids: List<Long>) = dao.hapus(ids)
    override suspend fun tambahPercobaan(id: Long, error: String) = dao.tambahPercobaan(id, error)

    override suspend fun tandaiSynced(entityType: String, entityId: String, updatedAt: Long) {
        when (entityType) {
            PayloadSync.ORDER -> db.orderDao().tandaiOrderSynced(entityId, updatedAt)
            PayloadSync.ORDER_ITEM -> db.orderDao().tandaiItemSynced(entityId, updatedAt)
            PayloadSync.PAYMENT -> db.orderDao().tandaiPaymentSynced(entityId, updatedAt)
            PayloadSync.STOCK_MOVEMENT -> db.stokDao().tandaiSynced(entityId, updatedAt)
            PayloadSync.CASH_MOVEMENT -> db.shiftDao().tandaiKasSynced(entityId, updatedAt)
            PayloadSync.AUDIT_LOG -> db.auditDao().tandaiSynced(entityId, updatedAt)
            PayloadSync.PRODUCT -> db.produkDao().tandaiProdukSynced(entityId, updatedAt)
            PayloadSync.CATEGORY -> db.produkDao().tandaiKategoriSynced(entityId, updatedAt)
            PayloadSync.TABLE -> db.mejaDao().tandaiSynced(entityId, updatedAt)
            PayloadSync.OUTLET -> db.outletDao().tandaiSynced(entityId, updatedAt)
            PayloadSync.CUSTOMER -> db.pelangganDao().tandaiPelangganSynced(entityId, updatedAt)
            PayloadSync.POINT_LEDGER -> db.pelangganDao().tandaiLedgerSynced(entityId, updatedAt)
            PayloadSync.USER -> db.userDao().tandaiSynced(entityId, updatedAt)
            // Tipe tak dikenal (misal dari versi lama): abaikan, antrean tetap dihapus karena
            // server sudah menerimanya — jangan gagalkan seluruh batch karenanya.
            else -> Unit
        }
    }
}

/** Ringkasan satu kali proses antrean (untuk log + unit test). */
data class RingkasanProses(
    val terkirim: Int,
    val dilewati: Boolean,
    val gagalSementara: Boolean,
)

/**
 * Logika pengiriman antrean, tanpa ketergantungan Android (T10.2).
 *
 * - Batch diambil 200 entri sekali jalan (R43-AC2), diurutkan id (FIFO).
 * - Hanya dihapus dari antrean bila server menjawab [HasilKirim.Berhasil].
 * - Gagal sementara: `percobaan` +1 dan pesan error dicatat, entri dipertahankan untuk retry
 *   berikutnya (backoff ditangani WorkManager).
 * - Gagal permanen: entri dipertahankan apa adanya (tidak dihapus diam-diam) dan proses
 *   berhenti agar tidak membanjiri server dengan request yang pasti ditolak.
 * - [HasilKirim.Dilewati] (NoOp, belum ada server): tidak ada yang dihapus, tidak ada retry.
 */
class PemrosesAntrean(
    private val akses: AksesAntrean,
    private val api: SyncApi,
) {
    suspend fun proses(): RingkasanProses {
        var terkirim = 0
        while (true) {
            val batch = akses.ambilBatch(BATAS_BATCH)
            if (batch.isEmpty()) return RingkasanProses(terkirim, dilewati = false, gagalSementara = false)
            when (val hasil = api.kirimBatch(batch)) {
                is HasilKirim.Berhasil -> {
                    // Tandai dulu, hapus antrean sesudahnya: bila proses mati di tengah, kirim
                    // ulang berikutnya tidak berbahaya (UPSERT idempoten), sementara urutan
                    // sebaliknya bisa meninggalkan record PENDING tanpa antrean.
                    for (item in batch) akses.tandaiSynced(item.entityType, item.entityId, item.updatedAt)
                    akses.hapus(batch.map { it.id })
                    terkirim += batch.size
                }
                is HasilKirim.Sebagian -> {
                    // Yang diterima: SYNCED lalu hapus. Yang ditolak: catat alasan + percobaan.
                    val diterima = batch.filter { hasil.diterima.contains(it.entityId) }
                    for (item in diterima) akses.tandaiSynced(item.entityType, item.entityId, item.updatedAt)
                    akses.hapus(diterima.map { it.id })
                    terkirim += diterima.size
                    for (item in batch) {
                        val alasan = hasil.ditolak[item.entityId] ?: continue
                        akses.tambahPercobaan(item.id, "DITOLAK: $alasan".take(200))
                    }
                    // Berhenti di batch ini: penolakan server biasanya sistematis (validasi),
                    // mengulang batch berikutnya tanpa jeda hanya menambah beban.
                    return RingkasanProses(terkirim, dilewati = false, gagalSementara = false)
                }
                is HasilKirim.Dilewati -> return RingkasanProses(terkirim, dilewati = true, gagalSementara = false)
                is HasilKirim.Sementara -> {
                    for (item in batch) akses.tambahPercobaan(item.id, hasil.pesan.take(200))
                    return RingkasanProses(terkirim, dilewati = false, gagalSementara = true)
                }
                is HasilKirim.Permanen -> {
                    for (item in batch) akses.tambahPercobaan(item.id, "PERMANEN: ${hasil.pesan}".take(200))
                    return RingkasanProses(terkirim, dilewati = false, gagalSementara = false)
                }
            }
        }
    }

    companion object {
        /** Ukuran batch push (R43-AC2). */
        const val BATAS_BATCH = 200
    }
}

/**
 * Worker sinkronisasi (T10.3, R10-AC2, R43-AC2).
 *
 * Dijalankan periodik tiap 15 menit (minimum WorkManager) saat ada koneksi, dan sekali jalan
 * setelah checkout berhasil. Membuka database sendiri bila proses baru saja dimulai
 * (WorkManager dapat jalan tanpa aplikasi dibuka), memakai [PenyediaSyncApi.api] aktif.
 *
 * - Antrean kosong / dilewati (NoOp): Result.success, tidak ada retry.
 * - Gagal sementara: Result.retry (backoff eksponensial WorkManager, min 30 detik).
 * - Gagal permanen / DB tidak dapat dibuka: Result.success agar tidak retry tanpa henti;
 *   pemilik memperbaiki lewat Pengaturan, dan kerja periodik berikutnya mencoba lagi.
 * - `waktuSyncTerakhir` dicatat hanya bila ada batch yang benar-benar terkirim.
 */
class SyncWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as PosPintarApp).container
        val status = container.databaseManager.buka()
        val db = (status as? DatabaseManager.Status.Siap)?.db ?: return Result.success()
        val api = PenyediaSyncApi.api
        val akses = RoomAksesAntrean(db)
        val ringkasan = try {
            PemrosesAntrean(akses, api).proses()
        } catch (e: Exception) {
            return Result.retry()
        }
        var gagalSementara = ringkasan.gagalSementara
        var tokenDitolak = false
        var jamTidakTepat = false
        var pullDiterapkan = 0
        // Pull (T10A.4): hanya bila ada server aktif; push dulu, lalu pull per outlet sampai
        // hasMore=false (R43-AC2). NoOp tidak pull.
        if (api is RestSyncApi) {
            val penerap = PenerapPull(db)
            try {
                for (outletId in penerap.daftarOutletIds()) {
                    var cursor = penerap.ambilCursor(outletId)?.cursorPull
                    var masihAda: Boolean
                    do {
                        when (val pull = api.pull(outletId, cursor)) {
                            is HasilPull.Sukses -> {
                                val hasil = penerap.terapkan(outletId, pull.perubahan, System.currentTimeMillis())
                                pullDiterapkan += hasil.diterapkan
                                // Cursor disimpan hanya setelah batch tersimpan (R43-AC4).
                                penerap.simpanCursor(outletId, pull.cursorBerikutnya, System.currentTimeMillis())
                                cursor = pull.cursorBerikutnya
                                masihAda = pull.masihAda
                                val serverTime = pull.serverTime
                                if (serverTime != null &&
                                    kotlin.math.abs(System.currentTimeMillis() - serverTime) > RestSyncApi.BATAS_SELISIH_JAM_MS
                                ) {
                                    jamTidakTepat = true
                                }
                            }
                            HasilPull.TokenDitolak -> {
                                tokenDitolak = true
                                masihAda = false
                            }
                            is HasilPull.Sementara -> {
                                gagalSementara = true
                                masihAda = false
                            }
                        }
                    } while (masihAda)
                }
            } catch (e: Exception) {
                gagalSementara = true
            }
        }
        val sekarang = System.currentTimeMillis()
        if (ringkasan.terkirim > 0 || pullDiterapkan > 0) {
            container.settingsStore.setSyncTerakhir(sekarang)
        }
        // Status jujur di Pengaturan (R44-AC5): tanpa token/URL/respons mentah di pesannya.
        val statusTeks = when {
            tokenDitolak -> "Token ditolak server."
            gagalSementara -> "Gagal: tidak ada internet atau server tidak merespons."
            ringkasan.terkirim > 0 || pullDiterapkan > 0 -> "Berhasil"
            else -> null // Tidak ada perubahan: biarkan status sebelumnya.
        }
        if (statusTeks != null) container.settingsStore.setSyncStatus(statusTeks)
        if (jamTidakTepat) container.settingsStore.setSyncStatus("Berhasil — jam HP tidak tepat, cek pengaturan waktu.")
        return if (gagalSementara) Result.retry() else Result.success()
    }

    companion object {
        const val NAMA_PERIODIK = "sync-periodik"
        const val NAMA_SEKALI = "sync-sekali"

        private val batasan get() = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        /** Kerja periodik tiap 15 menit saat ada koneksi (T10.3). Idempotent (KEEP). */
        fun jadwalkanPeriodik(context: Context) {
            val permintaan = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(batasan)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(NAMA_PERIODIK, ExistingPeriodicWorkPolicy.KEEP, permintaan)
        }

        /** Satu kali jalan sesudah checkout / perubahan penting (T10.3). Idempotent (REPLACE). */
        fun jadwalkanSekali(context: Context) {
            val permintaan = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(batasan)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(NAMA_SEKALI, ExistingWorkPolicy.REPLACE, permintaan)
        }
    }
}
