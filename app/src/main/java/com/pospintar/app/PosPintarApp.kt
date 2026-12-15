package com.pospintar.app

import android.app.Application
import android.content.Context
import com.pospintar.app.diagnosa.PerekamCrash
import com.pospintar.app.payment.VerifikasiWorker
import com.pospintar.app.sync.SyncWorker
import java.io.File

/**
 * Kelas Application (T2.2). Hanya membuat [AppContainer]; tidak ada kerja berat di sini
 * agar cold start tetap cepat (R37-AC1). Database dibuka belakangan di luar main thread.
 */
class PosPintarApp : Application() {
    lateinit var container: AppContainer
        private set

    /**
     * Perekam crash dipasang di sini — hook paling awal sebelum `onCreate`, WorkManager, dan
     * Compose. Crash yang tidak tertangkap ditulis ke `filesDir/crash-pos-pintar.txt` dan
     * ditampilkan penuh di layar supaya bisa dipotret tanpa ADB (lihat [PerekamCrash]).
     */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        PerekamCrash.pasang(this)
    }

    override fun onCreate() {
        super.onCreate()
        // Versi lama menulis log crash ke Android/data (penyimpanan eksternal); hapus sisanya.
        // Dijalankan di thread latar agar cold start tidak menunggu akses disk.
        Thread { runCatching { getExternalFilesDir(null)?.let { File(it, NAMA_BERKAS_CRASH).delete() } } }.start()
        container = AppContainer(this)
        // Terapkan konfigurasi sync yang tersimpan (T10A.3): RestSyncApi bila URL+token ada.
        container.perbaruiSync()
        // Sinkronisasi periodik 15 menit saat ada koneksi (T10.3); KEEP = tidak duplikat.
        SyncWorker.jadwalkanPeriodik(this)
        // Verifikasi pembayaran gateway + rekonsiliasi manual (T13A.4, T13A.10).
        VerifikasiWorker.jadwalkanPeriodik(this)
    }

    companion object {
        /** Nama berkas log crash di filesDir; dipakai juga oleh tombol bagikan di Bantuan. */
        const val NAMA_BERKAS_CRASH = "crash-pos-pintar.txt"
    }
}
