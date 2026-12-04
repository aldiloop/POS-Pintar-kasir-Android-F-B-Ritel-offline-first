package com.pospintar.app.sync

import com.pospintar.app.data.SyncQueue
import com.pospintar.app.net.HttpClient

/**
 * Hasil pengiriman satu batch antrean ke server sinkronisasi (T10.2, R43-AC2).
 */
sealed interface HasilKirim {
    /** Batch diterima server; entri boleh dihapus dari antrean. */
    data object Berhasil : HasilKirim

    /**
     * Sebagian diterima, sebagian ditolak server (T10A.2, R43-AC2). Yang diterima tetap
     * dihapus dari antrean dan ditandai SYNCED; yang ditolak dicatat alasannya (maks 200
     * karakter) dan percobaannya naik — bukan dihapus diam-diam.
     */
    data class Sebagian(val diterima: List<String>, val ditolak: Map<String, String>) : HasilKirim

    /** Gagal sementara (jaringan putus / server 5xx): antrean dipertahankan, coba lagi nanti. */
    data class Sementara(val pesan: String) : HasilKirim

    /**
     * Gagal permanen (400/401/403): antrean tetap dipertahankan (tidak dihapus diam-diam),
     * tetapi Worker tidak me-retry membabi-buta — perbaikan butuh campur tangan pemilik
     * (misalnya token kedaluwarsa diisi ulang di Pengaturan).
     */
    data class Permanen(val pesan: String) : HasilKirim

    /** Tidak ada server yang dikonfigurasi (T10.2): lewati pengiriman, antrean tetap tersimpan. */
    data object Dilewati : HasilKirim
}

/**
 * Antarmuka pengiriman antrean sinkronisasi ke server milik pemilik (T10.2, R43).
 *
 * v1.0 tidak membawa implementasi HTTP sungguhan: [NoOpSyncApi] adalah implementasi aktif
 * sampai T10A.1 ([RestSyncApi]) menyediakan HttpClient + konfigurasi URL/token dari Pengaturan
 * Owner. Antarmuka ini dibuat agar [SyncWorker] dan [PemrosesAntrean] dapat diuji tanpa server.
 */
interface SyncApi {
    /** Kirim satu batch (maks 200 entri, T10.2) secara atomik menurut kontrak server. */
    suspend fun kirimBatch(batch: List<SyncQueue>): HasilKirim
}

/** Implementasi aktif v1.0 tanpa backend: tidak mengirim apa pun (R43-AC1, T10.2). */
object NoOpSyncApi : SyncApi {
    override suspend fun kirimBatch(batch: List<SyncQueue>): HasilKirim = HasilKirim.Dilewati
}

/**
 * Penyedia [SyncApi] aktif (T10.2, T10A.3). Default [NoOpSyncApi]; [perbarui] menggantinya
 * dengan [RestSyncApi] bila URL + token sudah diisi di Pengaturan Owner, dan mengembalikannya
 * ke NoOp bila konfigurasi dihapus (R44-AC3). Ditulis sekali di start aplikasi / saat
 * pengaturan berubah. Token tidak pernah dicatat di log.
 */
object PenyediaSyncApi {
    @Volatile
    var api: SyncApi = NoOpSyncApi

    /** Terapkan konfigurasi terbaru (null = belum dikonfigurasi → NoOp). */
    fun perbarui(konfigurasi: KonfigurasiSync?, http: HttpClient) {
        api = if (konfigurasi != null) RestSyncApi(http, konfigurasi) else NoOpSyncApi
    }
}
