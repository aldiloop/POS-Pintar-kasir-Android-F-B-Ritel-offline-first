package com.pospintar.app.diagnosa

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Process
import com.pospintar.app.BuildConfig
import com.pospintar.app.PosPintarApp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.system.exitProcess

/**
 * Perekam crash rilis (diagnosis force close tanpa ADB).
 *
 * Dipasang paling awal di [Application.attachBaseContext] — sebelum `onCreate` dan sebelum
 * WorkManager/Compose menyentuh apa pun. Saat ada exception yang tidak tertangkap:
 *
 * 1. laporan (kelas + pesan + rantai `Caused by` + info HP) ditulis ke
 *    `filesDir/crash-pos-pintar.txt` (berkas yang sama dibaca layar Bantuan);
 * 2. layar [LayarCrashActivity] dibuka penuh berisi jejak yang sama, sehingga pengguna bisa
 *    memotretnya tanpa ADB;
 * 3. proses diakhiri sendiri setelah jeda singkat.
 *
 * Bila langkah 2 gagal (Activity tidak bisa dibuka), handler lama dipanggil sehingga dialog crash
 * sistem muncul seperti biasa. Selama tidak ada crash, perekam ini tidak mengubah perilaku apa pun.
 */
object PerekamCrash {
    private const val JEDA_TAMPIL_MS = 1_500L
    private const val BATAS_BERKAS_BYTE = 256 * 1024
    private const val KEDALAMAN_MAKS = 8

    @Volatile
    private var aplikasi: Application? = null

    private val terpasang = AtomicBoolean(false)
    private val sedangMenangani = AtomicBoolean(false)

    /** Data aplikasi + HP untuk kepala laporan. */
    data class Info(
        val paket: String,
        val versi: String,
        val kodeVersi: Int,
        val demo: Boolean,
        val hp: String,
        val abi: String,
        val android: String,
    )

    /** Pasang handler. Aman dipanggil berulang; hanya pemasangan pertama yang berpengaruh. */
    fun pasang(app: Application) {
        aplikasi = app
        if (!terpasang.compareAndSet(false, true)) return
        val lama = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error -> tangani(thread, error, lama) }
    }

    /** Berkas laporan crash di penyimpanan internal aplikasi (tidak ikut backup). */
    fun berkas(context: Context): File = File(context.filesDir, PosPintarApp.NAMA_BERKAS_CRASH)

    /**
     * Catat galat yang SUDAH ditangani kode (mis. database gagal dibuka), tanpa menghentikan app.
     * Tidak pernah melempar; `false` bila perekam belum terpasang atau berkas tidak bisa ditulis.
     */
    fun catat(error: Throwable, asal: String): Boolean {
        val app = aplikasi ?: return false
        return runCatching {
            val berkas = berkas(app)
            if (berkas.length() > BATAS_BERKAS_BYTE) berkas.delete()
            berkas.appendText(ringkasLaporan(info(app), Thread.currentThread(), error, asal))
            true
        }.getOrDefault(false)
    }

    private fun tangani(thread: Thread, error: Throwable, lama: Thread.UncaughtExceptionHandler?) {
        val app = aplikasi
        if (app == null || !sedangMenangani.compareAndSet(false, true)) {
            lama?.uncaughtException(thread, error)
            return
        }
        val teks = runCatching { laporanLengkap(info(app), thread, error) }.getOrElse { error.toString() }
        runCatching { berkas(app).writeText(teks) }
        val tampil = runCatching { LayarCrashActivity.buka(app, teks) }.getOrDefault(false)
        if (!tampil) {
            lama?.uncaughtException(thread, error)
            return
        }
        runCatching { Thread.sleep(JEDA_TAMPIL_MS) }
        Process.killProcess(Process.myPid())
        exitProcess(10)
    }

    private fun info(context: Context): Info = Info(
        paket = context.packageName,
        versi = BuildConfig.VERSION_NAME,
        kodeVersi = BuildConfig.VERSION_CODE,
        demo = BuildConfig.IS_DEMO,
        hp = "${Build.MANUFACTURER} ${Build.MODEL}",
        abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "-",
        android = "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
    )

    /** Laporan untuk crash fatal (ditulis ke berkas dan ditampilkan penuh di layar). */
    fun laporanLengkap(info: Info, thread: Thread, error: Throwable): String =
        ringkasLaporan(info, thread, error, asal = null)

    /**
     * Susun teks laporan tanpa memanggil API Android, supaya bisa diuji unit.
     * [asal] diisi untuk galat yang ditangani kode (bukan crash fatal).
     */
    fun ringkasLaporan(
        info: Info,
        thread: Thread,
        error: Throwable,
        asal: String?,
        waktuMs: Long = System.currentTimeMillis(),
    ): String {
        val waktu = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(waktuMs))
        val judul = if (asal == null) "CRASH — aplikasi berhenti" else "GALAT DITANGANI — $asal"
        return buildString {
            appendLine("POS Pintar — laporan diagnosa")
            appendLine(judul)
            appendLine("Waktu    : $waktu")
            appendLine("Paket    : ${info.paket} ${info.versi} (kode ${info.kodeVersi})${if (info.demo) " [DEMO]" else ""}")
            appendLine("HP       : ${info.hp} / ${info.abi}")
            appendLine("Android  : ${info.android}")
            appendLine("Thread   : ${thread.name}")
            appendLine("------------------------------------------")
            tambahJejak(error, 0)
            appendLine("------------------------------------------")
            appendLine("Kirim berkas ini ke pengembang lewat menu Bantuan.")
        }
    }

    private fun StringBuilder.tambahJejak(error: Throwable, kedalaman: Int) {
        appendLine(error.toString())
        for (baris in error.stackTrace) appendLine("\tat $baris")
        appendLine()
        val sebab = error.cause
        if (sebab != null && sebab !== error && kedalaman < KEDALAMAN_MAKS) {
            appendLine("Caused by: ")
            tambahJejak(sebab, kedalaman + 1)
        }
    }

    /**
     * Rantai galat ringkas untuk layar gagal (vc6): satu baris `class: pesan` per lapis,
     * lalu `Caused by: ` untuk penyebabnya, tanpa jejak tumpukan. Tujuannya supaya sebab
     * gagal buka DB di HP pengguna (mis. layar "Aplikasi gagal membuka data") terlihat
     * langsung dari tangkapan layar, tidak lagi tersembunyi di berkas crash internal.
     */
    fun rantaiGalat(error: Throwable, maksKedalaman: Int = KEDALAMAN_MAKS): String = buildString {
        var e: Throwable = error
        var kedalaman = 0
        while (true) {
            if (kedalaman > 0) append("\nCaused by: ")
            append(e.toString())
            val sebab = e.cause
            if (sebab == null || sebab === e || kedalaman >= maksKedalaman) break
            e = sebab
            kedalaman++
        }
    }
}
