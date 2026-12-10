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
     * Parkir entri yang ditolak server: percobaan +1 dan `terakhirError` = [alasan] (wajib
     * berawalan [PemrosesAntrean.AWALAN_DITOLAK]). Entri parkir tidak diambil lagi oleh
     * [ambilBatch] sampai Owner menekan "Kirim ulang yang ditolak" (R43-AC2).
     */
    suspend fun tandaiDitolak(id: Long, alasan: String)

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
    override suspend fun tandaiDitolak(id: Long, alasan: String) = dao.tambahPercobaan(id, alasan)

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

/**
 * Ringkasan satu kali proses antrean (untuk status di Pengaturan, log, dan unit test).
 *
 * - [ditolak]: jumlah entri yang ditolak server pada proses ini dan diparkir (R43-AC2).
 * - [tokenDitolak]: server menjawab 401/403 ([HasilKirim.Permanen]); sync berhenti tanpa
 *   retry otomatis sampai token diperbarui Owner.
 */
data class RingkasanProses(
    val terkirim: Int,
    val dilewati: Boolean,
    val gagalSementara: Boolean,
    val ditolak: Int = 0,
    val tokenDitolak: Boolean = false,
)

/**
 * Logika pengiriman antrean, tanpa ketergantungan Android (T10.2).
 *
 * - Batch diambil 200 entri sekali jalan (R43-AC2), diurutkan id (FIFO).
 * - [HasilKirim.Berhasil]: semua entri ditandai SYNCED lalu dihapus, lanjut batch berikutnya.
 * - [HasilKirim.Sebagian]: yang diterima ditandai SYNCED lalu dihapus; yang ditolak diparkir
 *   ([AksesAntrean.tandaiDitolak], alasan berawalan [AWALAN_DITOLAK]) sehingga tidak menahan
 *   entri di belakangnya. Entri yang tidak disebut server (tidak diterima, tidak ditolak)
 *   dicatat percobaannya dan proses berhenti sebagai gagal sementara. Bila ada yang diterima,
 *   proses lanjut ke batch berikutnya; bila seluruh batch ditolak, proses berhenti di sini
 *   (penolakan menyeluruh biasanya sistematis, jadi tidak memarkir seluruh antrean sekaligus).
 * - Gagal sementara: `percobaan` +1 dan pesan error dicatat, entri dipertahankan untuk retry
 *   berikutnya (backoff ditangani WorkManager).
 * - Gagal permanen (token ditolak): entri dipertahankan apa adanya (tidak dihapus diam-diam),
 *   proses berhenti dan [RingkasanProses.tokenDitolak] = true.
 * - [HasilKirim.Dilewati] (NoOp, belum ada server): tidak ada yang dihapus, tidak ada retry.
 * - Pengaman: bila batch berikutnya memuat entri yang sudah diproses pada putaran ini (artinya
 *   penyimpanan tidak maju), proses berhenti sebagai gagal sementara, bukan berputar tanpa akhir.
 */
class PemrosesAntrean(
    private val akses: AksesAntrean,
    private val api: SyncApi,
) {
    suspend fun proses(): RingkasanProses {
        var terkirim = 0
        var ditolak = 0
        val sudahDiproses = HashSet<Long>()
        fun ringkas(dilewati: Boolean = false, gagalSementara: Boolean = false, tokenDitolak: Boolean = false) =
            RingkasanProses(terkirim, dilewati, gagalSementara, ditolak, tokenDitolak)
        while (true) {
            val batch = akses.ambilBatch(BATAS_BATCH)
            if (batch.isEmpty()) return ringkas()
            if (batch.any { it.id in sudahDiproses }) return ringkas(gagalSementara = true)
            batch.forEach { sudahDiproses += it.id }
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
                    val diterima = batch.filter { hasil.diterima.contains(it.entityId) }
                    for (item in diterima) akses.tandaiSynced(item.entityType, item.entityId, item.updatedAt)
                    akses.hapus(diterima.map { it.id })
                    terkirim += diterima.size
                    val idDiterima = diterima.map { it.id }.toSet()
                    var adaTakDijawab = false
                    for (item in batch) {
                        if (item.id in idDiterima) continue
                        val alasan = hasil.ditolak[item.entityId]
                        if (alasan != null) {
                            akses.tandaiDitolak(item.id, (AWALAN_DITOLAK + alasan).take(200))
                            ditolak++
                        } else {
                            akses.tambahPercobaan(item.id, PESAN_TAK_DIJAWAB)
                            adaTakDijawab = true
                        }
                    }
                    if (adaTakDijawab) return ringkas(gagalSementara = true)
                    if (diterima.isEmpty()) return ringkas()
                }
                is HasilKirim.Dilewati -> return ringkas(dilewati = true)
                is HasilKirim.Sementara -> {
                    for (item in batch) akses.tambahPercobaan(item.id, hasil.pesan.take(200))
                    return ringkas(gagalSementara = true)
                }
                is HasilKirim.Permanen -> {
                    for (item in batch) akses.tambahPercobaan(item.id, "PERMANEN: ${hasil.pesan}".take(200))
                    return ringkas(tokenDitolak = true)
                }
            }
        }
    }

    companion object {
        /** Ukuran batch push (R43-AC2). */
        const val BATAS_BATCH = 200

        /**
         * Awalan `terakhirError` untuk entri yang ditolak server (diparkir). Harus konsisten
         * dengan literal `'DITOLAK:%'` di query `SyncDao`.
         */
        const val AWALAN_DITOLAK = "DITOLAK: "

        /** Error untuk entri yang tidak disebut server di jawaban push (dikirim ulang nanti). */
        const val PESAN_TAK_DIJAWAB = "Tidak dijawab server."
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
 * - Token ditolak saat push (401/403): pull dilewati, status "Token ditolak server.".
 * - Pull macet (hasMore=true tanpa cursor baru, [SiklusPull]): status gagal, Result.success.
 * - Ada entri yang ditolak server: entri diparkir, status menyebut jumlah ditolak.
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
        // Push 401/403 (R43-AC2): berhenti, tanpa pull dan tanpa retry otomatis sampai token
        // diperbarui Owner.
        var tokenDitolak = ringkasan.tokenDitolak
        var jamTidakTepat = false
        var pullMacet = false
        var pullDiterapkan = 0
        // Pull (T10A.4): hanya bila ada server aktif; push dulu, lalu pull per outlet sampai
        // hasMore=false (R43-AC2). NoOp tidak pull.
        if (api is RestSyncApi && !tokenDitolak) {
            try {
                val pull = SiklusPull(api, PenerapPull(db)).jalankan()
                pullDiterapkan = pull.diterapkan
                tokenDitolak = pull.tokenDitolak
                gagalSementara = gagalSementara || pull.gagalSementara
                pullMacet = pull.pullMacet
                jamTidakTepat = pull.jamTidakTepat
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
            pullMacet -> "Gagal: server mengirim data sinkronisasi tidak wajar."
            ringkasan.ditolak > 0 -> "Sebagian perubahan ditolak server. Lihat jumlah ditolak di layar Sinkronisasi."
            jamTidakTepat -> "Berhasil — jam HP tidak tepat, cek pengaturan waktu."
            ringkasan.terkirim > 0 || pullDiterapkan > 0 -> "Berhasil"
            else -> null // Tidak ada perubahan: biarkan status sebelumnya.
        }
        if (statusTeks != null) container.settingsStore.setSyncStatus(statusTeks)
        // Token ditolak dan data pull tidak wajar: Result.success agar tidak retry tanpa henti;
        // kerja periodik berikutnya mencoba lagi.
        return if (gagalSementara && !tokenDitolak) Result.retry() else Result.success()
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
