package com.pospintar.app

import android.app.Application
import android.util.Log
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

    override fun onCreate() {
        super.onCreate()
        // Perekam crash (diagnosis force close rilis): jejak error ditulis ke penyimpanan
        // internal aplikasi (filesDir, tidak bisa dibaca aplikasi lain dan dikecualikan dari
        // backup). Pengguna mengirimnya ke pengembang lewat tombol di layar Bantuan.
        // Handler lama tetap dipanggil supaya dialog crash sistem muncul.
        val handlerLama = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val berkas = File(filesDir, NAMA_BERKAS_CRASH)
                berkas.writeText("Waktu: ${java.util.Date()}\n${Log.getStackTraceString(error)}")
            } catch (_: Exception) {
            }
            handlerLama?.uncaughtException(thread, error)
        }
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
        // Hapus foto bukti bayar sesuai pengaturan retensi (privasi); jalan juga saat offline.
        com.pospintar.app.bukti.HapusFotoBuktiWorker.jadwalkanPeriodik(this)
    }

    companion object {
        /** Nama berkas log crash di filesDir; dipakai juga oleh tombol bagikan di Bantuan. */
        const val NAMA_BERKAS_CRASH = "crash-pos-pintar.txt"
    }
}
