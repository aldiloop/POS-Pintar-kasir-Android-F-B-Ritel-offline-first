package com.pospintar.app.backup

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.pospintar.app.AppContainer
import com.pospintar.app.MainActivity
import com.pospintar.app.PosPintarApp
import com.pospintar.app.R
import com.pospintar.app.data.crypto.DatabaseManager
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Pengingat backup harian (T4A.9, R38-AC10). Memeriksa (a) N hari tanpa backup dan (b) ≥ M
 * transaksi PAID sejak backup terakhir. Pemeriksaan (b) saja juga dijadwalkan setelah checkout
 * lewat [PengingatBackupAndroid.periksaSetelahCheckout] (dipanggil T9.2).
 *
 * Bila izin notifikasi tidak ada, worker tidak menampilkan apa pun; dashboard Owner menampilkan
 * banner dari evaluasi yang sama.
 */
class BackupReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? PosPintarApp ?: return Result.success()
        val c = app.container
        if (!c.settingsStore.onboardingSelesai.first()) return Result.success()
        if (c.databaseManager.buka() !is DatabaseManager.Status.Siap) return Result.success()
        val hanyaTransaksi = inputData.getBoolean(KUNCI_HANYA_TRANSAKSI, false)
        val alasan = try {
            PengingatBackupAndroid.evaluasi(c, hanyaTransaksi)
        } catch (e: Exception) {
            null
        } ?: return Result.success()
        PengingatBackupAndroid.tampilkanNotifikasi(applicationContext, alasan)
        return Result.success()
    }

    companion object {
        const val KUNCI_HANYA_TRANSAKSI = "hanya_transaksi"
    }
}

/** Penjadwalan, evaluasi, dan notifikasi pengingat backup. */
object PengingatBackupAndroid {
    private const val KERJA_HARIAN = "pengingat_backup_harian"
    private const val KERJA_CHECKOUT = "pengingat_backup_checkout"
    private const val KANAL = "pengingat_backup"
    private const val ID_NOTIFIKASI = 4101
    const val AKSI_TUNDA = "com.pospintar.app.backup.TUNDA_PENGINGAT"

    /** Jadwalkan pemeriksaan harian (KEEP: tidak menggandakan jadwal). */
    fun jadwalkanHarian(context: Context) {
        val req = PeriodicWorkRequestBuilder<BackupReminderWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(KERJA_HARIAN, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    /** Pemeriksaan syarat (b) setelah checkout. WAJIB dipanggil T9.2 setelah transaksi PAID. */
    fun periksaSetelahCheckout(context: Context) {
        val req = OneTimeWorkRequestBuilder<BackupReminderWorker>()
            .setInputData(workDataOf(BackupReminderWorker.KUNCI_HANYA_TRANSAKSI to true))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(KERJA_CHECKOUT, ExistingWorkPolicy.REPLACE, req)
    }

    suspend fun evaluasi(c: AppContainer, hanyaTransaksi: Boolean): AlasanPengingat? {
        val db = c.databaseManager.database ?: return null
        val aturan = c.settingsStore.aturanPengingat.first()
        val terakhir = c.settingsStore.backupTerakhir.first()
        val sejak = db.orderDao().jumlahDibayarSejak(terakhir ?: 0L)
        val acuan = db.outletDao().ambilPertama()?.createdAt
        return EvaluasiPengingat.periksa(aturan, System.currentTimeMillis(), terakhir, acuan, sejak, hanyaTransaksi)
    }

    /** Notifikasi diizinkan (Android 13+: izin POST_NOTIFICATIONS diberikan). */
    fun notifikasiDiizinkan(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Teks pengingat tanpa data sensitif. */
    fun teks(context: Context, alasan: AlasanPengingat): String = when (alasan) {
        is AlasanPengingat.Transaksi -> context.getString(R.string.pengingat_teks_transaksi, alasan.jumlah)
        is AlasanPengingat.Hari -> context.getString(R.string.pengingat_teks_hari, alasan.hari.toInt())
        AlasanPengingat.BelumPernah -> context.getString(R.string.pengingat_teks_belum_pernah)
    }

    fun tampilkanNotifikasi(context: Context, alasan: AlasanPengingat) {
        if (!notifikasiDiizinkan(context)) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(KANAL, context.getString(R.string.pengingat_kanal), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val buka = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val tunda = PendingIntent.getBroadcast(
            context, 1,
            Intent(context, TundaPengingatReceiver::class.java).setAction(AKSI_TUNDA),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notif = NotificationCompat.Builder(context, KANAL)
            .setSmallIcon(R.drawable.ic_notif_backup)
            .setContentTitle(context.getString(R.string.pengingat_judul))
            .setContentText(teks(context, alasan))
            .setContentIntent(buka)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, context.getString(R.string.pengingat_tunda), tunda)
            .build()
        try {
            nm.notify(ID_NOTIFIKASI, notif)
        } catch (e: SecurityException) {
            // Izin dicabut di antara pemeriksaan dan notify; banner dashboard tetap tampil.
        }
    }

    fun batalkanNotifikasi(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(ID_NOTIFIKASI)
    }

    /** Tunda pengingat 1 hari (dari notifikasi, banner, atau layar Backup). */
    suspend fun tunda(context: Context, c: AppContainer) {
        c.settingsStore.setPengingatTundaSampai(EvaluasiPengingat.tundaSatuHari(System.currentTimeMillis()))
        batalkanNotifikasi(context)
    }
}

/** Aksi "Tunda 1 hari" pada notifikasi pengingat. Tidak diekspor (hanya PendingIntent aplikasi ini). */
class TundaPengingatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PengingatBackupAndroid.AKSI_TUNDA) return
        val app = context.applicationContext as? PosPintarApp ?: return
        val hasil = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PengingatBackupAndroid.tunda(context.applicationContext, app.container)
            } finally {
                hasil.finish()
            }
        }
    }
}
