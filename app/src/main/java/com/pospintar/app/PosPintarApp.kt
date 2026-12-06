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
        // Perekam crash sementara (diagnosis force close rilis): tulis jejak error ke
        // Android/data/com.pospintar.app/files/crash-pos-pintar.txt supaya bisa dikirim
        // ke pengembang. Handler lama tetap dipanggil supaya dialog crash sistem muncul.
        val handlerLama = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val berkas = File(getExternalFilesDir(null), "crash-pos-pintar.txt")
                berkas.writeText("Waktu: ${java.util.Date()}\n${Log.getStackTraceString(error)}")
            } catch (_: Exception) {
            }
            handlerLama?.uncaughtException(thread, error)
        }
        container = AppContainer(this)
        // Terapkan konfigurasi sync yang tersimpan (T10A.3): RestSyncApi bila URL+token ada.
        container.perbaruiSync()
        // Sinkronisasi periodik 15 menit saat ada koneksi (T10.3); KEEP = tidak duplikat.
        SyncWorker.jadwalkanPeriodik(this)
        // Verifikasi pembayaran gateway + rekonsiliasi manual (T13A.4, T13A.10).
        VerifikasiWorker.jadwalkanPeriodik(this)
    }
}
