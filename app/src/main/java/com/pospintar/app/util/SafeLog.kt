package com.pospintar.app.util

import android.util.Log
import com.pospintar.app.BuildConfig

/**
 * Satu-satunya jalur pencatatan log di aplikasi (T21.3, R34-AC1).
 *
 * - Nonaktif total di build rilis (`BuildConfig.DEBUG` false): tidak ada PIN, hash, API key,
 *   token, nomor HP pelanggan, maupun payload pembayaran yang bisa bocor lewat logcat.
 * - Aturan R8 `-assumenosideeffects` untuk `android.util.Log` (proguard-rules.pro) menghapus
 *   panggilan Log langsung yang tersisa; semua kode baru WAJIB memakai [SafeLog].
 * - Jangan pernah memasukkan data sensitif sebagai argumen, sekalipun di build debug.
 */
object SafeLog {
    private const val TAG = "POSPintar"

    fun d(pesan: String) {
        if (BuildConfig.DEBUG) Log.d(TAG, pesan)
    }

    fun i(pesan: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, pesan)
    }

    fun w(pesan: String, galat: Throwable? = null) {
        if (BuildConfig.DEBUG) Log.w(TAG, pesan, galat)
    }

    fun e(pesan: String, galat: Throwable? = null) {
        if (BuildConfig.DEBUG) Log.e(TAG, pesan, galat)
    }
}
