package com.pospintar.app.shift

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pospintar.app.MainActivity
import com.pospintar.app.PosPintarApp
import com.pospintar.app.R
import com.pospintar.app.backup.PengingatBackupAndroid
import com.pospintar.app.data.crypto.DatabaseManager
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * Aturan waktu pengingat tutup shift (R26-AC8), fungsi murni agar mudah diuji.
 * Shift TIDAK PERNAH ditutup otomatis: kas akhir harus dihitung kasir, jadi aplikasi hanya
 * menampilkan pop-up konfirmasi / notifikasi.
 */
object EvaluasiTutupShift {
    const val TUNDA_MENIT = 30L

    /** Kemunculan pertama [jamMenit] pada atau setelah [mulaiShift]. */
    fun waktuPengingat(mulaiShift: Long, jamMenit: Int, zona: ZoneId = ZoneId.systemDefault()): Long {
        val mulai = Instant.ofEpochMilli(mulaiShift).atZone(zona)
        var target = mulai.with(LocalTime.of(jamMenit / 60, jamMenit % 60))
        if (target.isBefore(mulai)) target = target.plusDays(1)
        return target.toInstant().toEpochMilli()
    }

    /** true bila pengingat untuk shift yang dimulai [mulaiShift] perlu tampil pada [sekarang]. */
    fun perluIngatkan(
        mulaiShift: Long,
        jamMenit: Int?,
        ditundaSampai: Long,
        sekarang: Long,
        zona: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        if (jamMenit == null) return false
        if (sekarang < ditundaSampai) return false
        return sekarang >= waktuPengingat(mulaiShift, jamMenit, zona)
    }

    /** Jeda sampai [jamMenit] berikutnya (hari ini bila belum lewat, selain itu besok). */
    fun jedaBerikutnya(sekarang: Long, jamMenit: Int, zona: ZoneId = ZoneId.systemDefault()): Long {
        val kini: ZonedDateTime = Instant.ofEpochMilli(sekarang).atZone(zona)
        var target = kini.with(LocalTime.of(jamMenit / 60, jamMenit % 60))
        if (!target.isAfter(kini)) target = target.plusDays(1)
        return target.toInstant().toEpochMilli() - sekarang
    }

    fun teksJam(jamMenit: Int): String = String.format(java.util.Locale.ROOT, "%02d.%02d", jamMenit / 60, jamMenit % 60)
}

/**
 * Notifikasi pengingat tutup shift saat aplikasi tertutup (R26-AC8). Dijadwalkan sekali pada jam
 * yang diatur, lalu menjadwalkan ulang dirinya untuk hari berikutnya.
 */
class PengingatTutupShiftWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? PosPintarApp ?: return Result.success()
        val c = app.container
        val jamMenit = c.settingsStore.jamTutupShift.first() ?: return Result.success()
        try {
            if (c.settingsStore.onboardingSelesai.first() &&
                c.databaseManager.buka() is DatabaseManager.Status.Siap
            ) {
                val db = c.databaseManager.database
                val tunda = c.settingsStore.tutupShiftDitundaSampai.first()
                val sekarang = System.currentTimeMillis()
                val adaTerbuka = db?.shiftDao()?.daftarShiftTerbuka().orEmpty()
                    .any { EvaluasiTutupShift.perluIngatkan(it.mulai, jamMenit, tunda, sekarang) }
                if (adaTerbuka) PengingatTutupShiftAndroid.tampilkanNotifikasi(applicationContext, jamMenit)
            }
        } finally {
            PengingatTutupShiftAndroid.jadwalkan(applicationContext, jamMenit)
        }
        return Result.success()
    }
}

object PengingatTutupShiftAndroid {
    private const val KERJA = "pengingat_tutup_shift"
    private const val KANAL = "pengingat_tutup_shift"
    private const val ID_NOTIFIKASI = 4103

    /** Jadwalkan pemeriksaan berikutnya pada [jamMenit]; null membatalkan jadwal. */
    fun jadwalkan(context: Context, jamMenit: Int?) {
        val wm = WorkManager.getInstance(context)
        if (jamMenit == null) {
            wm.cancelUniqueWork(KERJA)
            return
        }
        val jeda = EvaluasiTutupShift.jedaBerikutnya(System.currentTimeMillis(), jamMenit)
        val req = OneTimeWorkRequestBuilder<PengingatTutupShiftWorker>()
            .setInitialDelay(jeda, TimeUnit.MILLISECONDS)
            .build()
        wm.enqueueUniqueWork(KERJA, ExistingWorkPolicy.REPLACE, req)
    }

    fun tampilkanNotifikasi(context: Context, jamMenit: Int) {
        if (!PengingatBackupAndroid.notifikasiDiizinkan(context)) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(KANAL, context.getString(R.string.shift_pengingat_kanal), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val buka = PendingIntent.getActivity(
            context, 3,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notif = NotificationCompat.Builder(context, KANAL)
            .setSmallIcon(R.drawable.ic_notif_backup)
            .setContentTitle(context.getString(R.string.shift_pengingat_judul))
            .setContentText(context.getString(R.string.shift_pengingat_teks, EvaluasiTutupShift.teksJam(jamMenit)))
            .setContentIntent(buka)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(ID_NOTIFIKASI, notif)
        } catch (e: SecurityException) {
            // Izin dicabut; pop-up di aplikasi tetap tampil saat aplikasi dibuka.
        }
    }
}
