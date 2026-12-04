package com.pospintar.app.backup

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pospintar.app.MainActivity
import com.pospintar.app.PosPintarApp
import com.pospintar.app.R
import com.pospintar.app.data.crypto.DatabaseManager
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * Notifikasi stok menipis (T14.6, R19-AC3): sekali sehari memeriksa produk yang stoknya
 * di bawah stokMinimum di outlet aktif; hanya aktif bila pemilik menghidupkan
 * [com.pospintar.app.data.SettingsStore.notifikasiStokAktif]. Notifikasi berisi jumlah produk
 * dan contoh nama, tanpa harga atau data sensitif.
 */
class PengingatStokMenipisWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? PosPintarApp ?: return Result.success()
        val c = app.container
        if (!c.settingsStore.onboardingSelesai.first()) return Result.success()
        if (!c.settingsStore.notifikasiStokAktif.first()) return Result.success()
        if (c.databaseManager.buka() !is DatabaseManager.Status.Siap) return Result.success()
        val db = c.databaseManager.database ?: return Result.success()
        val outletId = c.settingsStore.outletAktifId.first() ?: db.outletDao().ambilPertama()?.id
            ?: return Result.success()
        val menipis = try {
            db.produkDao().observeStokMenipis(outletId).first()
        } catch (e: Exception) {
            return Result.success()
        }
        if (menipis.isEmpty()) {
            // Semua sudah pulih: bersihkan daftar agar kejadian menipis berikutnya diberitahu lagi.
            c.settingsStore.setStokMenipisDiberitahu(emptySet())
            return Result.success()
        }
        // T14.6: hanya produk yang belum pernah diberitahu yang memicu notifikasi; produk
        // yang stoknya pulih keluar dari daftar sehingga kejadian berikutnya diberitahu lagi.
        val sudah = c.settingsStore.stokMenipisDiberitahu.first()
        val baru = menipis.filter { it.id !in sudah }
        c.settingsStore.setStokMenipisDiberitahu(menipis.map { it.id }.toSet())
        if (baru.isEmpty()) return Result.success()
        tampilkanNotifikasi(applicationContext, baru.size, baru.first().nama)
        return Result.success()
    }

    companion object {
        private const val KERJA_HARIAN = "pengingat_stok_menipis_harian"
        private const val KANAL = "pengingat_stok"
        private const val ID_NOTIFIKASI = 4102

        /** Jadwalkan pemeriksaan harian (KEEP: tidak menggandakan jadwal). */
        fun jadwalkanHarian(context: Context) {
            val req = PeriodicWorkRequestBuilder<PengingatStokMenipisWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(KERJA_HARIAN, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun tampilkanNotifikasi(context: Context, jumlah: Int, contohNama: String) {
            if (!PengingatBackupAndroid.notifikasiDiizinkan(context)) return
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(
                NotificationChannel(KANAL, context.getString(R.string.stok_kanal), NotificationManager.IMPORTANCE_DEFAULT)
            )
            val buka = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val notif = NotificationCompat.Builder(context, KANAL)
                .setSmallIcon(R.drawable.ic_notif_backup)
                .setContentTitle(context.getString(R.string.stok_judul))
                .setContentText(context.getString(R.string.stok_teks, jumlah, contohNama))
                .setContentIntent(buka)
                .setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build()
            try {
                nm.notify(ID_NOTIFIKASI, notif)
            } catch (e: SecurityException) {
                // Izin dicabut di antara pemeriksaan dan notify; lencana di Beranda tetap tampil.
            }
        }
    }
}
